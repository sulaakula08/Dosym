package kz.dosym.voice

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * Fetches and stores the offline speech model used for wake-word detection.
 *
 * Uses the **Kazakh** model, not the Russian one, even though the wake phrase is
 * usually spoken in Russian: "досым" is simply absent from the Russian model's
 * vocabulary, and Vosk silently drops out-of-vocabulary words from a grammar
 * rather than failing — the detector would have listened for a word it could
 * never produce. The Kazakh model, trained on speech from Kazakhstan, knows both
 * "досым" and the Russian loanword "привет", so it covers kk and ru at once.
 *
 * Downloaded on demand rather than bundled: unpacked it is ~103 MB, which would
 * dwarf the app for a feature that ships switched off.
 */
object VoskModel {

    private const val TAG = "VoskModel"
    private const val URL_MODEL = "https://alphacephei.com/vosk/models/vosk-model-small-kz-0.42.zip"
    private const val DIR_NAME = "vosk-model-kz"
    /** Written last, so a half-finished unpack is never mistaken for a good one. */
    private const val STAMP = ".complete"

    fun modelDir(context: Context): File = File(context.filesDir, DIR_NAME)

    fun isReady(context: Context): Boolean = File(modelDir(context), STAMP).exists()

    /** Approximate download size, for the UI to state up front. */
    const val DOWNLOAD_MB = 57

    /**
     * Downloads and unpacks the model.
     * @param onProgress 0..100, best-effort (the server may not send a length).
     * @return true on success.
     */
    suspend fun download(context: Context, onProgress: (Int) -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            val dir = modelDir(context)
            if (isReady(context)) return@withContext true

            // Any previous attempt may have left a partial tree behind.
            dir.deleteRecursively()
            dir.mkdirs()

            try {
                val conn = (URL(URL_MODEL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 30_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                }
                if (conn.responseCode !in 200..299) {
                    Log.e(TAG, "download failed: HTTP ${conn.responseCode}")
                    return@withContext false
                }

                val total = conn.contentLength.toLong()
                var read = 0L

                conn.inputStream.use { raw ->
                    val counting = object : java.io.FilterInputStream(raw) {
                        override fun read(b: ByteArray, off: Int, len: Int): Int {
                            val n = super.read(b, off, len)
                            if (n > 0) {
                                read += n
                                if (total > 0) onProgress(((read * 100) / total).toInt().coerceIn(0, 99))
                            }
                            return n
                        }
                    }
                    ZipInputStream(counting.buffered()).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            // The archive nests everything under vosk-model-small-ru-0.22/;
                            // strip it so the model sits directly in our dir.
                            val rel = entry.name.substringAfter('/', "")
                            if (rel.isNotEmpty()) {
                                val out = File(dir, rel)
                                if (!out.canonicalPath.startsWith(dir.canonicalPath)) {
                                    // Zip-slip guard: never write outside the model dir.
                                    Log.e(TAG, "refused suspicious entry ${entry.name}")
                                    return@withContext false
                                }
                                if (entry.isDirectory) {
                                    out.mkdirs()
                                } else {
                                    out.parentFile?.mkdirs()
                                    out.outputStream().use { zip.copyTo(it) }
                                }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                }

                if (!File(dir, "am/final.mdl").exists()) {
                    Log.e(TAG, "unpacked tree looks wrong, no am/final.mdl")
                    dir.deleteRecursively()
                    return@withContext false
                }

                File(dir, STAMP).writeText("ok")
                onProgress(100)
                true
            } catch (e: Exception) {
                Log.e(TAG, "download/unpack failed: ${e.message}")
                dir.deleteRecursively()
                false
            }
        }

    fun delete(context: Context) {
        modelDir(context).deleteRecursively()
    }
}
