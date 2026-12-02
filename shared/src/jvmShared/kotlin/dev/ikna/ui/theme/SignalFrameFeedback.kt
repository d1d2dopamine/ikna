package dev.ikna.ui.theme

internal data class SignalFrameFeedback(
    val frameVisible: Boolean,
    val frameMoving: Boolean,
    val pressVisible: Boolean
)

/** Keyboard focus keeps a calm static ring; pointer hover never draws marching dashes. */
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
        frameMoving = false,
        pressVisible = enabled && pressed && pressFeedback
    )
}
