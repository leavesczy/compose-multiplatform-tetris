package github.leavesczy.compose_tetris.base.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal fun Modifier.repeatableClickable(
    enabled: Boolean = true,
    initialDelayMs: Long = InputRepeatTiming.DasDelayMs,
    repeatIntervalMs: Long = InputRepeatTiming.ArrIntervalMs,
    onClick: () -> Unit
): Modifier = this then RepeatableClickableElement(
    enabled = enabled,
    initialDelayMs = initialDelayMs,
    repeatIntervalMs = repeatIntervalMs,
    onClick = onClick
)

private class RepeatableClickableElement(
    private val enabled: Boolean,
    private val initialDelayMs: Long,
    private val repeatIntervalMs: Long,
    private val onClick: () -> Unit
) : ModifierNodeElement<RepeatableClickableNode>() {

    override fun create(): RepeatableClickableNode {
        return RepeatableClickableNode(
            enabled = enabled,
            initialDelayMs = initialDelayMs,
            repeatIntervalMs = repeatIntervalMs,
            onClick = onClick
        )
    }

    override fun update(node: RepeatableClickableNode) {
        node.update(
            enabled = enabled,
            initialDelayMs = initialDelayMs,
            repeatIntervalMs = repeatIntervalMs,
            onClick = onClick
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "repeatableClickable"
        properties["enabled"] = enabled
        properties["initialDelayMs"] = initialDelayMs
        properties["repeatIntervalMs"] = repeatIntervalMs
        properties["onClick"] = onClick
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RepeatableClickableElement) return false
        return enabled == other.enabled &&
                initialDelayMs == other.initialDelayMs &&
                repeatIntervalMs == other.repeatIntervalMs &&
                onClick === other.onClick
    }

    override fun hashCode(): Int {
        var result = enabled.hashCode()
        result = 31 * result + initialDelayMs.hashCode()
        result = 31 * result + repeatIntervalMs.hashCode()
        result = 31 * result + onClick.hashCode()
        return result
    }

}

private class RepeatableClickableNode(
    private var enabled: Boolean,
    private var initialDelayMs: Long,
    private var repeatIntervalMs: Long,
    private var onClick: () -> Unit
) : DelegatingNode(), PointerInputModifierNode {

    private var pressed = false
    private var repeatJob: Job? = null

    private val pointerInputNode = delegate(
        SuspendingPointerInputModifierNode {
            if (!enabled) {
                return@SuspendingPointerInputModifierNode
            }
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                setPressed(pressed = true)
                try {
                    waitForUpOrCancellation()
                } finally {
                    setPressed(pressed = false)
                }
            }
        }
    )

    fun update(
        enabled: Boolean,
        initialDelayMs: Long,
        repeatIntervalMs: Long,
        onClick: () -> Unit
    ) {
        val enabledChanged = this.enabled != enabled
        val timingChanged =
            this.initialDelayMs != initialDelayMs || this.repeatIntervalMs != repeatIntervalMs
        this.enabled = enabled
        this.initialDelayMs = initialDelayMs
        this.repeatIntervalMs = repeatIntervalMs
        this.onClick = onClick
        if (enabledChanged) {
            pointerInputNode.resetPointerInputHandler()
            if (!enabled) {
                setPressed(pressed = false)
            }
        } else if (pressed && timingChanged) {
            restartRepeatJob()
        }
    }

    private fun setPressed(pressed: Boolean) {
        if (this.pressed == pressed) {
            return
        }
        this.pressed = pressed
        if (pressed) {
            restartRepeatJob()
        } else {
            repeatJob?.cancel()
            repeatJob = null
        }
    }

    private fun restartRepeatJob() {
        repeatJob?.cancel()
        if (!isAttached || !enabled || !pressed) {
            repeatJob = null
            return
        }
        repeatJob = coroutineScope.launch {
            onClick()
            delay(timeMillis = initialDelayMs)
            while (isActive) {
                onClick()
                delay(timeMillis = repeatIntervalMs)
            }
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        pointerInputNode.onPointerEvent(
            pointerEvent = pointerEvent,
            pass = pass,
            bounds = bounds
        )
    }

    override fun onCancelPointerInput() {
        pointerInputNode.onCancelPointerInput()
        setPressed(pressed = false)
    }

}
