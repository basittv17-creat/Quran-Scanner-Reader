package com.awasigogera.quranscan.reader.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import com.awasigogera.quranscan.reader.core.QuranVerseCounts

/**
 * User-requested, interruptible foreground-screen download. Saved MP3s and
 * cursor survive process death. No hidden foreground service or wake lock.
 * A failed or interrupted ayah is retried; completed audio is never re-fetched.
 * All scheduling methods run on the main thread.
 */
object FullRecitationDownload {
    const val TOTAL = QuranVerseCounts.totalVerses
    private const val PREFS = "full_recitation_download"
    private const val MIN_FREE = 48L * 1024 * 1024
    private val handler = Handler(Looper.getMainLooper())
    private val owners = mutableSetOf<Any>()
    private var app: Context? = null
    private var inFlight = false
    private var generation = 0L
    private var failures = 0
    private var retryAt = 0L
    enum class Phase { IDLE, DOWNLOADING, WAITING, LOW_SPACE, COMPLETE }
    var phase = Phase.IDLE
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun requested(context: Context) = prefs(context).getBoolean("requested", false)
    fun count(context: Context) = (prefs(context).getInt("next", 1) - 1).coerceIn(0, TOTAL)
    fun ready(context: Context) = count(context) == TOTAL
    fun bytes(context: Context) = prefs(context).getLong("bytes", 0L).coerceAtLeast(0)
    fun available(context: Context) = runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrDefault(0L)

    fun attach(context: Context, owner: Any) {
        app = context.applicationContext
        owners.add(owner)
        if (requested(context)) schedule(0)
    }
    fun detach(owner: Any) {
        owners.remove(owner)
        if (owners.isEmpty()) handler.removeCallbacks(pump)
    }
    fun begin(context: Context) {
        app = context.applicationContext
        prefs(context).edit().putBoolean("requested", true).apply()
        failures = 0
        retryAt = 0
        schedule(0)
    }
    fun cancel(context: Context) {
        prefs(context).edit().putBoolean("requested", false).apply()
        generation++
        handler.removeCallbacks(pump)
        phase = Phase.IDLE
    }
    // Called when the existing cache is explicitly cleared, including from its worker.
    fun cacheCleared(context: Context) {
        prefs(context).edit().clear().apply()
        handler.post {
            generation++
            handler.removeCallbacks(pump)
            phase = Phase.IDLE
        }
    }
    fun repair(context: Context) {
        prefs(context).edit().putInt("next", 1).putLong("bytes", 0).apply()
        begin(context)
    }
    private val pump = Runnable { step() }
    private fun schedule(delay: Long) {
        handler.removeCallbacks(pump)
        if (owners.isNotEmpty()) handler.postDelayed(pump, delay)
    }
    private fun step() {
        val context = app ?: return
        if (owners.isEmpty() || inFlight || !requested(context)) return
        val done = count(context)
        if (done == TOTAL) {
            phase = Phase.COMPLETE
            return
        }
        if (available(context) < MIN_FREE) {
            phase = Phase.LOW_SPACE
            schedule(30_000)
            return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        if (now < retryAt) { schedule(retryAt - now); return }
        val key = FullRecitationSequence.key(done + 1)
        val token = generation
        inFlight = true
        phase = Phase.DOWNLOADING
        AyahAudioCache(context, OnlineReciter.ABDUL_BASIT_64).downloadIfNeeded(key) { file ->
            inFlight = false
            if (token != generation || !requested(context)) {
                schedule(0)
                return@downloadIfNeeded
            }
            if (file == null || !file.isFile) {
                failures = (failures + 1).coerceAtMost(8)
                val delay = (3000L shl failures).coerceAtMost(120_000L)
                retryAt = android.os.SystemClock.elapsedRealtime() + delay
                phase = Phase.WAITING
                schedule(delay)
            } else {
                failures = 0
                retryAt = 0
                val next = done + 2
                prefs(context).edit().putInt("next", next)
                    .putLong("bytes", bytes(context) + file.length()).apply()
                if (next > TOTAL) phase = Phase.COMPLETE
                // Pace CDN requests and yield to other cache requests.
                else schedule(250)
            }
        }
    }
}
