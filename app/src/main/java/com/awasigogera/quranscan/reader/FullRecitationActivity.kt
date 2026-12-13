package com.awasigogera.quranscan.reader

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import com.awasigogera.quranscan.reader.audio.AudioVerseKey
import com.awasigogera.quranscan.reader.audio.FullRecitationDownload
import com.awasigogera.quranscan.reader.audio.FullRecitationSequence
import com.awasigogera.quranscan.reader.audio.FullRecitationService
import com.awasigogera.quranscan.reader.core.QuranVerseCounts

/** Download consent and progress first; continuous offline playback once complete. */
class FullRecitationActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var progress: ProgressBar
    private lateinit var downloadStatus: TextView
    private lateinit var downloadControls: LinearLayout
    private lateinit var startDownload: Button
    private lateinit var cancelDownload: Button
    private lateinit var controls: LinearLayout
    private lateinit var surahs: Spinner
    private lateinit var ayahs: Spinner
    private lateinit var status: TextView
    private lateinit var playPause: Button
    private lateinit var stopPlayback: Button
    private var lastKey: AudioVerseKey? = null
    private var prompted = false
    private val tick = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            refresh()
            handler.postDelayed(this, 750)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.enableReaderEdgeToEdge()
        prompted = savedInstanceState?.getBoolean("prompted") ?: false
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(0, 65, 48))
        }
        val scroll = ScrollView(this).apply { addView(root); applyReaderInsets() }
        setContentView(scroll)
        fun label(text: String, size: Float = 17f): TextView = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(Color.WHITE); setPadding(0, 12, 0, 12)
        }
        fun button(parent: LinearLayout, title: Int, click: () -> Unit): Button =
            Button(this).apply { setText(title); isAllCaps = false; setOnClickListener { click() }; parent.addView(this, LinearLayout.LayoutParams(-1, -2)) }
        root.addView(label(getString(R.string.nav_recitation), 26f))
        root.addView(label(getString(R.string.full_reciter), 21f))
        downloadControls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(downloadControls)
        downloadStatus = label("")
        downloadControls.addView(downloadStatus)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = FullRecitationDownload.TOTAL }
        downloadControls.addView(progress, LinearLayout.LayoutParams(-1, -2))
        startDownload = button(downloadControls, R.string.full_download) { confirmDownload() }
        cancelDownload = button(downloadControls, R.string.full_cancel_download) {
            FullRecitationDownload.cancel(this); refresh()
        }
        controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(controls)
        controls.addView(label(getString(R.string.full_select_surah)))
        val names = arrayOf("Al-Fatihah", "Al-Baqarah", "Ali 'Imran", "An-Nisa", "Al-Ma'idah", "Al-An'am", "Al-A'raf", "Al-Anfal", "At-Tawbah", "Yunus", "Hud", "Yusuf", "Ar-Ra'd", "Ibrahim", "Al-Hijr", "An-Nahl", "Al-Isra", "Al-Kahf", "Maryam", "Ta-Ha", "Al-Anbiya", "Al-Hajj", "Al-Mu'minun", "An-Nur", "Al-Furqan", "Ash-Shu'ara", "An-Naml", "Al-Qasas", "Al-'Ankabut", "Ar-Rum", "Luqman", "As-Sajdah", "Al-Ahzab", "Saba", "Fatir", "Ya-Sin", "As-Saffat", "Sad", "Az-Zumar", "Ghafir", "Fussilat", "Ash-Shura", "Az-Zukhruf", "Ad-Dukhan", "Al-Jathiyah", "Al-Ahqaf", "Muhammad", "Al-Fath", "Al-Hujurat", "Qaf", "Adh-Dhariyat", "At-Tur", "An-Najm", "Al-Qamar", "Ar-Rahman", "Al-Waqi'ah", "Al-Hadid", "Al-Mujadilah", "Al-Hashr", "Al-Mumtahanah", "As-Saff", "Al-Jumu'ah", "Al-Munafiqun", "At-Taghabun", "At-Talaq", "At-Tahrim", "Al-Mulk", "Al-Qalam", "Al-Haqqah", "Al-Ma'arij", "Nuh", "Al-Jinn", "Al-Muzzammil", "Al-Muddaththir", "Al-Qiyamah", "Al-Insan", "Al-Mursalat", "An-Naba", "An-Nazi'at", "'Abasa", "At-Takwir", "Al-Infitar", "Al-Mutaffifin", "Al-Inshiqaq", "Al-Buruj", "At-Tariq", "Al-A'la", "Al-Ghashiyah", "Al-Fajr", "Al-Balad", "Ash-Shams", "Al-Layl", "Ad-Duha", "Ash-Sharh", "At-Tin", "Al-'Alaq", "Al-Qadr", "Al-Bayyinah", "Az-Zalzalah", "Al-'Adiyat", "Al-Qari'ah", "At-Takathur", "Al-'Asr", "Al-Humazah", "Al-Fil", "Quraysh", "Al-Ma'un", "Al-Kawthar", "Al-Kafirun", "An-Nasr", "Al-Masad", "Al-Ikhlas", "Al-Falaq", "An-Nas")
        surahs = Spinner(this).apply {
            adapter = ArrayAdapter(this@FullRecitationActivity, android.R.layout.simple_spinner_dropdown_item,
                names.mapIndexed { index, name -> "${index + 1}. $name" })
        }
        controls.addView(surahs, LinearLayout.LayoutParams(-1, -2))
        controls.addView(label(getString(R.string.full_select_ayah)))
        ayahs = Spinner(this)
        controls.addView(ayahs, LinearLayout.LayoutParams(-1, -2))
        fun setAyahs(surah: Int, selected: Int = 1) {
            ayahs.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
                (1..QuranVerseCounts.counts[surah - 1]).map { it.toString() })
            ayahs.setSelection(selected.coerceIn(1, QuranVerseCounts.counts[surah - 1]) - 1)
        }
        val saved = FullRecitationService.savedKey(this)
        var ayahSurah = saved.surah
        surahs.setSelection(saved.surah - 1)
        setAyahs(saved.surah, saved.ayah)
        surahs.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, index: Int, id: Long) {
                if (ayahSurah != index + 1) {
                    ayahSurah = index + 1
                    val current = FullRecitationService.current(this@FullRecitationActivity).key
                    setAyahs(ayahSurah, if (lastKey == current && current.surah == ayahSurah) current.ayah else 1)
                }
            }
        }
        status = label("")
        controls.addView(status)
        playPause = button(controls, R.string.full_play) { playSelection() }
        button(controls, R.string.full_next_ayah) { next(false) }
        button(controls, R.string.full_next_surah) { next(true) }
        stopPlayback = button(controls, R.string.full_stop) { FullRecitationService.command(this, FullRecitationService.STOP) }
        button(root, R.string.full_existing_player) { startActivity(Intent(this, RecitationActivity::class.java)) }
        button(root, R.string.nav_back) { finish() }
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("prompted", prompted)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        FullRecitationDownload.attach(this, this)
        handler.post(tick)
        if (!prompted && !FullRecitationDownload.requested(this) && !FullRecitationDownload.ready(this) && FullRecitationDownload.count(this) == 0) {
            prompted = true
            confirmDownload()
        }
    }

    override fun onStop() {
        handler.removeCallbacks(tick)
        FullRecitationDownload.detach(this)
        super.onStop()
    }

    private fun confirmDownload() {
        AlertDialog.Builder(this).setTitle(R.string.full_download)
            .setMessage(R.string.full_download_consent)
            .setPositiveButton(R.string.full_download) { _, _ ->
                FullRecitationDownload.begin(this)
                refresh()
            }.setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun selected(): AudioVerseKey {
        val s = (surahs.selectedItemPosition + 1).coerceIn(1, 114)
        val a = (ayahs.selectedItemPosition + 1).coerceIn(1, QuranVerseCounts.counts[s - 1])
        return AudioVerseKey(s, a)
    }

    private fun playSelection() {
        if (!FullRecitationDownload.ready(this)) return
        FullRecitationService.toggle(this, selected())
    }

    private fun next(surah: Boolean) {
        val snapshot = FullRecitationService.current(this@FullRecitationActivity)
        val base = if (snapshot.playing || snapshot.state == PlaybackState.STATE_PAUSED) snapshot.key else selected()
        val key = if (surah) FullRecitationSequence.nextSurah(base) else FullRecitationSequence.nextAyah(base)
        if (key == null) {
            Toast.makeText(this, R.string.full_end, Toast.LENGTH_SHORT).show()
            return
        }
        FullRecitationService.command(this, FullRecitationService.PLAY, key, restart = true)
    }

    private fun refresh() {
        val count = FullRecitationDownload.count(this)
        val requested = FullRecitationDownload.requested(this)
        val ready = FullRecitationDownload.ready(this)
        progress.progress = count
        downloadControls.visibility = if (ready) View.GONE else View.VISIBLE
        controls.visibility = if (ready) View.VISIBLE else View.GONE
        startDownload.visibility = if (requested) View.GONE else View.VISIBLE
        cancelDownload.visibility = if (requested) View.VISIBLE else View.GONE
        val phase = when {
            ready -> R.string.full_ready
            !requested -> R.string.full_download_idle
            FullRecitationDownload.phase == FullRecitationDownload.Phase.LOW_SPACE -> R.string.full_low_space
            FullRecitationDownload.phase == FullRecitationDownload.Phase.WAITING -> R.string.full_waiting
            else -> R.string.full_downloading
        }
        downloadStatus.text = getString(phase) + "\n" + getString(R.string.full_progress, count, FullRecitationDownload.TOTAL,
            FullRecitationDownload.bytes(this) / 1_000_000L, count * 100 / FullRecitationDownload.TOTAL)
        val snapshot = FullRecitationService.current(this@FullRecitationActivity)
        if (ready) {
            playPause.setText(when {
                snapshot.playing -> R.string.full_pause
                snapshot.state == PlaybackState.STATE_PAUSED -> R.string.full_resume
                else -> R.string.full_play
            })
            stopPlayback.isEnabled = snapshot.playing || snapshot.state == PlaybackState.STATE_PAUSED
            // Pause/Resume always refers to the current ayah; Stop unlocks a new selection.
            surahs.isEnabled = !snapshot.playing && snapshot.state != PlaybackState.STATE_PAUSED
            ayahs.isEnabled = surahs.isEnabled
            val current = if (snapshot.state == PlaybackState.STATE_NONE) FullRecitationService.savedKey(this) else snapshot.key
            if (snapshot.state != PlaybackState.STATE_NONE && current != lastKey) {
                lastKey = current
                surahs.setSelection(current.surah - 1)
                ayahs.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
                    (1..QuranVerseCounts.counts[current.surah - 1]).map { it.toString() })
                ayahs.setSelection(current.ayah - 1)
            }
            val message = when {
                snapshot.error != 0 -> getString(snapshot.error)
                snapshot.state == PlaybackState.STATE_BUFFERING -> getString(R.string.full_buffering)
                snapshot.playing -> getString(R.string.full_playing)
                snapshot.state == PlaybackState.STATE_PAUSED -> getString(R.string.full_paused)
                else -> getString(R.string.full_ready)
            }
            status.text = message + "\n" + getString(R.string.full_verse_reference, current.surah, current.ayah)
        }
    }
}
