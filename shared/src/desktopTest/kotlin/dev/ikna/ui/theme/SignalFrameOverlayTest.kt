package dev.ikna.ui.theme

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalComposeUiApi::class)
class SignalFrameOverlayTest {
    @Test
    fun hiddenOuterBorderTracksPointersWithoutRegisteringDrawBounds() {
        val coordinator = SignalFrameCoordinator()
        val scene = ImageComposeScene(96, 48, coroutineContext = Dispatchers.Unconfined) {
            CompositionLocalProvider(LocalSignalFrameCoordinator provides coordinator) {
                val source = remember { MutableInteractionSource() }
                Box(Modifier.fillMaxSize().iknaSignalFrame(source, placement = SignalFramePlacement.Outer))
            }
        }
        try {
            scene.render(0L).close()
            assertTrue(coordinator.outerEntries().isEmpty())
            scene.sendPointerEvent(PointerEventType.Move, Offset(30f, 20f), type = PointerType.Mouse)
            scene.render(16_000_000L).close()
            assertNotNull(coordinator.activeHoverOwner)
            assertTrue(coordinator.outerEntries().isEmpty())
            scene.sendPointerEvent(PointerEventType.Exit, Offset(100f, 20f), type = PointerType.Mouse)
            scene.render(32_000_000L).close()
            assertNull(coordinator.activeHoverOwner)
        } finally {
            scene.close()
        }
    }
}
