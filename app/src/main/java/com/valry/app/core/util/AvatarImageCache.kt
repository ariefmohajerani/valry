package com.valry.app.core.util

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object AvatarImageCache {
    private val memoryCache = LruCache<String, ImageBitmap>(16)

    fun getFromMemory(photoUrl: String): ImageBitmap? {
        if (photoUrl.isBlank()) return null
        return memoryCache.get(photoUrl)
    }

    suspend fun loadAvatar(
        context: Context,
        photoUrl: String,
    ): ImageBitmap? {
        if (photoUrl.isBlank()) return null
        memoryCache.get(photoUrl)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "profile_avatars").apply { mkdirs() }
                val file = File(cacheDir, sha256Hex(photoUrl))

                val bytes = if (file.exists() && file.length() > 0L) {
                    file.readBytes()
                } else {
                    val fetched = downloadBytes(photoUrl) ?: return@withContext null
                    runCatching { file.writeBytes(fetched) }
                    fetched
                }

                decodeScaledBitmap(bytes)?.asImageBitmap()?.also { bitmap ->
                    memoryCache.put(photoUrl, bitmap)
                }
            }.getOrNull()
        }
    }

    private fun downloadBytes(photoUrl: String): ByteArray? {
        val conn = (URL(photoUrl).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.instanceFollowRedirects = true
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { input ->
                val buffer = ByteArray(4096)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > 4 * 1024 * 1024) return null
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun decodeScaledBitmap(bytes: ByteArray): android.graphics.Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        val targetMaxPx = 256
        while (bounds.outWidth / sampleSize > targetMaxPx * 2 && bounds.outHeight / sampleSize > targetMaxPx * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
