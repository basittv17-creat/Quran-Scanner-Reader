#!/usr/bin/env python3
"""Static build/dependency policy. Does not attest remote dependency bytes."""
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET
ANDROID = '{http://schemas.android.com/apk/res/android}'
BACKUP_DOMAINS = {
    'root', 'file', 'database', 'sharedpref', 'external',
    'device_root', 'device_file', 'device_database', 'device_sharedpref',
}


def check_network_permission(manifest, allow_audio_cdn=False):
    internet = [
        element for element in manifest
        if element.tag.startswith('uses-permission')
        and element.get(ANDROID + 'name') == 'android.permission.INTERNET'
    ]
    if allow_audio_cdn:
        if len(internet) != 1 or internet[0].tag != 'uses-permission':
            raise ValueError('Exactly one main-manifest INTERNET permission is required for ayah audio')
    elif internet:
        raise ValueError('INTERNET permission is forbidden in build-variant overlays')


def check_privacy_policy(manifest, extraction_rules):
    check_network_permission(manifest, allow_audio_cdn=True)
    application = manifest.find('application')
    if application is None:
        raise ValueError('Missing application declaration')
    for attribute, expected in {
        'usesCleartextTraffic': 'false',
        'allowBackup': 'false',
        'fullBackupContent': 'false',
        'dataExtractionRules': '@xml/data_extraction_rules',
    }.items():
        if application.get(ANDROID + attribute) != expected:
            raise ValueError(f'Unexpected application {attribute}')
    if extraction_rules.tag != 'data-extraction-rules':
        raise ValueError('Unexpected data extraction rules root')
    for mode in ('cloud-backup', 'device-transfer'):
        sections = extraction_rules.findall(mode)
        if len(sections) != 1 or sections[0].find('include') is not None:
            raise ValueError(f'Expected one exclusion-only {mode} section')
        excluded = {
            rule.get('domain') for rule in sections[0].findall('exclude')
            if rule.get('path') == '.'
        }
        if missing := BACKUP_DOMAINS - excluded:
            raise ValueError(f'Missing {mode} exclusions: {sorted(missing)}')


def check_variant_manifests(source_sets):
    for path in sorted(source_sets.glob('*/AndroidManifest.xml')):
        if path.parent.name == 'main':
            continue
        try:
            check_network_permission(ET.parse(path).getroot())
        except ValueError as error:
            raise ValueError(f'{path}: {error}') from error


def main():
    root = Path(__file__).resolve().parent.parent
    source = root / 'app/src/main'
    check_privacy_policy(
        ET.parse(source / 'AndroidManifest.xml').getroot(),
        ET.parse(source / 'res/xml/data_extraction_rules.xml').getroot(),
    )
    check_variant_manifests(source.parent)
    app_id = 'com.awasigogera.quranscan.reader'
    gradle = (root / 'app/build.gradle.kts').read_text()
    for key in ('namespace', 'applicationId'):
        assert re.search(r'\b' + key + r'\s*=\s*"' + re.escape(app_id) + r'"', gradle), key
    for src in ('main', 'test'):
        java = root / 'app/src' / src / 'java'
        for path in java.rglob('*.kt'):
            expected = '.'.join(path.parent.relative_to(java).parts)
            assert expected == app_id or expected.startswith(app_id + '.'), path
            assert re.search(r'^package\s+' + re.escape(expected) + r'\s*    assert (root / 'docs/privacy-policy.html').read_bytes() == (source / 'assets/privacy-policy.html').read_bytes(), 'Privacy policies diverged'
    assert re.search(r'targetSdk\s*=\s*36\b', (root / 'app/build.gradle.kts').read_text()), 'Expected Play target API 36'
    for path in root.rglob('*.gradle.kts'):
        if 'build' in path.parts or '.gradle' in path.parts:
            continue
        source = path.read_text()
        for version in re.findall(r'(?:implementation|testImplementation)\("[^"\n]+:([^:"\n]+)"\)', source):
            assert not any(x in version.lower() for x in ('+', 'latest', 'snapshot', '[', '(')), (path,version)
    for path in (root/'.github/workflows').glob('*.y*ml'):
        text = path.read_text()
        for action in re.findall(r'^\s*(?:-\s*)?uses:\s*([^\s#]+)', text, re.MULTILINE):
            assert re.fullmatch(r'[\w./-]+@[0-9a-f]{40}', action), (path, action)
        package_tasks = re.findall(
            r'\b(?:assemble\w*|bundle(?:Debug|Release)|package(?:Debug|Release))\b', text
        )
        if path.name == 'source-validation.yml':
            assert not package_tasks, f'Source validation must never package APK/AAB: {path}'
            assert ':app:compileDebugKotlin' in text, path
            assert ':app:processDebugResources' in text, path
            assert ':app:testDebugUnitTest' in text, path
            assert ':app:lintDebug' in text, path
            assert 'No APK/AAB artifacts found.' in text, path
        elif path.name == 'android-package-artifacts.yml':
            assert set(package_tasks) == {'assembleRelease', 'bundleRelease'}, (path, package_tasks)
            assert 'Quran-Scanner-Reader-APK.zip' in text, path
            assert 'Quran-Scanner-Reader-AAB.zip' in text, path
            assert 'actions/upload-artifact@' in text, path
            assert 'workflow_dispatch:' in text, path
            assert 'SIGNED_APK_AND_AAB_VERIFIED' in text, path
            assert "github.ref == 'refs/heads/main'" in text, path
        else:
            assert not package_tasks, f'Packaging is not allowed in this workflow: {path}'
    tracked_packages = subprocess.check_output(
        ['git', 'ls-files', '-z', '--', '*.apk', '*.aab'], cwd=root
    )
    assert not tracked_packages, 'No Android packages may be tracked'
    print('PASS: offline manifest, backup exclusions, pinned dependencies and Actions, and source-only CI (NO APK/AAB)')


if __name__ == '__main__':
    main()
, path.read_text(), re.M), path
    assert app_id in (root / 'docs/privacy-policy.html').read_text(), 'Privacy policy app ID mismatch'
    assert (root / 'docs/privacy-policy.html').read_bytes() == (source / 'assets/privacy-policy.html').read_bytes(), 'Privacy policies diverged'
    assert re.search(r'targetSdk\s*=\s*36\b', (root / 'app/build.gradle.kts').read_text()), 'Expected Play target API 36'
    for path in root.rglob('*.gradle.kts'):
        if 'build' in path.parts or '.gradle' in path.parts:
            continue
        source = path.read_text()
        for version in re.findall(r'(?:implementation|testImplementation)\("[^"\n]+:([^:"\n]+)"\)', source):
            assert not any(x in version.lower() for x in ('+', 'latest', 'snapshot', '[', '(')), (path,version)
    for path in (root/'.github/workflows').glob('*.y*ml'):
        text = path.read_text()
        for action in re.findall(r'^\s*(?:-\s*)?uses:\s*([^\s#]+)', text, re.MULTILINE):
            assert re.fullmatch(r'[\w./-]+@[0-9a-f]{40}', action), (path, action)
        package_tasks = re.findall(
            r'\b(?:assemble\w*|bundle(?:Debug|Release)|package(?:Debug|Release))\b', text
        )
        if path.name == 'source-validation.yml':
            assert not package_tasks, f'Source validation must never package APK/AAB: {path}'
            assert ':app:compileDebugKotlin' in text, path
            assert ':app:processDebugResources' in text, path
            assert ':app:testDebugUnitTest' in text, path
            assert ':app:lintDebug' in text, path
            assert 'No APK/AAB artifacts found.' in text, path
        elif path.name == 'android-package-artifacts.yml':
            assert set(package_tasks) == {'assembleRelease', 'bundleRelease'}, (path, package_tasks)
            assert 'Quran-Scanner-Reader-APK.zip' in text, path
            assert 'Quran-Scanner-Reader-AAB.zip' in text, path
            assert 'actions/upload-artifact@' in text, path
            assert 'workflow_dispatch:' in text, path
            assert 'SIGNED_APK_AND_AAB_VERIFIED' in text, path
            assert "github.ref == 'refs/heads/main'" in text, path
        else:
            assert not package_tasks, f'Packaging is not allowed in this workflow: {path}'
    tracked_packages = subprocess.check_output(
        ['git', 'ls-files', '-z', '--', '*.apk', '*.aab'], cwd=root
    )
    assert not tracked_packages, 'No Android packages may be tracked'
    print('PASS: offline manifest, backup exclusions, pinned dependencies and Actions, and source-only CI (NO APK/AAB)')


if __name__ == '__main__':
    main()
