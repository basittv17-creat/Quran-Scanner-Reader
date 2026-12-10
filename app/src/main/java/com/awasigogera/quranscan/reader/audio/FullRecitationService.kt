package com.awasigogera.quranscan.reader.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.awasigogera.quranscan.reader.FullRecitationActivity
import com.awasigogera.quranscan.reader.R
import com.awasigogera.quranscan.reader.core.QuranVerseCounts
import java.io.FileInputStream
import java.util.concurrent.Executors

/** User-initiated local playback only. No networking or auto-start at boot. */
class FullRecitationService : Service() {
    private lateinit var session: MediaSession
    private lateinit var player: OfflineAyahPlayer
    private lateinit var notifications: NotificationManager
    private val worker = Executors.newSingleThreadExecutor()
    private var key = AudioVerseKey(1, 1)
    private var position = 0
    private var token = 0L
    private var foreground = false
    private var destroyed = false
    private var active = false

    override fun onCreate() {
        super.onCreate()
        notifications = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.full_playback_channel), NotificationManager.IMPORTANCE_LOW))
        }
        val saved = savedKey(this)
        key = saved
        position = prefs(this).getInt("position", 0).coerceAtLeast(0)
        session = MediaSession(this, "QuranOfflineRecitation").apply {
            setSessionActivity(openPlayer(this@FullRecitationService))
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { if (!active) play(key, position) }
                override fun onPause() { pause() }
                override fun onStop() { finishPlayback() }
                override fun onSkipToNext() { next(false) }
            })
            isActive = true
        }
        player = OfflineAyahPlayer(this,
            onFinished = {
                if (active) FullRecitationSequence.nextAyah(key)?.let { play(it, 0) } ?: finishPlayback()
            },
            onError = { fail(it) },
            onInterrupted = { pause() },
            keepAwake = true,
            onStarted = {
                if (active && !destroyed) {
                    publish(PlaybackState.STATE_PLAYING)
                    updateMediaNotification(true)
                }
            })
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PLAY -> {
                val s = intent.getIntExtra("surah", key.surah)
                val a = intent.getIntExtra("ayah", key.ayah)
                if (!QuranVerseCounts.valid(s, a)) { finishPlayback(); return START_NOT_STICKY }
                val selected = AudioVerseKey(s, a)
                val restart = intent.getBooleanExtra("restart", false)
                if (!active || selected != key || restart) {
                    play(selected, if (selected == key && !restart) position else 0)
                }
            }
            PAUSE -> pause()
            STOP -> finishPlayback()
            NEXT -> next(false)
            NEXT_SURAH -> next(true)
            else -> finishPlayback()
        }
        return START_NOT_STICKY
    }

    private fun persist(paused: Boolean = false) {
        prefs(this).edit().putInt("surah", key.surah).putInt("ayah", key.ayah)
            .putInt("position", position).putBoolean("paused", paused).apply()
    }

    private fun play(selected: AudioVerseKey, start: Int) {
        token++
        val request = token
        val resumePrepared = !active && selected == key && start == position && player.canResume()
        if (!resumePrepared) player.stop()
        key = selected
        position = start.coerceAtLeast(0)
        active = true
        persist()
        publish(PlaybackState.STATE_BUFFERING)
        // Start the user-visible media foreground service before requesting audio focus.
        try {
            startForeground(NOTIFICATION, notification(true))
            foreground = true
        } catch (_: Exception) {
            fail(R.string.audio_playback_failed)
            return
        }
        if (!FullRecitationDownload.ready(this)) {
            fail(R.string.full_pack_incomplete)
            return
        }
        if (resumePrepared) {
            player.resume()
            return
        }
        worker.execute {
            val file = runCatching {
                AyahAudioCache(applicationContext, OnlineReciter.ABDUL_BASIT_64).cachedFile(selected)
            }.getOrNull()
            android.os.Handler(mainLooper).post {
                if (destroyed || request != token || !active) return@post
                if (file == null) {
                    FullRecitationDownload.repair(applicationContext)
                    fail(R.string.full_pack_incomplete)
                } else {
                    try {
                        FileInputStream(file).use { player.play(it.fd, startMs = position) }
                    } catch (_: Exception) {
                        fail(R.string.audio_playback_failed)
                    }
                }
            }
        }
    }

    private fun pause() {
        if (!active) {
            if (snapshot.state != PlaybackState.STATE_PAUSED) stopSelf()
            return
        }
        token++
        position = player.currentPositionMs() ?: position
        active = false
        player.pause()
        if (snapshot.error != 0 || destroyed) return
        persist(paused = true)
        publish(PlaybackState.STATE_PAUSED)
        if (foreground) {
            stopForeground(STOP_FOREGROUND_DETACH)
            foreground = false
        }
        updateMediaNotification(false)
    }

    private fun next(surah: Boolean) {
        val next = if (surah) FullRecitationSequence.nextSurah(key) else FullRecitationSequence.nextAyah(key)
        if (next == null) {
            // A notification action may have just started a foreground service.
            if (!foreground) {
                try { startForeground(NOTIFICATION, notification(false)); foreground = true }
                catch (_: Exception) { /* stop rather than continuing */ }
            }
            finishPlayback()
        } else play(next, 0)
    }

    private fun fail(message: Int) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
        finishPlayback(message)
    }

    private fun finishPlayback(error: Int = 0) {
        token++
        active = false
        position = 0
        if (::player.isInitialized) player.stop()
        persist()
        publish(PlaybackState.STATE_STOPPED, error)
        session.isActive = false
        if (foreground) stopForeground(STOP_FOREGROUND_REMOVE)
        foreground = false
        notifications.cancel(NOTIFICATION)
        stopSelf()
    }

    private fun publish(state: Int, error: Int = 0) {
        snapshot = Snapshot(key, active, state, error)
        if (state == PlaybackState.STATE_BUFFERING) session.isActive = true
        session.setMetadata(MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, getString(R.string.full_verse_reference, key.surah, key.ayah))
            .putString(MediaMetadata.METADATA_KEY_ARTIST, getString(R.string.full_reciter))
            .build())
        session.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_STOP or PlaybackState.ACTION_SKIP_TO_NEXT)
            .setState(state, position.toLong(), if (state == PlaybackState.STATE_PLAYING) 1f else 0f)
            .build())
    }

    // Android 13+ explicitly exempts MediaSession notifications from POST_NOTIFICATIONS.
    // This is only used for the MediaStyle notification with this active session's token.
    // https://developer.android.com/develop/ui/views/notifications/notification-permission
    @android.annotation.SuppressLint("NotificationPermission")
    private fun updateMediaNotification(playing: Boolean) {
        notifications.notify(NOTIFICATION, notification(playing))
    }

    private fun notification(playing: Boolean): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(R.string.full_reciter))
            .setContentText(getString(R.string.full_verse_reference, key.surah, key.ayah))
            .setContentIntent(openPlayer(this))
            .setOnlyAlertOnce(true)
            .setOngoing(playing)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .addAction(Notification.Action.Builder(if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                getString(if (playing) R.string.full_pause else R.string.full_resume),
                actionIntent(if (playing) PAUSE else PLAY, 1)).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, getString(R.string.full_next_ayah), actionIntent(NEXT, 2)).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_ff, getString(R.string.full_next_surah), actionIntent(NEXT_SURAH, 4)).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.full_stop), actionIntent(STOP, 3)).build())
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 3))
            .build()
    }

    private fun actionIntent(action: String, code: Int): PendingIntent {
        val intent = Intent(this, FullRecitationService::class.java).setAction(action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= 26 && (action == PLAY || action == NEXT || action == NEXT_SURAH))
            PendingIntent.getForegroundService(this, code, intent, flags)
        else PendingIntent.getService(this, code, intent, flags)
    }

    override fun onDestroy() {
        destroyed = true
        token++
        active = false
        if (::player.isInitialized) player.release()
        if (::session.isInitialized) { session.isActive = false; session.release() }
        worker.shutdownNow()
        notifications.cancel(NOTIFICATION)
        snapshot = if (prefs(this).getBoolean("paused", false))
            Snapshot(key, false, PlaybackState.STATE_PAUSED)
        else snapshot.copy(playing = false, state = PlaybackState.STATE_STOPPED)
        super.onDestroy()
    }

    data class Snapshot(val key: AudioVerseKey, val playing: Boolean, val state: Int, val error: Int = 0)
    companion object {
        private const val CHANNEL = "offline_recitation_playback"
        private const val NOTIFICATION = 451
        const val PLAY = "com.awasigogera.quranscan.reader.full.PLAY"
        const val PAUSE = "com.awasigogera.quranscan.reader.full.PAUSE"
        const val STOP = "com.awasigogera.quranscan.reader.full.STOP"
        const val NEXT = "com.awasigogera.quranscan.reader.full.NEXT"
        const val NEXT_SURAH = "com.awasigogera.quranscan.reader.full.NEXT_SURAH"
        var snapshot = Snapshot(AudioVerseKey(1, 1), false, PlaybackState.STATE_NONE)
            private set
        fun current(context: Context): Snapshot {
            if (snapshot.state == PlaybackState.STATE_NONE && prefs(context).getBoolean("paused", false)) {
                return Snapshot(savedKey(context), false, PlaybackState.STATE_PAUSED)
            }
            return snapshot
        }
        fun toggle(context: Context, selection: AudioVerseKey? = null) {
            val current = current(context)
            if (current.playing) command(context, PAUSE)
            else if (current.state == PlaybackState.STATE_PAUSED) command(context, PLAY, current.key)
            else command(context, PLAY, selection ?: savedKey(context), restart = true)
        }
        private fun prefs(context: Context) = context.getSharedPreferences("full_recitation_player", Context.MODE_PRIVATE)
        fun savedKey(context: Context): AudioVerseKey {
            val s = prefs(context).getInt("surah", 1)
            val a = prefs(context).getInt("ayah", 1)
            return if (QuranVerseCounts.valid(s, a)) AudioVerseKey(s, a) else AudioVerseKey(1, 1)
        }
        private fun openPlayer(context: Context): PendingIntent = PendingIntent.getActivity(context, 450,
            Intent(context, FullRecitationActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun command(context: Context, action: String, key: AudioVerseKey? = null, restart: Boolean = false) {
            val intent = Intent(context, FullRecitationService::class.java).setAction(action)
            if (key != null) intent.putExtra("surah", key.surah).putExtra("ayah", key.ayah).putExtra("restart", restart)
            try {
                if (action == PLAY || action == NEXT || action == NEXT_SURAH) ContextCompat.startForegroundService(context, intent)
                else context.startService(intent)
            } catch (_: Exception) {
                Toast.makeText(context, R.string.audio_playback_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
}
