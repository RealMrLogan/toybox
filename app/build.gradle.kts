import java.util.Properties

plugins { id("com.android.application") }

// The release key never lives in the repo. A local release build signs with ~/.config/android-signing/toybox if it's
// there and is unsigned otherwise; CI signs with tools/sign.sh, after the build.
val keyProps = Properties().apply {
    val keyFile = File(System.getProperty("user.home"), ".config/android-signing/toybox/keystore.properties")
    if (keyFile.exists()) keyFile.inputStream().use { load(it) }
}

// Where the store reads its catalog (published by .github/workflows/catalog.yml). Override with -PtoyboxCatalogUrl=...
val catalogUrl = findProperty("toyboxCatalogUrl")?.toString() ?: "https://realmrlogan.github.io/toybox/index.json"

// CI sets -PversionCode=<1000 + run number>; it must only ever go up, or installed copies refuse the update.
val ciVersion = findProperty("versionCode")?.toString()?.toInt()

android {
    androidDefaults()
    namespace = "io.github.realmrlogan.toybox"
    defaultConfig {
        applicationId = "io.github.realmrlogan.toybox"
        targetSdk = TARGET_SDK
        versionCode = ciVersion ?: 1
        versionName = if (ciVersion != null) "1.${ciVersion - 1000}" else "1.0"
    }
    buildFeatures { buildConfig = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    signingConfigs {
        if (keyProps.getProperty("storeFile") != null) create("release") {
            storeFile = file(keyProps.getProperty("storeFile"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        debug {
            // The emulator reaches the dev machine's `python -m http.server` at 10.0.2.2.
            buildConfigField("String", "CATALOG_URL", "\"http://10.0.2.2:8000/index.json\"")
        }
        release {
            buildConfigField("String", "CATALOG_URL", "\"$catalogUrl\"")
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.json) // android.jar's org.json is a stub on the JVM
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}

tasks.withType<Test>().configureEach { maxHeapSize = "2g" }
