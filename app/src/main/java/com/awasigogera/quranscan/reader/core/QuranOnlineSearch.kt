package com.awasigogera.quranscan.reader.core

import android.net.Uri
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Explicit manual text search. Remote results are review hints, never canonical text. */
internal object QuranOnlineSearch {
    fun find(query: String, corpus: Map<VerseId, String>): List<VerseCandidates.Suggestion> {
        if (query.length !in 2..200 || corpus.size != QuranVerseCounts.totalVerses) return emptyList()
        val reference = PrintedVerseReference.parse(query)
        if (reference != null) {
            val local = corpus[reference] ?: return emptyList()
            return if (QuranOnlineTextVerifier.verify(reference, local).status == QuranOnlineTextVerifier.Status.MATCH)
                listOf(VerseCandidates.Suggestion(reference, local, 1f)) else emptyList()
        }
        if (VerseCandidates.normalizedWords(query).isEmpty()) return emptyList()
        val url = URL("https://api.alquran.cloud/v1/search/" + Uri.encode(query) + "/all/quran-uthmani")
        val connection = url.openConnection() as HttpsURLConnection
        return try {
            connection.connectTimeout = 3000
            connection.readTimeout = 5000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != 200 || connection.contentLength > 524288) return emptyList()
            val body = connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (out.size() + n > 524288) return emptyList()
                    out.write(buffer, 0, n)
                }
                out.toString("UTF-8")
            }
            parse(body, corpus)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parse(body: String, corpus: Map<VerseId, String>): List<VerseCandidates.Suggestion> {
        val root = JSONObject(body)
        if (root.optInt("code") != 200) return emptyList()
        val matches = root.optJSONObject("data")?.optJSONArray("matches") ?: return emptyList()
        val result = mutableListOf<VerseCandidates.Suggestion>()
        for (i in 0 until minOf(matches.length(), 100)) {
            val entry = matches.optJSONObject(i) ?: continue
            val surah = entry.optJSONObject("surah")?.optInt("number") ?: continue
            val id = runCatching { VerseId(surah, entry.optInt("numberInSurah")) }.getOrNull() ?: continue
            val local = corpus[id] ?: continue
            if (!QuranOnlineTextVerifier.sameNormalizedAyah(local, entry.optString("text"))) continue
            if (result.none { it.id == id }) result.add(VerseCandidates.Suggestion(id, local, 1f))
            if (result.size >= 8) break
        }
        return result
    }
}
