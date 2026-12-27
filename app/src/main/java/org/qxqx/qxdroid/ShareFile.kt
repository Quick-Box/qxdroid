package org.qxqx.qxdroid

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val SHARED_DIR = "shared"

/**
 * Writes [content] to the cache file [fileName] and opens the system share sheet with it attached,
 * so the size is not limited like with [Intent.EXTRA_TEXT].
 * Files from previous shares are deleted.
 */
suspend fun shareFile(context: Context, fileName: String, mimeType: String, content: () -> String) {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, SHARED_DIR)
        dir.listFiles()?.forEach { it.delete() }
        dir.mkdirs()
        val file = File(dir, fileName)
        file.writeText(content(), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        // clip data makes the chooser forward the read permission to the target app
        clipData = ClipData.newRawUri(fileName, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}
