package pixelart.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pixelart.ui.EditorScreen

/**
 * PixelArt entry point (issue #31, phase 4).
 *
 * Hosts the phase 3 [EditorScreen] (which owns its muted dark-grey
 * Material theme) with the ready design on open. Export file write and
 * gallery bitmap load are still declared phase gaps, so no export
 * callback is wired here yet — the screen reports that honestly in its
 * status line instead of pretending.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EditorScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(0.dp),
            )
        }
    }
}
