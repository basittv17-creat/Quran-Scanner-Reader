package com.awasigogera.quranscan.reader.ocr

import android.content.Context
import android.os.SystemClock
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection

/** Optional pinned official Tesseract model data. No scan pixels or text sent. */
internal object AdvancedOcrModels {
    const val PREFERENCE = "advanced_ocr_model_download"
    private const val REVISION = "e12c65a915945e4c28e237a9b52bc4a8f39a0cec"
    private const val BASE = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_best/"
    enum class Model(val code: String, val bytes: Long, val blobId: String) {
        ARABIC("ara", 12603724L, "4b687c7d54c86cf6219aebe781b47284fd5d41f0"),
        URDU("urd", 7994323L, "3815f0640b06255391f69e5b184052c442ee3d34")
    }
    enum class Request { DISABLED, READY, QUEUED, PENDING, RETRY_LATER }
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "QuranAdvancedOcrModels").apply { isDaemon = true } }
    private val pending = mutableSetOf<Model>()
    private val attempted = mutableMapOf<Model, Long>()
    private val validated = mutableMapOf<Model, Pair<Long, Long>>()

    fun enabled(context: Context): Boolean = context.getSharedPreferences("quran_reader_settings", Context.MODE_PRIVATE)
        .getBoolean(PREFERENCE, false)

    fun modelFor(hint: ScriptHint, profile: String): Model =
        if (hint == ScriptHint.URDU_INFLUENCED || profile == "INDO_PAK") Model.URDU else Model.ARABIC

    private fun root(context: Context, model: Model) = File(context.filesDir, "advanced_ocr/" + REVISION + "/" + model.code)
    private fun file(context: Context, model: Model) = File(root(context, model), "tessdata/" + model.code + ".traineddata")
    fun available(context: Context, model: Model): File? {
        val f = file(context, model)
        if (!f.isFile || f.length() != model.bytes) return null
        val stamp = f.length() to f.lastModified()
        if (synchronized(this) { validated[model] == stamp }) return root(context, model)
        if (!runCatching { matches(f, model) }.getOrDefault(false)) return null
        synchronized(this) { validated[model] = stamp }
        return root(context, model)
    }

    fun request(context: Context, model: Model): Request {
        val app = context.applicationContext
        if (!enabled(app)) return Request.DISABLED
        if (available(app, model) != null) return Request.READY
        synchronized(this) {
            if (model in pending) return Request.PENDING
            val now = SystemClock.elapsedRealtime()
            if (attempted[model]?.let { now - it < 120_000L } == true) return Request.RETRY_LATER
            pending.add(model)
            attempted[model] = now
        }
        worker.execute {
            try {
                if (enabled(app)) download(app, model)
            } catch (_: Exception) {
                // The bundled OCR remains available; later uncertain scans may retry.
            } finally { synchronized(this) { pending.remove(model) } }
        }
        return Request.QUEUED
    }

    private fun download(context: Context, model: Model) {
        val dest = file(context, model)
        val folder = dest.parentFile ?: throw IOException("Invalid model directory")
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Cannot create model directory")
        if (android.os.StatFs(folder.absolutePath).availableBytes < model.bytes + 32L * 1024 * 1024)
            throw IOException("Not enough storage")
        val part = File.createTempFile("model-", ".part", folder)
        val url = BASE + REVISION + "/" + model.code + ".traineddata"
        var connection: HttpsURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpsURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 12_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept-Encoding", "identity")
            connection.setRequestProperty("User-Agent", "Quran-Scan-Reader/2.0")
            if (connection.responseCode != 200) throw IOException("Model server unavailable")
            val length = connection.contentLengthLong
            if (length >= 0 && length != model.bytes) throw IOException("Model length mismatch")
            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(32768)
                    var total = 0L
                    val started = SystemClock.elapsedRealtime()
                    while (true) {
                        if (!enabled(context) || SystemClock.elapsedRealtime() - started > 180_000L)
                            throw IOException("Download cancelled or timed out")
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > model.bytes) throw IOException("Model exceeds pinned size")
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            if (!enabled(context) || !matches(part, model)) throw IOException("Model identity mismatch")
            if (!part.renameTo(dest)) throw IOException("Cannot publish model")
            synchronized(this) { validated.remove(model) }
        } finally {
            connection?.disconnect()
            part.delete()
        }
    }

    private fun matches(file: File, model: Model): Boolean {
        if (file.length() != model.bytes) return false
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update(("blob " + model.bytes + "\u0000").toByteArray(Charsets.US_ASCII))
        file.inputStream().use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == model.blobId
    }
}
