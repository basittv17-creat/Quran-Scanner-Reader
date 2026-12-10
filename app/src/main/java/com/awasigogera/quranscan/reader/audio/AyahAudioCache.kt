package com.awasigogera.quranscan.reader.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection

/**
 * Per-ayah persistent cache. OCR and verse matching remain on-device; only the
 * selected allow-listed reciter audio URL is requested. A complete download is atomically saved
 * in private app storage for subsequent offline playback.
 */
class AyahAudioCache(context: Context, private val reciter: OnlineReciter = OnlineReciter.DEFAULT) {
    private val app = context.applicationContext
    private val root = File(app.filesDir, "quran_recitation_cache")

    fun audioUrl(key: AudioVerseKey): String = AyahAudioAddress.url(key, reciter)

    fun cachedFile(key: AudioVerseKey): File? = synchronized(ioLock) {
        val number = AyahAudioAddress.cacheStem(key, reciter)
        val audio = File(root, "$number.mp3")
        val digestFile = File(root, "$number.sha256")
        if (!audio.isFile || audio.length() !in MIN_AUDIO_BYTES..MAX_AUDIO_BYTES || !digestFile.isFile) {
            audio.delete()
            digestFile.delete()
            return@synchronized null
        }
        val expected = runCatching { digestFile.readText(Charsets.US_ASCII).trim() }.getOrNull()
        if (expected == null || !SHA_PATTERN.matches(expected) ||
            !sha256(audio).equals(expected, ignoreCase = true) || !looksLikeMp3(audio)) {
            audio.delete()
            digestFile.delete()
            return@synchronized null
        }
        audio
    }

    fun downloadIfNeeded(key: AudioVerseKey, onComplete: (File?) -> Unit) {
        val number = AyahAudioAddress.cacheStem(key, reciter)
        val generation = synchronized(ioLock) {
            val request = number to cacheGeneration
            pending[request]?.let { it.add(onComplete); return }
            pending[request] = mutableListOf(onComplete)
            cacheGeneration
        }
        downloads.execute {
            val result = runCatching { downloadLocked(key, number, generation) }.getOrNull()
            val callbacks = synchronized(ioLock) { pending.remove(number to generation).orEmpty().toList() }
            mainHandler.post {
                val published = synchronized(ioLock) { result?.takeIf { generation == cacheGeneration && it.isFile } }
                callbacks.forEach { callback -> runCatching { callback(published) } }
            }
        }
    }

    fun clearAll(): Boolean = synchronized(ioLock) {
        cacheGeneration++
        FullRecitationDownload.cacheCleared(app)
        if (!root.exists()) return@synchronized true
        val children = root.listFiles() ?: return@synchronized false
        var success = true
        children.forEach { if (it.isFile && !it.name.endsWith(".part") && !it.delete()) success = false }
        success
    }

    private fun downloadLocked(key: AudioVerseKey, number: String, generation: Long): File {
        synchronized(ioLock) {
            check(generation == cacheGeneration) { "Cache cleared" }
            cachedFile(key)?.let { return it }
        }
        if (!root.isDirectory && !root.mkdirs()) throw IOException("Cannot create private recitation cache")

        val audio = File(root, "$number.mp3")
        val digestFile = File(root, "$number.sha256")
        val part = File(root, "$number.mp3.part")
        val digestPart = File(root, "$number.sha256.part")
        var connection: HttpsURLConnection? = null
        try {
            connection = URL(audioUrl(key)).openConnection() as? HttpsURLConnection
                ?: throw IOException("Recitation source must use HTTPS")
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "Quran-Scan-Reader/0.9")
            connection.connect()
            if (connection.url.toString() != audioUrl(key)) {
                throw IOException("Recitation redirect left the approved HTTPS CDN")
            }
            if (connection.responseCode != HttpsURLConnection.HTTP_OK) {
                throw IOException("Recitation server returned HTTP ${connection.responseCode}")
            }
            val contentType = connection.contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US)
            if (contentType != null && !contentType.startsWith("audio/") &&
                contentType != "application/octet-stream") {
                throw IOException("Recitation server returned a non-audio response")
            }
            if (connection.contentLength.toLong() > MAX_AUDIO_BYTES) throw IOException("Recitation file is too large")

            part.delete()
            var total = 0L
            connection.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_AUDIO_BYTES) throw IOException("Recitation file is too large")
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            if (total !in MIN_AUDIO_BYTES..MAX_AUDIO_BYTES ||
                (connection.contentLength.toLong() >= 0 && total != connection.contentLength.toLong()) || !looksLikeMp3(part)) {
                throw IOException("Downloaded recitation is incomplete or not MP3 audio")
            }
            val digest = sha256(part)
            FileOutputStream(digestPart).use { output ->
                output.write(digest.toByteArray(Charsets.US_ASCII))
                output.fd.sync()
            }
            synchronized(ioLock) {
                check(generation == cacheGeneration) { "Cache cleared during download" }
                audio.delete()
                digestFile.delete()
                if (!part.renameTo(audio)) throw IOException("Cannot save recitation audio")
            if (!digestPart.renameTo(digestFile)) {
                audio.delete()
                throw IOException("Cannot save recitation integrity record")
            }
                return audio
            }
        } finally {
            connection?.disconnect()
            part.delete()
            digestPart.delete()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun looksLikeMp3(file: File): Boolean = runCatching {
        FileInputStream(file).use { input ->
            val header = ByteArray(3)
            val count = input.read(header)
            count >= 2 && (
                (count >= 3 && header[0] == 'I'.code.toByte() &&
                    header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()) ||
                (header[0] == 0xFF.toByte() && (header[1].toInt() and 0xE0) == 0xE0)
            )
        }
    }.getOrDefault(false)

    companion object {
        private const val MIN_AUDIO_BYTES = 128L
        private const val MAX_AUDIO_BYTES = 16L * 1024 * 1024
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 20_000
        private val SHA_PATTERN = Regex("[a-fA-F0-9]{64}")
        private val ioLock = Any()
        private var cacheGeneration = 0L
        private val pending = mutableMapOf<Pair<String, Long>, MutableList<(File?) -> Unit>>()
        private val mainHandler = Handler(Looper.getMainLooper())
        private val downloads = Executors.newSingleThreadExecutor { task ->
            Thread(task, "QuranAyahAudioCache").apply { isDaemon = true }
        }
    }
}
