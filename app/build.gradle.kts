import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.awasigogera.quranscan.reader"
    compileSdk = 36
    defaultConfig { applicationId = "com.awasigogera.quranscan.reader"; minSdk = 23; targetSdk = 36; versionCode = 12; versionName = "1.0.1" }
    // CI-only upload signing. Source validation never receives signing secrets.
    val uploadStore = System.getenv("ANDROID_UPLOAD_STORE")
    if (!uploadStore.isNullOrBlank()) {
        val uploadSigning = signingConfigs.create("upload") {
            storeFile = file(uploadStore)
            storeType = "PKCS12"
            storePassword = requireNotNull(System.getenv("STORE_PASSWORD"))
            keyAlias = requireNotNull(System.getenv("KEY_ALIAS"))
            keyPassword = requireNotNull(System.getenv("KEY_PASSWORD"))
        }
        buildTypes.getByName("release").signingConfig = uploadSigning
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

// Tesseract Android/JNI runtime and pinned OCR models are resolved at BUILD time. Runtime OCR and Quran matching stay on-device; optional HTTPS requests support ayah text verification and per-ayah recitation.
dependencies {
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    testImplementation("junit:junit:4.13.2")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    // CameraX 1.4.2: stable, tested API baseline. Camera frames and OCR remain on-device; the manifest INTERNET permission is used only by the app's documented HTTPS Quran text/audio features.
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("androidx.activity:activity:1.9.3")
}

// Build-time fetch only. Installed apps bundle these assets and never fetch OCR models.
data class OfflineOcrAsset(val name: String, val upstreamPath: String, val bytes: Long, val sha256: String)

val upstreamOcrRevision = "65727574dfcd264acbb0c3e07860e4e9e9b22185"
val extraOcrAssets = listOf(
    OfflineOcrAsset("Arabic.traineddata", "script/Arabic.traineddata", 9311038,
        "47c262ac4e843c024df87ffa1363b77a821a843c069c71ef7650f4d2ecfea1e8"),
    OfflineOcrAsset("urd.traineddata", "urd.traineddata", 1398718,
        "62e8250ce2a994106e313a82e26a516a39e2cf159d0ce3c5b5008387fd0d555f")
)
val generatedOcrAssets = layout.buildDirectory.dir("generated/offlineOcrAssets")
val prepareOfflineOcrModels = tasks.register("prepareOfflineOcrModels") {
    inputs.property("revision", upstreamOcrRevision)
    inputs.property("models", extraOcrAssets.map { "${it.upstreamPath}:${it.bytes}:${it.sha256}" })
    outputs.dir(generatedOcrAssets)
    doLast {
        val folder = generatedOcrAssets.get().dir("tessdata").asFile
        check(folder.isDirectory || folder.mkdirs()) { "Cannot prepare OCR assets" }
        fun matches(asset: OfflineOcrAsset, file: File): Boolean =
            file.isFile && file.length() == asset.bytes &&
                MessageDigest.getInstance("SHA-256").digest(file.readBytes())
                    .joinToString("") { "%02x".format(it) } == asset.sha256
        for (asset in extraOcrAssets) {
            val destination = folder.resolve(asset.name)
            if (matches(asset, destination)) continue
            val staged = File.createTempFile("ocr-", ".part", folder)
            try {
                val source = URI("https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/$upstreamOcrRevision/${asset.upstreamPath}")
                val connection = source.toURL().openConnection().apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                }
                connection.getInputStream().use { input ->
                    staged.outputStream().use { output ->
                        val buffer = ByteArray(32768)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            check(total <= asset.bytes) { "OCR model exceeded pinned size: ${asset.name}" }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                check(matches(asset, staged)) { "OCR model failed integrity checks: ${asset.name}" }
                Files.move(staged.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } finally {
                staged.delete()
            }
        }
    }
}
android.sourceSets.getByName("main").assets.srcDir(generatedOcrAssets)
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(prepareOfflineOcrModels) }
