#!/usr/bin/env python3
"""Phase 8 source checks. Intentionally NOT an Android build or Quran recitation QA."""
from pathlib import Path
import hashlib
import re
import subprocess
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parent.parent
base = root / 'app/src/main/java/com/awasigogera/quranscan/reader'

def run(*args):
    subprocess.run(list(args), check=True, timeout=120)

run('python3', str(root / 'tools/test_source_policy.py'))
run("python3", str(root / "tools/test_native_resources.py"))
run('python3', str(root / 'tools/test_import_tanzil.py'))
run('python3', str(root / 'tools/test_corpus_provenance.py'))
run('python3', str(root / 'tools/verify_phase7.py'))
run('python3', str(root / 'tools/test_phase8_packaging.py'))

jar = root / 'tools/.phase8-word-check.jar'
try:
    run('kotlinc', str(base / 'core/QuranVerseCounts.kt'),
        str(base / 'audio/AudioPackFormat.kt'),
        str(base / 'audio/WordTimingFormat.kt'),
        str(base / 'audio/AyahAudioAddress.kt'),
        str(root / 'tools/test_phase8_word.kt'),
        str(root / 'tools/test_ayah_audio_address.kt'),
        '-include-runtime', '-d', str(jar))
    run('java', '-jar', str(jar))
finally:
    jar.unlink(missing_ok=True)

xml = ET.parse(root / 'app/src/main/AndroidManifest.xml').getroot()
ns = '{http://schemas.android.com/apk/res/android}'
assert sum(p.attrib.get(ns + 'name') == 'android.permission.INTERNET' for p in xml.findall('uses-permission')) == 1
audio_address = (base / 'audio/AyahAudioAddress.kt').read_text()
audio_cache = (base / 'audio/AyahAudioCache.kt').read_text()
player_source = (base / 'audio/OfflineAyahPlayer.kt').read_text()
recitation_source = (base / 'RecitationActivity.kt').read_text()
assert 'https://cdn.islamic.network/quran/audio/128/ar.alafasy/' in audio_address
assert 'filesDir, "quran_recitation_cache"' in audio_cache
assert 'HttpsURLConnection' in audio_cache and 'sha256' in audio_cache
assert 'ayahAudioCache.cachedFile(key)' in recitation_source
assert 'FileInputStream(saved).use { player.play(it.fd, slowPlayback = false) }' in recitation_source
assert 'player.playUrl(ayahAudioCache.audioUrl(key))' not in recitation_source
assert 'ayahAudioCache.downloadIfNeeded(key)' in recitation_source
assert 'INTERNET' not in (base / 'LiveScanActivity.kt').read_text()
assert 'AyahAudioAddress.isApprovedUrl(url)' in player_source
assert 'https://cdn.islamic.network/quran/audio/192/ar.abdulbasitmurattal/' in audio_address
assert 'AyahAudioAddress.cacheStem(key, reciter)' in audio_cache
run('python3', str(root / 'tools/verify_corpus_provenance.py'))
model = root / 'app/src/main/assets/tessdata/ara.traineddata'
assert hashlib.sha256(model.read_bytes()).hexdigest() == 'e3206d3dc87fd50c24a0fb9f01838615911d25168f4e64415244b67d2bb3e729'
assert all(t in (base / 'RecitationActivity.kt').read_text() for t in [
    'playWord()', 'WordHighlightText.decorate', 'timingStore.install', 'corpus.isComplete()',
    'player.currentPositionMs()'])
assert all(t in (base / 'audio/OfflineWordTimingStore.kt').read_text() for t in [
    'ZipInputStream', 'PackActivation.activate(root, stage)', 'verseDigest', 'audio.entries', 'SHA-256' if False else 'sha256'])
assert 'WordHighlightText' in (base / 'audio/WordHighlightText.kt').read_text()
gradle_source = (root / 'app/build.gradle.kts').read_text()
version_code = re.search(r'versionCode\s*=\s*(\d+)', gradle_source)
assert version_code and int(version_code.group(1)) >= 10
assert re.search(r'versionName\s*=\s*"\d+\.\d+(?:\.\d+)?"', gradle_source)
print('PASS: Phase 8 source checks, private audio cache and audio-only internet permission')
print('NOT RUN: Android Studio build, mobile OCR, reciter listening review, timing accuracy or device QA')
