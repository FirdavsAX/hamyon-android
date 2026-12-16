package uz.hamyon.app.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Copies picked receipt images / screenshots into private app storage. */
@Singleton
class ReceiptStore @Inject constructor(@ApplicationContext private val context: Context) {
    suspend fun import(uri: Uri): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val type = context.contentResolver.getType(uri) ?: "image/jpeg"
        val ext = when {
            type.contains("png") -> "png"
            type.contains("webp") -> "webp"
            else -> "jpg"
        }
        val target = File(dir, "${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { input.copyTo(it) }
        } ?: error("Cannot read image")
        target.absolutePath
    }
}
