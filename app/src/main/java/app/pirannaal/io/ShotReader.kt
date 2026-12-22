package app.pirannaal.io

import android.content.Context
import android.net.Uri
import com.google.android.gms.common.api.OptionalModuleApi
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Reads the text of screenshots on the phone (ML Kit, through Google Play services) and hands it to [ShotImport]. */
object ShotReader {
    sealed interface Result {
        data class Read(val found: List<ShotImport.Found>) : Result
        /** No Google Play services, or the model could not be fetched. */
        data object Unavailable : Result
    }

    suspend fun read(ctx: Context, uris: List<Uri>, onProgress: (Int) -> Unit): Result = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            if (!ensureModel(ctx, recognizer)) return@withContext Result.Unavailable
            val found = mutableListOf<ShotImport.Found>()
            uris.forEachIndexed { i, uri ->
                onProgress(i + 1)
                val text = runCatching { recognizer.process(InputImage.fromFilePath(ctx, uri)).await() }.getOrNull() ?: return@forEachIndexed
                val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                    val box = l.boundingBox ?: return@mapNotNull null
                    ShotImport.Line(l.text, box.left, box.top, box.bottom)
                }
                found += ShotImport.parseLines(lines, takenOn(ctx, uri) ?: LocalDate.now())
            }
            Result.Read(ShotImport.dedupe(found))
        } finally {
            recognizer.close()
        }
    }

    /** The recognition model is fetched by Play services on first use; wait for it (a few MB, once). */
    private suspend fun ensureModel(ctx: Context, api: OptionalModuleApi): Boolean = runCatching {
        val client = ModuleInstall.getClient(ctx)
        if (client.areModulesAvailable(api).await().areModulesAvailable()) return@runCatching true
        client.installModules(ModuleInstallRequest.newBuilder().addApi(api).build()).await()
        withTimeoutOrNull(120_000) {
            while (!client.areModulesAvailable(api).await().areModulesAvailable()) delay(700)
            true
        } ?: false
    }.getOrDefault(false)

    /** When the screenshot was taken, for rows that say only "today" or "in 5 days". */
    private fun takenOn(ctx: Context, uri: Uri): LocalDate? = runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val col = listOf("date_taken_ms", "datetaken").map { c.getColumnIndex(it) }.firstOrNull { it >= 0 } ?: return@use null
            val ms = c.getLong(col)
            if (ms <= 0) null else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
        }
    }.getOrNull()

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
