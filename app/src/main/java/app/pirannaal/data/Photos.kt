package app.pirannaal.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A person's photo, picked from the gallery. Kept as files beside the database rather than in it:
 * `photos/<id>.jpg` (512 px square, for the person's page and the form) and `photos/<id>_s.jpg`
 * (192 px, for list rows), so the table stays small. A backup file carries the 512 px one.
 */
object Photos {
    private const val FULL = 512
    private const val SMALL = 192

    /** People who have a photo, with the time it was last changed (a new time reloads it everywhere). */
    private val _ids = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val ids: StateFlow<Map<Long, Long>> = _ids

    private val cache = object : LruCache<String, ImageBitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    private fun dir(ctx: Context) = File(ctx.filesDir, "photos")
    private fun file(ctx: Context, id: Long, small: Boolean) = File(dir(ctx), if (small) "${id}_s.jpg" else "$id.jpg")
    fun key(id: Long, version: Long, small: Boolean) = "$id@$version${if (small) "s" else ""}"

    suspend fun init(ctx: Context) = withContext(Dispatchers.IO) {
        _ids.value = dir(ctx).listFiles().orEmpty()
            .mapNotNull { f -> f.name.removeSuffix(".jpg").toLongOrNull()?.let { it to f.lastModified() } }
            .toMap()
    }

    fun cached(key: String): ImageBitmap? = cache.get(key)

    suspend fun load(ctx: Context, id: Long, version: Long, small: Boolean): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(file(ctx, id, small).path)?.asImageBitmap() }.getOrNull()
            ?.also { cache.put(key(id, version, small), it) }
    }

    /** A picked photo not yet saved with its person (see [prepare]). */
    suspend fun loadPending(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    }

    /**
     * Reads a picked image the right way up, squares it (from a little above the middle on a tall
     * picture, where a face usually is) and shrinks it. Kept in the cache folder until the person is saved.
     */
    suspend fun prepare(ctx: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
        runCatching {
            val src = decodeUpright(ctx, uri) ?: return@runCatching null
            val side = min(src.width, src.height)
            val x = (src.width - side) / 2
            val y = ((src.height - side) * 0.3f).roundToInt()
            val square = Bitmap.createBitmap(src, x, y, side, side)
            val out = if (side > FULL) Bitmap.createScaledBitmap(square, FULL, FULL, true) else square
            val f = File(ctx.cacheDir, "photo-${System.currentTimeMillis()}.jpg")
            f.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            f
        }.getOrNull()
    }

    private fun decodeUpright(ctx: Context, uri: Uri): Bitmap? {
        val cr = ctx.contentResolver
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri)) { d, info, _ ->
                val s = info.size
                val scale = FULL.toFloat() / min(s.width, s.height)
                if (scale < 1f) d.setTargetSize(max(1, (s.width * scale).roundToInt()), max(1, (s.height * scale).roundToInt()))
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        // Android 8 and 9: sample down while decoding, then turn by the camera's orientation tag.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= FULL) sample *= 2
        val bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val degrees = cr.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        return if (degrees == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees) }, true)
    }

    /** Makes a prepared photo this person's. */
    suspend fun commit(ctx: Context, id: Long, pending: File) = withContext(Dispatchers.IO) {
        runCatching {
            dir(ctx).mkdirs()
            val full = BitmapFactory.decodeFile(pending.path) ?: return@runCatching
            pending.copyTo(file(ctx, id, small = false), overwrite = true)
            val small = Bitmap.createScaledBitmap(full, SMALL, SMALL, true)
            file(ctx, id, small = true).outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            pending.delete()
            _ids.update { it + (id to System.currentTimeMillis()) }
        }
    }

    /** This person's photo as it is stored, for a backup file. */
    fun bytes(ctx: Context, id: Long): ByteArray? = file(ctx, id, small = false).takeIf { it.exists() }?.readBytes()

    /** Gives a person the photo a backup file has for them. False if it is not a photo this app could have saved. */
    suspend fun restore(ctx: Context, id: Long, jpeg: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, size)
        if (size.outWidth !in 1..FULL || size.outHeight !in 1..FULL) return@withContext false
        val f = File(ctx.cacheDir, "photo-restore.jpg")
        f.writeBytes(jpeg)
        commit(ctx, id, f)
        id in _ids.value
    }

    suspend fun remove(ctx: Context, id: Long) = withContext(Dispatchers.IO) {
        file(ctx, id, small = false).delete()
        file(ctx, id, small = true).delete()
        _ids.update { it - id }
    }

    /** Deletes the photos of people who are gone for good (deleted forever, or trash emptied). */
    suspend fun prune(ctx: Context, keep: Set<Long>) = withContext(Dispatchers.IO) {
        val gone = _ids.value.keys - keep
        for (id in gone) remove(ctx, id)
    }
}
