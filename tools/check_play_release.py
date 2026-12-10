#!/usr/bin/env python3
"""Validate the actual APK and AAB, not just their Gradle source."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET
import zipfile

ANDROID = '{http://schemas.android.com/apk/res/android}'
APP_ID = 'com.awasigogera.quranscan.reader'
ROOT = Path(__file__).resolve().parent.parent


def main():
    apk, aab, manifest_path, config_path, badging_path = map(Path, sys.argv[1:])
    gradle = (ROOT / 'app/build.gradle.kts').read_text()
    version_code = re.search(r'versionCode\s*=\s*(\d+)', gradle).group(1)
    version_name = re.search(r'versionName\s*=\s*"([^"]+)"', gradle).group(1)
    manifest = ET.parse(manifest_path).getroot()
    assert manifest.get('package') == APP_ID, 'AAB package mismatch'
    assert manifest.get(ANDROID + 'versionCode') == version_code, 'AAB version code mismatch'
    assert manifest.get(ANDROID + 'versionName') == version_name, 'AAB version name mismatch'
    sdk = manifest.find('uses-sdk')
    assert sdk is not None, 'AAB missing uses-sdk'
    assert sdk.get(ANDROID + 'minSdkVersion') == '24', 'Automatic Protection needs min SDK 24'
    assert sdk.get(ANDROID + 'targetSdkVersion') == '36', 'AAB target SDK mismatch'
    app = manifest.find('application')
    assert app is not None
    assert app.get(ANDROID + 'debuggable', 'false') == 'false', 'Debuggable release'
    assert app.get(ANDROID + 'testOnly', 'false') == 'false', 'Test-only release'
    assert app.get(ANDROID + 'allowBackup') == 'false', 'Unexpected backup permission'
    assert app.get(ANDROID + 'usesCleartextTraffic') == 'false', 'Unexpected cleartext traffic'
    permissions = {p.get(ANDROID + 'name') for p in manifest if p.tag.startswith('uses-permission')}
    forbidden = {'android.permission.MANAGE_EXTERNAL_STORAGE', 'android.permission.READ_EXTERNAL_STORAGE',
                 'android.permission.WRITE_EXTERNAL_STORAGE', 'android.permission.READ_MEDIA_IMAGES',
                 'android.permission.READ_MEDIA_VIDEO', 'com.google.android.gms.permission.AD_ID',
                 'android.permission.REQUEST_INSTALL_PACKAGES', 'android.permission.QUERY_ALL_PACKAGES'}
    assert not permissions & forbidden, f'Unexpected sensitive permissions: {permissions & forbidden}'
    assert {'android.permission.CAMERA', 'android.permission.INTERNET',
            'android.permission.FOREGROUND_SERVICE', 'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK',
            'android.permission.WAKE_LOCK'} <= permissions
    service = next((x for x in app.findall('service')
                    if x.get(ANDROID + 'name', '').endswith('.audio.FullRecitationService')), None)
    assert service is not None, 'Missing background media service'
    assert service.get(ANDROID + 'exported') == 'false'
    assert service.get(ANDROID + 'foregroundServiceType') in ('mediaPlayback', '0x00000002', '2')
    badging = badging_path.read_text()
    assert f"package: name='{APP_ID}' versionCode='{version_code}' versionName='{version_name}'" in badging
    assert "sdkVersion:'24'" in badging.splitlines()
    assert "targetSdkVersion:'36'" in badging.splitlines()
    assert 'PAGE_ALIGNMENT_16K' in config_path.read_text(), 'AAB must request 16 KB ZIP alignment'
    expected_policy = (ROOT / 'docs/privacy-policy.html').read_bytes()
    for path, prefix in ((apk, ''), (aab, 'base/')):
        with zipfile.ZipFile(path) as z:
            names = set(z.namelist())
            assert z.read(prefix + 'assets/privacy-policy.html') == expected_policy
            for asset in ('quran/verses.jsonl', 'tessdata/ara.traineddata',
                          'tessdata/Arabic.traineddata', 'tessdata/urd.traineddata'):
                assert prefix + 'assets/' + asset in names, f'{path}: missing {asset}'
            libs = {n[len(prefix + 'lib/'):].split('/')[0] for n in names
                    if n.startswith(prefix + 'lib/') and n.endswith('.so')}
            assert 'arm64-v8a' in libs, f'{path}: missing ARM64'
            assert 'armeabi-v7a' not in libs or 'arm64-v8a' in libs
            assert 'x86' not in libs or 'x86_64' in libs
            dex_bytes = sum(z.getinfo(n).file_size for n in names if re.search(r'(?:^|/)classes(?:\d+)?\.dex$', n))
            assert dex_bytes > 0, f'{path}: missing DEX'
            print(f'{path}: uncompressed DEX bytes = {dex_bytes}')
            if dex_bytes > 10_000_000:
                print('::warning::DEX exceeds 10 MB; review February 2027 DEX optimization requirements in Play Console')
            print(f'PASS {path}: privacy policy, OCR assets and 64-bit ABI pairing')
    print('PLAY_RELEASE_METADATA_VERIFIED: package, version, min SDK 24, target SDK 36, non-debuggable, permissions and AAB 16 KB alignment')


if __name__ == '__main__':
    main()
