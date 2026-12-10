package com.awasigogera.quranscan.reader

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.widget.EditText
import com.awasigogera.quranscan.reader.core.OfflineCorpus
import com.awasigogera.quranscan.reader.core.PrintedVerseReference
import com.awasigogera.quranscan.reader.core.QuranOnlineSearch
import com.awasigogera.quranscan.reader.core.VerseCandidates
import com.awasigogera.quranscan.reader.core.VerseId

/** User-entered search only; no automatic sharing of the camera or OCR text. */
internal object ManualAyahLookup {
    fun show(activity: Activity, suggestedText: String = "") {
        val input = EditText(activity).apply {
            setSingleLine(true)
            hint = activity.getString(R.string.scan_lookup_hint)
            setText(suggestedText.take(200))
        }
        AlertDialog.Builder(activity)
            .setTitle(R.string.scan_manual_lookup)
            .setMessage(R.string.scan_lookup_help)
            .setView(input)
            .setPositiveButton(R.string.scan_lookup_local) { _, _ ->
                val query = input.text.toString().trim().take(200)
                if (query.isNotBlank()) search(activity, query, false)
            }
            .setNeutralButton(R.string.scan_lookup_online) { _, _ ->
                val query = input.text.toString().trim().take(200)
                if (query.isNotBlank()) search(activity, query, true)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun search(activity: Activity, query: String, online: Boolean) {
        Thread {
            val results = runCatching {
                val corpus = OfflineCorpus(activity.applicationContext).asMap()
                val id = PrintedVerseReference.parse(query)
                if (online) QuranOnlineSearch.find(query, corpus)
                else if (id != null) listOfNotNull(corpus[id]?.let { VerseCandidates.Suggestion(id, it, 1f) })
                else VerseCandidates.suggest(query, corpus)
            }.getOrDefault(emptyList())
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                if (results.isEmpty()) {
                    AlertDialog.Builder(activity).setMessage(R.string.scan_lookup_empty)
                        .setPositiveButton(R.string.scan_manual_lookup) { _, _ -> show(activity) }
                        .setNeutralButton(R.string.scan_lookup_website) { _, _ -> website(activity, query) }
                        .setNegativeButton(android.R.string.cancel, null).show()
                } else {
                    val labels = results.map { it.id.surah.toString() + ":" + it.id.ayah + "\n" + it.canonicalArabic }.toTypedArray()
                    AlertDialog.Builder(activity).setTitle(R.string.scan_lookup_choose)
                        .setItems(labels) { _, index -> play(activity, results[index].id) }
                        .setNegativeButton(android.R.string.cancel, null).show()
                }
            }
        }.start()
    }

    private fun website(activity: Activity, query: String) {
        val reference = PrintedVerseReference.parse(query)
        val url = if (reference != null) Uri.parse("https://quran.com/" + reference.surah + "/" + reference.ayah)
            else Uri.parse("https://quran.com/search").buildUpon().appendQueryParameter("query", query).build()
        runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, url)) }
            .onFailure { android.widget.Toast.makeText(activity, R.string.scan_lookup_empty, android.widget.Toast.LENGTH_LONG).show() }
    }

    private fun play(activity: Activity, id: VerseId) {
        activity.startActivity(Intent(activity, RecitationActivity::class.java).apply {
            putExtra(RecitationActivity.EXTRA_SURAH, id.surah)
            putExtra(RecitationActivity.EXTRA_AYAH, id.ayah)
            putExtra(RecitationActivity.EXTRA_AUTO_PLAY, true)
        })
    }
}
