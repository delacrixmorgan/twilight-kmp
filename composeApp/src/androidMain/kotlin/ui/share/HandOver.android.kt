package ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

/** The one folder that `share_paths.xml` lets other apps read from, and only what they're given. */
private const val FOLDER = "shared"
private val KeptFor = TimeUnit.HOURS.toMillis(1)

@Composable
actual fun rememberPictureSharer(): PictureSharer {
    val context = LocalContext.current
    return remember(context) {
        PictureSharer { png, fileName, _ ->
            val file = withContext(Dispatchers.IO) { context.saveToShare(png, fileName) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                // For the preview on the share sheet, which reads the picture too.
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, null))
        }
    }
}

/**
 * Each picture gets a folder of its own, because apps remember what they've read from an address: another
 * choice of people for the same time could otherwise still show the last ones.
 */
private fun Context.saveToShare(png: ByteArray, fileName: String): File {
    val folder = cacheDir.resolve(FOLDER)
    val now = System.currentTimeMillis()
    // The app that got the last one may still be sending it.
    folder.listFiles()?.filter { now - it.lastModified() > KeptFor }?.forEach { it.deleteRecursively() }
    return folder.resolve(now.toString()).apply { mkdirs() }.resolve(fileName).apply { writeBytes(png) }
}

actual suspend fun ImageBitmap.toPng(): ByteArray = withContext(Dispatchers.Default) {
    ByteArrayOutputStream().also { asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}

actual fun plainTextClip(text: String): ClipEntry = ClipData.newPlainText("Twilight", text).toClipEntry()
