package ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberPictureSharer(): PictureSharer {
    val controller = LocalUIViewController.current
    val density by rememberUpdatedState(LocalDensity.current.density.toDouble())
    return remember(controller) {
        PictureSharer { png, fileName, from ->
            // As a file, because a plain image would lose its name and be saved as a JPEG.
            val file = NSURL.fileURLWithPath(NSTemporaryDirectory() + fileName)
            check(png.toData().writeToURL(file, atomically = true)) { "The picture couldn't be saved" }
            val sheet = UIActivityViewController(activityItems = listOf(file), applicationActivities = null)
            sheet.completionWithItemsHandler = { _, _, _, _ ->
                NSFileManager.defaultManager.removeItemAtURL(file, error = null)
            }
            // An iPad shows it as a popover, and closes the app if that has nowhere to point.
            sheet.popoverPresentationController?.run {
                sourceView = controller.view
                sourceRect = CGRectMake(from.left / density, from.top / density, from.width / density, from.height / density)
            }
            controller.presentViewController(sheet, animated = true, completion = null)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toData(): NSData = usePinned { NSData.dataWithBytes(it.addressOf(0), size.toULong()) }

actual suspend fun ImageBitmap.toPng(): ByteArray = withContext(Dispatchers.Default) {
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes
}

@OptIn(ExperimentalComposeUiApi::class)
actual fun plainTextClip(text: String): ClipEntry = ClipEntry.withPlainText(text)
