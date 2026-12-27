package io.cosson.bonsdachat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.oned.Code128Writer

private const val MAX_DIGITS = 80
private const val QUIET_ZONE_MODULES = 10

// About 0.18 mm on a Pixel 8. Scanners may not read thinner bars.
private const val MIN_MODULE_PIXELS = 3

/** One item per module, true for black, without the quiet zones. Null when ZXing refuses the length. */
fun encodeCode128(number: String): BooleanArray? =
    if (number.length <= MAX_DIGITS) Code128Writer().encode(number) else null

@Composable
fun Barcode(number: String) {
    val modules = remember(number) { encodeCode128(number) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Whole pixels only: a scaled or smoothed barcode scans badly.
        val modulePixels = modules?.let { constraints.maxWidth / (it.size + 2 * QUIET_ZONE_MODULES) } ?: 0
        if (modules == null || modulePixels < MIN_MODULE_PIXELS) {
            Text(
                text = stringResource(R.string.barcode_too_long),
                modifier = Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            val description = stringResource(R.string.barcode)
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Color.White)
                    .semantics { contentDescription = description },
            ) {
                val left = (size.width.toInt() - modules.size * modulePixels) / 2
                val module = Size(modulePixels.toFloat(), size.height)
                modules.forEachIndexed { index, black ->
                    if (black) drawRect(Color.Black, Offset((left + index * modulePixels).toFloat(), 0f), module)
                }
            }
        }
    }
}
