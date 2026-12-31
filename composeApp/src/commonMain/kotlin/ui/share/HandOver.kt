package ui.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.ClipEntry

/** Hands a picture over to another app: with the system's share sheet, or as a download in a browser without one. */
fun interface PictureSharer {
    /**
     * @param fileName which the other app may show
     * @param from the button that was tapped, in window pixels. An iPad's share sheet points at it.
     */
    suspend fun share(png: ByteArray, fileName: String, from: Rect)
}

@Composable
expect fun rememberPictureSharer(): PictureSharer

expect suspend fun ImageBitmap.toPng(): ByteArray

expect fun plainTextClip(text: String): ClipEntry
