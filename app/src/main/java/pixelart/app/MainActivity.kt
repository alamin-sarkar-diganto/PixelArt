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
import pixelart.ui.PixelArtApp

/**
 * PixelArt entry point (issue #31, phase 4).
 *
 * Hosts the Locked UI shell ([PixelArtApp], beb approved 9/10 cream/red,
 * 11 screens + Settings Appearance light 3 / dark 3 / system). Export
 * file write and gallery bitmap load are still declared phase gaps —
 * the screens report that honestly in the status line instead of
 * pretending.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelArtApp(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(0.dp),
            )
        }
    }
}
