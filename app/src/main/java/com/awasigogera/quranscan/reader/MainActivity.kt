package com.awasigogera.quranscan.reader

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.drawerlayout.widget.DrawerLayout
import androidx.core.view.GravityCompat
import com.awasigogera.quranscan.reader.core.CropBounds
import com.awasigogera.quranscan.reader.core.GalleryImageState
import com.awasigogera.quranscan.reader.core.OfflineCorpus
import com.awasigogera.quranscan.reader.audio.WordHighlightText
import com.awasigogera.quranscan.reader.audio.OnlineReciter
import com.awasigogera.quranscan.reader.audio.FullRecitationDownload
import com.awasigogera.quranscan.reader.audio.FullRecitationService
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.awasigogera.quranscan.reader.core.ScanVerseReview
import com.awasigogera.quranscan.reader.core.AutomaticQuranLookup
import com.awasigogera.quranscan.reader.core.VerseId
import com.awasigogera.quranscan.reader.ocr.OfflineArabicOcr
import com.awasigogera.quranscan.reader.ocr.AdvancedOcrModels
import java.util.concurrent.Executors

/** Phase 6 Android-native development app. CameraX live scanner is in LiveScanActivity.
 * Gallery OCR remains available. A uniquely matched ayah streams once and is cached for offline replay.
 */
class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var drawer: DrawerLayout
    private val preferences by lazy { getSharedPreferences("quran_reader_settings", MODE_PRIVATE) }
    private enum class Destination { HOME, SETTINGS, HELP, ABOUT, PREVIEW }

    private var destination = Destination.HOME
    private var arabicSize = 25
    private val bg = Color.rgb(0, 65, 48)
    private val gold = Color.rgb(216, 173, 86)
    private val panel = Color.rgb(12, 91, 71)
    private val worker = Executors.newSingleThreadExecutor()
    private val pickImage = 101
    @Volatile private var scanToken = 0
    private var galleryBusy = false
    private var galleryScanScreen = false
    private var reopenGalleryOnStart = false
    private var galleryStarted = false
    private var galleryUri: Uri? = null
    private var galleryBitmap: Bitmap? = null
    private var galleryCrop: GalleryCropView? = null
    private var gallerySelection: CropBounds? = null
    private var designPreview: android.webkit.WebView? = null
    private var profile = OfflineArabicOcr.Profile.AUTO
    private val playbackHandler = Handler(Looper.getMainLooper())
    private var homePlayback: LinearLayout? = null
    private var homePlaybackLabel: TextView? = null
    private var homePlaybackToggle: Button? = null
    private var homePlaybackStop: Button? = null
    private val playbackTick = object : Runnable {
        override fun run() {
            refreshHomePlayback()
            playbackHandler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        window.enableReaderEdgeToEdge()
        arabicSize = preferences.getInt("arabic_size", 25).coerceIn(21, 37)
        profile = runCatching {
            OfflineArabicOcr.Profile.valueOf(getSharedPreferences("quran_reader_settings", MODE_PRIVATE).getString("profile", "AUTO")!!)
        }.getOrDefault(OfflineArabicOcr.Profile.AUTO)
        val restoredUri = savedInstanceState?.getString("gallery_uri")?.takeIf { galleryUriScheme(it) }?.let(Uri::parse)
        val restoredCrop = GalleryImageState.savedSelection(savedInstanceState?.getIntArray("gallery_selection"))
        if (restoredUri != null) {
            galleryUri = restoredUri
            gallerySelection = restoredCrop
            reopenGalleryOnStart = true
            return
        }
        when (savedInstanceState?.getString("destination")) {
            Destination.SETTINGS.name -> settings()
            Destination.HELP.name -> help()
            Destination.ABOUT.name -> about()
            Destination.PREVIEW.name -> preview()
            else -> home()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("destination", destination.name)
        galleryUri?.let { outState.putString("gallery_uri", it.toString()) }
        (galleryCrop?.selectedBounds() ?: gallerySelection)?.let {
            outState.putIntArray("gallery_selection", intArrayOf(it.left, it.top, it.right, it.bottom))
        }
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        FullRecitationDownload.attach(this, this)
        playbackHandler.removeCallbacks(playbackTick)
        playbackHandler.post(playbackTick)
        galleryStarted = true
        if (reopenGalleryOnStart) {
            galleryUri?.let { openGalleryImage(it, gallerySelection, autoProcess = gallerySelection == null) }
        }
    }

    override fun onStop() {
        FullRecitationDownload.detach(this)
        playbackHandler.removeCallbacks(playbackTick)
        galleryStarted = false
        if (galleryBusy) {
            scanToken++
            galleryBusy = false
            reopenGalleryOnStart = true
        }
        super.onStop()
    }

    override fun onDestroy() {
        scanToken++
        releaseDesignPreview()
        releaseGalleryPreview()
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun screen(title: String, page: Destination = Destination.HOME, keepGallery: Boolean = false) {
        destination = page
        homePlayback = null
        homePlaybackLabel = null
        homePlaybackToggle = null
        homePlaybackStop = null
        scanToken++ // Navigation invalidates pending gallery results.
        releaseDesignPreview()
        releaseGalleryPreview()
        galleryBusy = false
        galleryScanScreen = false
        reopenGalleryOnStart = false
        if (!keepGallery) clearGalleryState()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(22, 26, 22, 22)
        }
        drawer = DrawerLayout(this)
        val content = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
            applyReaderInsets()
        }
        drawer.addView(content, DrawerLayout.LayoutParams(-1, -1))
        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 32, 16, 24)
            setBackgroundColor(bg)
        }
        fun item(title: String, click: () -> Unit) {
            side.addView(Button(this).apply {
                text = title; isAllCaps = false; setTextColor(Color.WHITE)
                setOnClickListener { drawer.closeDrawers(); click() }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        side.addView(TextView(this).apply { text = getString(R.string.reader_title); textSize = 23f; setTextColor(gold) })
        item(getString(R.string.nav_home)) { home() }
        item(getString(R.string.nav_camera)) { camera() }
        item(getString(R.string.nav_gallery)) { gallery() }
        item(getString(R.string.nav_recitation)) { openFullRecitation() }
        item(getString(R.string.nav_settings)) { settings() }
        item(getString(R.string.nav_help)) { help() }
        item(getString(R.string.nav_about)) { about() }
        item(getString(R.string.nav_exit)) { finishAndRemoveTask() }
        drawer.addView(ScrollView(this).apply {
            addView(side)
            applyReaderInsets()
        }, DrawerLayout.LayoutParams(
            (280 * resources.displayMetrics.density).toInt(), -1, Gravity.START))
        setContentView(drawer)
        root.addView(Button(this).apply {
            text = getString(R.string.nav_menu); contentDescription = getString(R.string.nav_menu_description)
            isAllCaps = false
            minHeight = (48 * resources.displayMetrics.density).toInt()
            setOnClickListener { drawer.openDrawer(GravityCompat.START) }
        }, LinearLayout.LayoutParams(-2, -2))
        label(title, 25, gold)
    }
    private fun label(value: String, size: Int = 17, color: Int = Color.WHITE, arabic: Boolean = false): TextView {
        val view = TextView(this).apply {
            text = value
            textSize = if (arabic) maxOf(size, arabicSize).toFloat() else size.toFloat()
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(6, 12, 6, 12)
            if (arabic) textDirection = View.TEXT_DIRECTION_RTL
        }
        root.addView(view, LinearLayout.LayoutParams(-1, -2))
        return view
    }
    private fun action(text: String, onClick: () -> Unit) {
        root.addView(Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 16f
            minHeight = (48 * resources.displayMetrics.density).toInt()
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = 18f * resources.displayMetrics.density
                setStroke((1f * resources.displayMetrics.density).toInt(), gold)
            }
            setPadding(12, 16, 12, 16)
            setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, 7, 0, 7)
        })
    }

    private fun home() {
        screen(getString(R.string.reader_title))
        val token = scanToken
        val openingVerse = TextView(this).apply {
            visibility = View.GONE
            textDirection = View.TEXT_DIRECTION_RTL
            textSize = arabicSize.toFloat()
            setTextColor(gold)
            gravity = Gravity.CENTER
        }
        root.addView(openingVerse)
        val corpusStatus = TextView(this).apply {
            text = getString(R.string.home_corpus_loading)
            setTextColor(gold)
            gravity = Gravity.CENTER
        }
        root.addView(corpusStatus)
        worker.execute {
            val db = OfflineCorpus(applicationContext)
            val complete = runCatching { db.isComplete() }.getOrNull()
            val firstAyah = if (complete == true) db.find(VerseId(1, 1)) else null
            val status = when (complete) {
                true -> getString(R.string.home_corpus_available, db.count())
                false -> getString(R.string.home_corpus_incomplete)
                null -> getString(R.string.home_corpus_invalid)
            }
            runOnUiThread {
                if (token != scanToken || isFinishing || isDestroyed) return@runOnUiThread
                corpusStatus.text = status
                if (firstAyah != null) {
                    openingVerse.text = firstAyah
                    openingVerse.visibility = View.VISIBLE
                }
            }
        }
        action(getString(R.string.nav_camera)) { camera() }
        action(getString(R.string.nav_gallery)) { gallery() }
        action(getString(R.string.nav_recitation)) { openFullRecitation() }
        addHomePlayback()
        action(getString(R.string.nav_settings)) { settings() }
        action(getString(R.string.nav_help)) { help() }
        label(getString(R.string.home_privacy), 12)
    }

    private fun addHomePlayback() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
        }
        val label = TextView(this).apply {
            setTextColor(gold)
            gravity = Gravity.CENTER
            textSize = 15f
        }
        container.addView(label)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val toggle = Button(this).apply {
            isAllCaps = false
            setText(R.string.full_play)
            setOnClickListener { FullRecitationService.toggle(this@MainActivity) }
        }
        val stop = Button(this).apply {
            isAllCaps = false
            setText(R.string.full_stop)
            setOnClickListener { FullRecitationService.command(this@MainActivity, FullRecitationService.STOP) }
        }
        row.addView(toggle, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(stop, LinearLayout.LayoutParams(0, -2, 1f))
        container.addView(row)
        root.addView(container, LinearLayout.LayoutParams(-1, -2))
        homePlayback = container
        homePlaybackLabel = label
        homePlaybackToggle = toggle
        homePlaybackStop = stop
        refreshHomePlayback()
    }

    private fun refreshHomePlayback() {
        val container = homePlayback ?: return
        val state = FullRecitationService.current(this)
        val paused = state.state == PlaybackState.STATE_PAUSED
        val available = FullRecitationDownload.ready(this)
        container.visibility = if (available || state.playing || paused) View.VISIBLE else View.GONE
        homePlaybackToggle?.isEnabled = available
        homePlaybackToggle?.setText(when {
            state.playing -> R.string.full_pause
            paused -> R.string.full_resume
            else -> R.string.full_play
        })
        homePlaybackStop?.isEnabled = state.playing || paused
        val key = if (state.state == PlaybackState.STATE_NONE) FullRecitationService.savedKey(this) else state.key
        homePlaybackLabel?.text = getString(R.string.full_verse_reference, key.surah, key.ayah)
    }

    private fun openFullRecitation() {
        startActivity(Intent(this, FullRecitationActivity::class.java))
    }

    private fun recitation(surah: Int = 1, ayah: Int = 1, scannedText: String? = null, autoPlay: Boolean = false, firstWord: Int = -1, wordCount: Int = 0) {
        startActivity(Intent(this, RecitationActivity::class.java).apply {
            putExtra(RecitationActivity.EXTRA_SURAH, surah)
            putExtra(RecitationActivity.EXTRA_AYAH, ayah)
            putExtra(RecitationActivity.EXTRA_AUTO_PLAY, autoPlay)
            putExtra(RecitationActivity.EXTRA_FIRST_WORD, firstWord)
            putExtra(RecitationActivity.EXTRA_WORD_COUNT, wordCount)
            scannedText?.let {
                putExtra(RecitationActivity.EXTRA_SCANNED_TEXT, it.take(RecitationActivity.MAX_COMPARISON_LENGTH))
            }
        })
    }

    private fun camera() {
        startActivity(Intent(this, LiveScanActivity::class.java))
    }
    private fun gallery() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(intent, pickImage)
    }
    @Deprecated("Temporary camera/gallery prototype")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || requestCode != pickImage) return
        val uri = data?.data
        if (uri == null || !galleryUriScheme(uri.toString())) {
            message(getString(R.string.gallery_open_error))
            return
        }
        retainGalleryPermission(uri, data.flags)
        if (galleryStarted) {
            openGalleryImage(uri, autoProcess = true)
        } else {
            galleryUri = uri
            gallerySelection = null
            reopenGalleryOnStart = true
        }
    }

    private fun galleryUriScheme(value: String): Boolean =
        Uri.parse(value).let { it.scheme == "content" && !it.authority.isNullOrEmpty() }

    private fun retainGalleryPermission(uri: Uri, flags: Int) {
        val previous = preferences.getString(GALLERY_GRANT, null)
        if (previous != uri.toString()) releaseGalleryPermission()
        val read = Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (flags and read == 0 || flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION == 0) return
        try {
            contentResolver.takePersistableUriPermission(uri, read)
            preferences.edit().putString(GALLERY_GRANT, uri.toString()).apply()
        } catch (_: SecurityException) {
            // The temporary grant may still allow previewing this image.
        }
    }

    private fun releaseGalleryPermission() {
        val uri = preferences.getString(GALLERY_GRANT, null) ?: return
        try {
            contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // The provider may already have withdrawn the grant.
        }
        preferences.edit().remove(GALLERY_GRANT).apply()
    }

    private fun clearGalleryState() {
        galleryUri = null
        gallerySelection = null
        releaseGalleryPermission()
    }

    private fun openGalleryImage(uri: Uri, selection: CropBounds? = null, autoProcess: Boolean = false) {
        screen(getString(R.string.gallery_opening), keepGallery = true)
        galleryUri = uri
        gallerySelection = selection
        galleryBusy = true
        val token = scanToken
        label(getString(R.string.gallery_preparing), 16)
        action(getString(R.string.gallery_cancel)) { home() }
        galleryWorker.execute {
            if (token != scanToken) return@execute
            val bitmap = decodeGalleryPreview(contentResolver, uri) { token == scanToken }
            runOnUiThread {
                if (token != scanToken || isFinishing || isDestroyed) {
                    bitmap?.recycle()
                    return@runOnUiThread
                }
                if (bitmap == null) {
                    message(getString(R.string.gallery_open_error))
                    home()
                } else if (autoProcess) {
                    // Gallery uploads and screenshots scan immediately. Keep Crop & retry.
                    galleryBitmap = bitmap
                    startGalleryScan(uri, bitmap, CropBounds(0, 0, bitmap.width, bitmap.height), false)
                } else previewGalleryCrop(uri, bitmap, selection)
            }
        }
    }

    private fun previewGalleryCrop(uri: Uri, bitmap: Bitmap, selection: CropBounds?) {
        screen(getString(R.string.gallery_select_text), keepGallery = true)
        galleryUri = uri
        galleryBitmap = bitmap
        label(getString(R.string.gallery_crop_help), 15)
        val crop = GalleryCropView(this).apply { setImage(bitmap, selection) }
        galleryCrop = crop
        root.addView(crop, LinearLayout.LayoutParams(-1, (240 * resources.displayMetrics.density).toInt()))
        action(getString(R.string.gallery_scan_crop)) { startGalleryScan(uri, bitmap, crop.selectedBounds(), true) }
        action(getString(R.string.gallery_scan_full)) { startGalleryScan(uri, bitmap, crop.selectedBounds(), false) }
        action(getString(R.string.gallery_cancel)) { home() }
    }

    private fun releaseGalleryPreview() {
        galleryCrop?.let { root.removeView(it) }
        galleryCrop = null
        galleryBitmap?.recycle()
        galleryBitmap = null
    }

    private fun startGalleryScan(uri: Uri, bitmap: Bitmap, selection: CropBounds, cropToSelection: Boolean) {
        if (galleryBitmap !== bitmap) return
        galleryBitmap = null // The gallery worker owns the detached preview.
        screen(getString(R.string.gallery_offline_ocr), keepGallery = true)
        galleryScanScreen = true
        galleryUri = uri
        gallerySelection = selection
        galleryBusy = true
        val token = scanToken
        val scanProfile = profile
        val scanning = label(getString(R.string.gallery_ocr_in_progress), 17, gold)
        label(getString(R.string.gallery_local_profile, getString(profileLabel(scanProfile))), 13)
        val progress = ScanProgressView(this).apply { show(R.string.scan_stage_ocr) }
        root.addView(progress)
        action(getString(R.string.nav_home)) { home() }
        galleryWorker.execute {
            var input = bitmap
            val response = try {
                if (token != scanToken) return@execute
                runCatching {
                    if (cropToSelection) {
                        input = Bitmap.createBitmap(bitmap, selection.left, selection.top,
                            selection.width, selection.height)
                    }
                    if (token != scanToken) return@execute
                    val ocr = OfflineArabicOcr(applicationContext).read(input, scanProfile, selectedRegion = cropToSelection, tryRotations = true, onRecovery = {
                        runOnUiThread { if (token == scanToken) { progress.show(R.string.scan_stage_font_recovery); scanning.setText(R.string.scan_stage_font_recovery) } }
                    })
                    if (token != scanToken) return@execute
                    runOnUiThread { if (token == scanToken) { progress.show(R.string.scan_stage_local); scanning.setText(R.string.scan_stage_local) } }
                    val db = OfflineCorpus(applicationContext)
                    val complete = db.isComplete()
                    val readings = listOf(ocr.rawUnverifiedText, ocr.sparseText) + ocr.supplementalReadings + ocr.lineAlternatives
                    val local = ScanVerseReview.evaluate(ocr.rawUnverifiedText, ocr.sparseText,
                        ocr.supplementalReadings, ocr.lineAlternatives, db.asMap())
                    val advancedRequest = if (token == scanToken && complete) OcrScanFeedback.requestIfUncertain(applicationContext, ocr, local) else null
                    val review = AutomaticQuranLookup.resolve(local, readings, db.asMap(),
                        preferences.getBoolean(AutomaticQuranLookup.PREFERENCE, false), onOnlineStart = {
                            runOnUiThread { if (token == scanToken) { progress.show(R.string.scan_stage_online); scanning.setText(R.string.scan_stage_online) } }
                        }) { token == scanToken }
                    Triple(ocr, review, complete to advancedRequest)
                }
            } finally {
                if (input !== bitmap) input.recycle()
                bitmap.recycle()
            }
            runOnUiThread {
                if (token != scanToken || isFinishing || isDestroyed) return@runOnUiThread
                galleryBusy = false
                progress.hide()
                root.removeView(progress)
                root.removeView(scanning)
                response.onSuccess { (ocr, review, completion) ->
                    val (complete, advancedRequest) = completion
                    val candidates = review.candidates
                    val autoVerse = review.autoVerse
                    label(getString(when {
                        review.onlineFound -> R.string.scan_stage_online_found
                        review.onlineAttempted -> R.string.scan_stage_online_done
                        candidates.isNotEmpty() -> R.string.scan_stage_local_found
                        else -> R.string.scan_stage_local_empty
                    }), 15, gold)
                    if (autoVerse != null && hasWindowFocus()) {
                        recitation(autoVerse.surah, autoVerse.ayah, ocr.rawUnverifiedText, autoPlay = true)
                    }
                    val scannedText = ocr.previewText
                    if (scannedText.isBlank() && candidates.isEmpty()) {
                        label(getString(R.string.gallery_no_arabic), 15)
                    } else if (candidates.isEmpty()) {
                        label(getString(R.string.gallery_ocr_unverified), 15, gold)
                        val raw = TextView(this).apply {
                            text = scannedText.take(2000)
                            textSize = 21f
                            setTextColor(Color.WHITE)
                            textDirection = View.TEXT_DIRECTION_RTL
                            gravity = Gravity.START
                            layoutDirection = View.LAYOUT_DIRECTION_RTL
                            setPadding(12, 12, 12, 12)
                        }
                        root.addView(raw, LinearLayout.LayoutParams(-1, -2))
                    }
                    if (!complete) label(getString(R.string.gallery_no_corpus), 14, gold)
                    else if (candidates.isEmpty()) {
                        label(getString(R.string.gallery_no_candidate), 14)
                        action(getString(R.string.nav_recitation)) { recitation() }
                    } else {
                        label(getString(R.string.gallery_possible_matches), 14, gold)
                        if (candidates.any { it.wordCount == 1 }) {
                            label(getString(R.string.scan_single_word_note), 13, gold)
                        }
                        candidates.forEach { c ->
                            val reference = candidateReference(c)
                            label(reference, 15, gold)
                            label(c.canonicalArabic, 17, gold, true).apply {
                                text = WordHighlightText.decorate(c.canonicalArabic, c.firstWord, c.wordCount)
                            }
                            action(getString(R.string.scan_confirm_play, reference)) {
                                recitation(c.id.surah, c.id.ayah, scannedText, autoPlay = true,
                                    firstWord = c.firstWord, wordCount = c.wordCount)
                            }
                        }
                    }
                    action(getString(R.string.scan_manual_lookup)) { ManualAyahLookup.show(this, scannedText) }
                    label(resources.getQuantityString(R.plurals.scan_processing_summary, ocr.variantsChecked,
                        ocr.variantsChecked, ocr.elapsedMs), 12)
                    OcrScanFeedback.messages(this, ocr, advancedRequest).forEach { label(it, 13) }
                    ocr.quality.guidance(this)?.let { label(it, 13) }
                }.onFailure {
                    label(getString(R.string.gallery_scan_error), 14, gold)
                }
                action(getString(R.string.nav_back)) { openGalleryImage(uri, selection) }
            }
        }
    }

    private fun profileLabel(value: OfflineArabicOcr.Profile): Int = when (value) {
        OfflineArabicOcr.Profile.AUTO -> R.string.profile_auto
        OfflineArabicOcr.Profile.INDO_PAK -> R.string.profile_indo_pak
        OfflineArabicOcr.Profile.MADANI -> R.string.profile_madani
    }

    private fun menu() { drawer.openDrawer(GravityCompat.START) }
    private fun settings() {
        screen(getString(R.string.nav_settings), page = Destination.SETTINGS)
        label(getString(R.string.settings_ocr_info), 14)
        action(getString(R.string.settings_profile, getString(profileLabel(profile)))) {
            val options = OfflineArabicOcr.Profile.entries
            profile = options[(options.indexOf(profile) + 1) % options.size]
            getSharedPreferences("quran_reader_settings", MODE_PRIVATE).edit()
                .putString("profile", profile.name).apply()
            settings()
        }
        action(getString(R.string.settings_text_size, arabicSize)) {
            arabicSize = if (arabicSize >= 37) 21 else arabicSize + 4
            preferences.edit().putInt("arabic_size", arabicSize).apply()
            settings()
        }
        val keepAwake = preferences.getBoolean("keep_screen_on", false)
        action(getString(R.string.settings_keep_awake, getString(if (keepAwake) R.string.settings_on else R.string.settings_off))) {
            preferences.edit().putBoolean("keep_screen_on", !keepAwake).apply()
            settings()
        }
        val autoPaused = preferences.getBoolean("auto_scan_paused", false)
        action(getString(R.string.settings_auto_scan, getString(if (autoPaused) R.string.settings_paused else R.string.settings_enabled))) {
            preferences.edit().putBoolean("auto_scan_paused", !autoPaused).apply()
            settings()
        }
        val advanced = AdvancedOcrModels.enabled(this)
        action(getString(R.string.settings_advanced_ocr, getString(if (advanced) R.string.settings_on else R.string.settings_off))) {
            if (advanced) {
                preferences.edit().putBoolean(AdvancedOcrModels.PREFERENCE, false).apply()
                settings()
            } else {
                android.app.AlertDialog.Builder(this).setMessage(R.string.settings_advanced_ocr_notice)
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        preferences.edit().putBoolean(AdvancedOcrModels.PREFERENCE, true).apply()
                        settings()
                    }.setNegativeButton(android.R.string.cancel, null).show()
            }
        }
        label(getString(R.string.settings_advanced_ocr_notice), 13)
        val onlineFallback = preferences.getBoolean(AutomaticQuranLookup.PREFERENCE, false)
        action(getString(R.string.settings_online_fallback, getString(if (onlineFallback) R.string.settings_on else R.string.settings_off))) {
            if (onlineFallback) {
                preferences.edit().putBoolean(AutomaticQuranLookup.PREFERENCE, false).apply()
                settings()
            } else {
                android.app.AlertDialog.Builder(this)
                    .setMessage(R.string.settings_online_fallback_notice)
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        preferences.edit().putBoolean(AutomaticQuranLookup.PREFERENCE, true).apply()
                        settings()
                    }.setNegativeButton(android.R.string.cancel, null).show()
            }
        }
        label(getString(R.string.settings_online_fallback_notice), 13)
        val reciters = OnlineReciter.entries
        val currentReciter = OnlineReciter.fromPreference(preferences.getString(OnlineReciter.PREFERENCE_KEY, null))
        val reciterLabels = reciters.map { getString(when (it) {
            OnlineReciter.ABDUL_BASIT_192 -> R.string.reciter_abdul_basit_192
            OnlineReciter.ABDUL_BASIT_64 -> R.string.reciter_abdul_basit_64
            OnlineReciter.ALAFASY_128 -> R.string.reciter_alafasy_128
        }) }
        action(getString(R.string.settings_online_reciter, reciterLabels[reciters.indexOf(currentReciter)])) {
            android.app.AlertDialog.Builder(this)
                .setTitle(R.string.choose_online_reciter)
                .setSingleChoiceItems(reciterLabels.toTypedArray(), reciters.indexOf(currentReciter)) { dialog, index ->
                    preferences.edit().putString(OnlineReciter.PREFERENCE_KEY, reciters[index].name).apply()
                    dialog.dismiss()
                    settings()
                }.setNegativeButton(android.R.string.cancel, null).show()
        }
        label(getString(R.string.reciter_source_info), 13)
        action(getString(R.string.settings_recitation)) { recitation() }
        val availableMb = android.os.StatFs(filesDir.absolutePath).availableBytes / (1024 * 1024)
        label(getString(R.string.settings_storage, availableMb), 14)
        label(getString(R.string.reader_privacy), 14)
        action(getString(R.string.privacy_policy_title)) { showPrivacyPolicy() }
        label(getString(R.string.settings_model), 14)
        action(getString(R.string.nav_back)) { menu() }
    }
    private fun help() {
        screen(getString(R.string.nav_help), page = Destination.HELP)
        label(getString(R.string.help_camera), 16)
        label(getString(R.string.help_gallery), 16)
        label(getString(R.string.help_review), 16)
        label(getString(R.string.help_recitation), 16)
        label(getString(R.string.reader_privacy), 16)
        label(getString(R.string.help_validation), 15, gold)
        action(getString(R.string.nav_home)) { home() }
    }

    private fun about() {
        screen(getString(R.string.nav_about), page = Destination.ABOUT)
        label(getString(R.string.about_sources), 14)
        action(getString(R.string.privacy_policy_title)) { showPrivacyPolicy() }
        action(getString(R.string.nav_back)) { menu() }
    }
    private fun showPrivacyPolicy() {
        val content = runCatching {
            assets.open("privacy-policy.html").bufferedReader().use { it.readText() }
        }.getOrNull()
        if (content == null) {
            android.app.AlertDialog.Builder(this)
                .setTitle(R.string.privacy_policy_title)
                .setMessage(R.string.privacy_policy_unavailable)
                .setPositiveButton(R.string.privacy_policy_web) { _, _ -> openPrivacyPolicyWeb() }
                .setNegativeButton(android.R.string.cancel, null).show()
            return
        }
        val policyView = TextView(this).apply {
            val body = content.substringAfter("<main>").substringBefore("</main>")
            text = androidx.core.text.HtmlCompat.fromHtml(body, androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY)
            setPadding(24, 16, 24, 16)
            textSize = 15f
        }
        val scroll = ScrollView(this).apply { addView(policyView) }
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.privacy_policy_title)
            .setView(scroll)
            .setPositiveButton(android.R.string.ok, null)
            .setNeutralButton(R.string.privacy_policy_web) { _, _ ->
                openPrivacyPolicyWeb()
            }.show()
    }

    private fun openPrivacyPolicyWeb() {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://basittv17-creat.github.io/Quran-Scanner-Reader/privacy-policy.html")))
        }.onFailure {
            android.widget.Toast.makeText(this, R.string.privacy_policy_unavailable, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun preview() {
        destination = Destination.PREVIEW
        scanToken++
        releaseGalleryPreview()
        galleryBusy = false
        galleryScanScreen = false
        reopenGalleryOnStart = false
        clearGalleryState()
        releaseDesignPreview()
        val web = android.webkit.WebView(this)
        designPreview = web
        web.settings.javaScriptEnabled = false
        web.settings.allowContentAccess = false
        web.settings.allowFileAccess = false
        web.settings.blockNetworkLoads = true
        val previewAsset = "file:///android_asset/preview.html"
        web.webViewClient = object : android.webkit.WebViewClient() {
            private fun isPreview(url: String?) = url?.substringBefore('#') == previewAsset

            @Deprecated("API 23 compatibility")
            override fun shouldOverrideUrlLoading(view: android.webkit.WebView?, url: String?): Boolean =
                !isPreview(url)

            override fun shouldOverrideUrlLoading(
                view: android.webkit.WebView?,
                request: android.webkit.WebResourceRequest?
            ): Boolean = request?.isForMainFrame != true || !isPreview(request.url.toString())
        }
        web.loadUrl(previewAsset)
        setContentView(web)
        web.applyReaderInsets()
    }
    private fun releaseDesignPreview() {
        designPreview?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        designPreview = null
    }

    private fun message(text: String) { Toast.makeText(this, text, Toast.LENGTH_LONG).show() }
    @Deprecated("Prototype navigation")
    override fun onBackPressed() {
        if (designPreview == null && ::drawer.isInitialized && drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawers()
        } else if (galleryScanScreen && galleryUri != null) {
            openGalleryImage(requireNotNull(galleryUri), gallerySelection)
        } else {
            home()
        }
    }

    private companion object {
        const val GALLERY_GRANT = "gallery_read_grant"
        val galleryWorker = Executors.newSingleThreadExecutor()
    }
}
