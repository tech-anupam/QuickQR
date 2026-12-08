package dev.quickqr.anupam.core.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

object QrImageLoader {
    private val cache = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 16
    }

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    @Synchronized
    fun loadBitmap(uriString: String?, maxDim: Int = 1024): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        val key = "$uriString@$maxDim"
        cache[key]?.let { if (!it.isRecycled) return it }

        val decoded = decodeSource(uriString, maxDim) ?: return null
        cache[key] = decoded
        return decoded
    }

    fun registerTestBitmap(uriString: String, bitmap: Bitmap, maxDim: Int = 1024) {
        synchronized(this) {
            cache["$uriString@$maxDim"] = bitmap
        }
    }

    fun toBase64Png(bitmap: Bitmap, maxDim: Int = 256): String {
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val factor = maxDim.toFloat() / max(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * factor).toInt().coerceAtLeast(1),
                (bitmap.height * factor).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun decodeSource(uriString: String, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStreamBytes(uriString)?.let { bytes ->
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }
        return null
    }

    private fun openStreamBytes(uriString: String): ByteArray? {
        return runCatching {
            val file = when {
                uriString.startsWith("file://") -> File(Uri.parse(uriString).path ?: return null)
                !uriString.contains("://") -> File(uriString)
                else -> null
            }
            if (file != null && file.exists()) {
                return@runCatching file.readBytes()
            }
            val ctx = appContext ?: return null
            val uri = Uri.parse(uriString)
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        if (largest > maxDim) {
            while (largest / (sample * 2) >= maxDim) {
                sample *= 2
            }
        }
        return sample.coerceAtLeast(1)
    }
}
