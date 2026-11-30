# Android package artifacts

The repository keeps `.github/workflows/source-validation.yml` source-only. A separate workflow, `.github/workflows/android-package-artifacts.yml`, creates the two requested ZIP files without changing the source-validation job.

## Outputs

Each successful packaging run uploads two independent GitHub Actions artifacts:

- `Quran-Scanner-Reader-APK-ZIP` — contains `Quran-Scanner-Reader-debug.apk`, build metadata and a SHA-256 checksum.
- `Quran-Scanner-Reader-AAB-ZIP` — contains `Quran-Scanner-Reader-release-unsigned.aab`, build metadata and a SHA-256 checksum.

The APK is the Android debug variant, automatically signed with the Gradle debug key, and is suitable for testing/direct installation. It is not a production-signed APK.

The AAB is the release variant. No release signing configuration or private upload keystore is present in this repository, so the AAB is unsigned and must be signed with the owner's private upload key before it can be uploaded to Google Play. Do not commit keystore files or passwords to the repository.

## Triggers and download

The packaging workflow runs when code is pushed to `main` or a `build-artifacts/**` branch. It can also be started manually with **Actions → Android APK and AAB ZIP artifacts → Run workflow**.

After the run completes successfully, open that run's **Artifacts** section and download the APK ZIP and AAB ZIP separately. Artifacts are retained for 30 days.

The workflow builds only the requested debug APK and release AAB variants, packages them into separate ZIP files, and uploads those ZIP files. It does not create a GitHub Release, publish to Google Play, deploy, or sign a production release.
