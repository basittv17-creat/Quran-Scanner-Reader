# Android package artifacts

The source-validation workflow remains source-only and receives no signing secrets. The separate packaging workflow runs on main pushes or manual dispatch on main.

## Release outputs

- Quran-Scanner-Reader-APK-ZIP: Quran-Scanner-Reader-release-signed.apk
- Quran-Scanner-Reader-AAB-ZIP: Quran-Scanner-Reader-release-signed.aab

Both outputs must be signed using the existing owner upload keystore and must pass signature verification against the supplied SHA-256 certificate fingerprint before artifact upload. Missing or invalid secrets fail the build; there is no debug or unsigned fallback. The PKCS12 file is decoded in RUNNER_TEMP with restricted permissions and deleted after building. Gradle caching is disabled in the signing workflow. No key or passwords are committed.

Required repository Actions Secrets: STORE_FILE_BASE64, STORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD.

Artifacts are separate ZIPs containing build metadata and SHA-256 file checksums, retained 30 days. The workflow does not publish to Google Play. Play acceptance requires matching the registered upload certificate and all other current release requirements. A previously debug-signed installation may require uninstalling before installing the release APK; uninstalling removes local app data and cached audio.

Do not upload private keys or Base64 files to GitHub source or chat.

Release preflight also validates actual APK/AAB package identity, version, min SDK 24 (Automatic Protection), target SDK 36, AAB structure/configuration with checksum-pinned bundletool, 16 KB alignment, privacy policy, required local OCR assets and merged-manifest permissions before ZIP upload.
