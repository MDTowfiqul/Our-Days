import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signier-Schlüssel für Releases, liegt NICHT im Repo (keystore.properties, siehe README)
val releaseKeystore = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

android {
    namespace = "ourdays.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "ourdays.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "1.0.10"
        // Repository, in dem die GitHub-Version nach neuen Releases sucht
        val githubRepo = providers.gradleProperty("githubRepo").getOrElse("MDTowfiqul/Our-Days")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")
    }

    // play:   Google Play, Updates über den Play Store
    // github: Releases auf GitHub, sucht selbst nach Updates (einzige Variante mit Internet)
    // fdroid: F-Droid, Updates über F-Droid
    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATE_CHECK", "false")
            buildConfigField("boolean", "SHOW_CHANGELOG_TOGGLE", "false")
            buildConfigField("boolean", "HAS_PREMIUM", "true")
        }
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATE_CHECK", "true")
            buildConfigField("boolean", "SHOW_CHANGELOG_TOGGLE", "true")
            buildConfigField("boolean", "HAS_PREMIUM", "false")
        }
        create("fdroid") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATE_CHECK", "false")
            buildConfigField("boolean", "SHOW_CHANGELOG_TOGGLE", "true")
            buildConfigField("boolean", "HAS_PREMIUM", "false")
        }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = rootProject.file(releaseKeystore.getProperty("storeFile"))
                storePassword = releaseKeystore.getProperty("storePassword")
                keyAlias = releaseKeystore.getProperty("keyAlias")
                keyPassword = releaseKeystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Ohne keystore.properties bleibt die APK unsigniert (so erwartet es F-Droid, das selbst signiert)
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // Keine verschlüsselten Abhängigkeits-Infos in der APK (F-Droid kann sie nicht prüfen); im Play-Bundle bleiben sie
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Sprachauswahl pro App in den Android-Einstellungen (Englisch, Bengalisch)
    androidResources {
        generateLocaleConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // The test executor talks to Gradle over loopback; localhost
        // resolves to ::1 first here, and the executor only listens on
        // IPv4 — without this the worker never connects (120 s timeout).
        unitTests.all {
            it.systemProperty("java.net.preferIPv4Stack", "true")
        }
        // Optional: Robolectric-Laufzeit aus lokalem Ordner statt Download
        System.getenv("ROBOLECTRIC_DEPS_DIR")?.let { dir ->
            unitTests.all {
                it.systemProperty("robolectric.offline", "true")
                it.systemProperty("robolectric.dependency.dir", dir)
            }
        }
    }
}

/**
 * Kopiert die Änderungslisten aus fastlane/metadata in die App (assets/changelogs/bn|en/<versionCode>.txt),
 * damit sie nach einem Update als „Neu in dieser Version“ erscheinen. Eine Quelle für Stores und App.
 */
abstract class CopyChangelogs : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val metadata: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun copy() {
        val out = output.get().asFile
        out.deleteRecursively()
        mapOf("bn-BD" to "bn", "en-US" to "en").forEach { (folder, lang) ->
            val target = out.resolve("changelogs/$lang").apply { mkdirs() }
            metadata.get().asFile.resolve("$folder/changelogs").listFiles { f -> f.extension == "txt" }
                ?.forEach { it.copyTo(target.resolve(it.name), overwrite = true) }
        }
    }
}

androidComponents {
    onVariants { variant ->
        val copy = tasks.register<CopyChangelogs>("copy${variant.name.replaceFirstChar { it.uppercase() }}Changelogs") {
            metadata.set(rootProject.layout.projectDirectory.dir("fastlane/metadata/android"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(copy, CopyChangelogs::output)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Die Icon-Bibliothek wird nicht mehr weiterentwickelt, 1.7.8 ist die letzte Version
    implementation("androidx.compose.material:material-icons-extended:1.7.8")

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("com.airbnb.android:lottie-compose:6.5.2")
    // QR-Code für die Kopplung zum Abgleich (erzeugen und scannen, Apache 2.0)
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.5.3")
    // Hintergrund-Arbeit für die geplante Cloud-Sicherung
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    // HTTP-Client für Telegram-Bot-API und Google-Drive-REST
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Our Chat: TDLib (Telegram client library), prebuilt AARs from Maven Central.
    // io.github.tdlib-android:core 0.1.3 bundles TDLib 1.8.71 (libtdjni.so, all 4 ABIs)
    // plus the generated org.drinkless.tdlib Java bindings; :ktx is its Kotlin
    // coroutines wrapper. CI-built from upstream tdlib/td by a single-maintainer
    // project (github.com/AkashPriyadarshii/tdlib-android) — if it ever stops
    // resolving, the fallback is building TDLib from source (tdlib/td, -DTD_ENABLE_JNI=ON).
    // Note: the core AAR is ~39 MB; the universal APK grows by roughly that much
    // (Play AABs split per ABI, so the Play download stays small).
    implementation("io.github.tdlib-android:core:0.1.3")
    implementation("io.github.tdlib-android:ktx:0.1.3")
    // Google-Anmeldung nur in der Play-Variante (F-Droid bleibt proprietär-frei)
    add("playImplementation", "com.google.android.gms:play-services-auth:21.4.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
