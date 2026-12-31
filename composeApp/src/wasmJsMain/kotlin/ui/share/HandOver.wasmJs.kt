package ui.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.ClipEntry
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toInt8Array
import kotlin.js.ExperimentalWasmJsInterop

private val BrowserSharer = PictureSharer { png, fileName, _ -> shareOrDownload(png.toInt8Array(), fileName) }

@Composable
actual fun rememberPictureSharer(): PictureSharer = BrowserSharer

/**
 * Not every browser has a share menu, and those that do may refuse to open it. Closing it without
 * choosing anything isn't a wish to download the picture instead.
 */
@OptIn(ExperimentalWasmJsInterop::class)
private fun shareOrDownload(png: Int8Array, fileName: String): Unit = js(
    """{
        const file = new File([png], fileName, { type: "image/png" });
        const download = () => {
            const link = document.createElement("a");
            link.href = URL.createObjectURL(file);
            link.download = fileName;
            link.click();
            setTimeout(() => URL.revokeObjectURL(link.href), 60000);
        };
        const content = { files: [file] };
        if (navigator.canShare && navigator.canShare(content)) {
            navigator.share(content).catch((error) => { if (error.name !== "AbortError") download(); });
        } else {
            download();
        }
    }"""
)

actual suspend fun ImageBitmap.toPng(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes

@OptIn(ExperimentalComposeUiApi::class)
actual fun plainTextClip(text: String): ClipEntry = ClipEntry.withPlainText(text)
