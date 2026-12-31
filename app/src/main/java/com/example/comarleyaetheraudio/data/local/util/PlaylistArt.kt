package com.example.comarleyaetheraudio.data.local.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Private, bounded, metadata-free copies. No persistent grant to the gallery. IO thread only. */
internal object PlaylistArt {
    val revision = MutableStateFlow(0L)
    fun file(context: Context, id: Long) = File(context.filesDir, "playlist-art/$id.jpg")

    @Synchronized fun update(context: Context, id: Long, uri: Uri?): Boolean {
        val target = AtomicFile(file(context, id))
        return try {
            if (uri == null) target.delete() else {
                require(uri.scheme == "content")
                val resolver = context.contentResolver
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                val edge = maxOf(opts.outWidth, opts.outHeight)
                require(edge in 1..16384)
                while (edge / opts.inSampleSize.coerceAtLeast(1) > 1024) {
                    opts.inSampleSize = opts.inSampleSize.coerceAtLeast(1) * 2
                }
                opts.inJustDecodeBounds = false
                val bitmap = requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) })
                try {
                    val output = target.startWrite()
                    try {
                        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
                        target.finishWrite(output)
                    } catch (e: Exception) {
                        target.failWrite(output)
                        throw e
                    }
                } finally { bitmap.recycle() }
            }
            revision.update { it + 1 }
            true
        } catch (_: Exception) { false }
    }
}
