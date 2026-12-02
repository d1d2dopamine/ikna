package dev.ikna.ui.theme

internal data class SignalFrameFeedback(
    val frameVisible: Boolean,
    val frameMoving: Boolean,
    val pressVisible: Boolean
)

/** Keyboard focus keeps a clear perimeter; pointer hover stays calm without marching dashes. */
internal fun signalFrameFeedback(
    enabled: Boolean,
    placement: SignalFramePlacement,
    hoverOwner: Boolean,
    focused: Boolean,
    pressed: Boolean,
    selected: Boolean,
    motionEnabled: Boolean,
    pressFeedback: Boolean
): SignalFrameFeedback {
    val inner = placement == SignalFramePlacement.Inner
    return SignalFrameFeedback(
        frameVisible = enabled && inner && focused,
        frameMoving = enabled && motionEnabled && !pressed && inner && focused,
        pressVisible = enabled && pressed && pressFeedback
    )
}
