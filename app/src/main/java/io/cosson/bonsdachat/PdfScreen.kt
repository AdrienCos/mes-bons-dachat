package io.cosson.bonsdachat

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private const val MAX_ZOOM = 6f

/** [page] is null while it loads. */
@Composable
fun PdfScreen(page: Result<Bitmap>?, onShown: () -> Unit, onBack: () -> Unit) {
    WhiteScreen(title = stringResource(R.string.pdf_title), onBack = onBack) { insets ->
        page?.onSuccess {
            BarcodeShownEffect(onShown)
            ZoomablePage(it, Modifier.padding(insets))
        }?.onFailure {
            Text(
                text = stringResource(R.string.pdf_cannot_show),
                modifier = Modifier
                    .padding(insets)
                    .padding(20.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun ZoomablePage(page: Bitmap, modifier: Modifier) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Image(
        bitmap = remember(page) { page.asImageBitmap() },
        contentDescription = stringResource(R.string.pdf_title),
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, change, _ ->
                    val newZoom = (zoom * change).coerceIn(1f, MAX_ZOOM)
                    // Keeps the point between the fingers in place, and the page on the screen.
                    val moved = centroid + (offset - centroid) * (newZoom / zoom) + pan
                    offset = Offset(
                        moved.x.coerceIn(size.width * (1 - newZoom), 0f),
                        moved.y.coerceIn(size.height * (1 - newZoom), 0f),
                    )
                    zoom = newZoom
                }
            }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = zoom
                scaleY = zoom
                translationX = offset.x
                translationY = offset.y
            },
    )
}
