package com.awasigogera.quranscan.reader.core

import org.json.JSONObject
import java.text.Normalizer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Optional, read-only secondary ayah check against Al Quran Cloud.
 *
 * OCR text is never uploaded. Only the locally selected numeric ayah reference is
 * requested; the response is compared in memory with the bundled Tanzil text and
 * discarded. A network failure never disables the offline corpus or local playback.
 */
object QuranOnlineTextVerifier {
    enum class Status { MATCH, DIFFERENT_TEXT, UNAVAILABLE }

    data class Result(val status: Status, val provider: String = "Al Quran Cloud")

    fun verify(id: VerseId, canonicalArabic: String): Result {
        var connection: HttpsURLConnection? = null
        return try {
            val globalAyah = globalAyahNumber(id)
            val url = URL("https://api.alquran.cloud/v1/ayah/$globalAyah/quran-uthmani")
            connection = url.openConnection() as? HttpsURLConnection
                ?: throw IOException("Expected HTTPS connection")
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Quran-Scanner-Reader/0.9")
            connection.connect()
            if (connection.url.protocol != "https" || connection.url.host != API_HOST) {
                throw IOException("Online Quran source is not allow-listed")
            }
            if (connection.responseCode != HttpsURLConnection.HTTP_OK) {
                throw IOException("Online Quran source returned HTTP ${connection.responseCode}")
            }
            val type = connection.contentType?.substringBefore(';')?.trim()?.lowercase()
            if (type != null && type != "application/json" && !type.endsWith("+json")) {
                throw IOException("Online Quran source returned a non-JSON response")
            }
            if (connection.contentLength > MAX_RESPONSE_BYTES) {
                throw IOException("Online Quran response is too large")
            }
            val payload = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_RESPONSE_BYTES) throw IOException("Online Quran response is too large")
                    output.write(buffer, 0, count)
                }
                String(output.toByteArray(), Charsets.UTF_8)
            }
            val root = JSONObject(payload)
            if (root.optInt("code") != 200 || root.optString("status") != "OK") {
                throw IOException("Online Quran source did not return a successful response")
            }
            val data = root.optJSONObject("data") ?: throw IOException("Missing ayah data")
            val surah = data.optJSONObject("surah") ?: throw IOException("Missing surah reference")
            val edition = data.optJSONObject("edition") ?: throw IOException("Missing Quran edition")
            if (data.optInt("number") != globalAyah ||
                surah.optInt("number") != id.surah ||
                data.optInt("numberInSurah") != id.ayah ||
                edition.optString("identifier") != EXPECTED_EDITION) {
                throw IOException("Online Quran source returned a different reference or edition")
            }
            val remoteArabic = data.optString("text").takeIf { it.isNotBlank() }
                ?: throw IOException("Online Quran source returned empty Arabic text")
            Result(
                if (sameNormalizedAyah(canonicalArabic, remoteArabic)) Status.MATCH
                else Status.DIFFERENT_TEXT
            )
        } catch (_: Exception) {
            Result(Status.UNAVAILABLE)
        } finally {
            connection?.disconnect()
        }
    }

    /** Al Quran Cloud's ayah endpoint uses the one-based global ayah number. */
    fun globalAyahNumber(id: VerseId): Int =
        QuranVerseCounts.counts.take(id.surah - 1).sum() + id.ayah

    /** Public for deterministic unit tests; no source text is modified or persisted. */
    fun sameNormalizedAyah(localArabic: String, onlineArabic: String): Boolean {
        val local = allArabicTokens(localArabic)
        val online = allArabicTokens(onlineArabic)
        return local.isNotEmpty() && local == online
    }

    private fun allArabicTokens(value: String): List<String> {
        val clean = Normalizer.normalize(value, Normalizer.Form.NFKC)
            .replace(ARABIC_MARKS, "")
            .replace('ٱ', 'ا').replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ى', 'ي').replace('ی', 'ي').replace('ک', 'ك')
        return ARABIC_WORD.findAll(clean).map { it.value }.toList()
    }

    private val ARABIC_MARKS = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val ARABIC_WORD = Regex("[\\p{IsArabic}&&\\p{L}]+")

    private const val API_HOST = "api.alquran.cloud"
    private const val EXPECTED_EDITION = "quran-uthmani"
    private const val CONNECT_TIMEOUT_MS = 2500
    private const val READ_TIMEOUT_MS = 3500
    private const val MAX_RESPONSE_BYTES = 64 * 1024
}
