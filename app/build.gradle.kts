import java.util.Properties

plugins { id("com.android.application") }

// The release key never lives in the repo. CI passes it through TOYBOX_* env vars (from repo secrets);
// locally it comes from ~/.config/android-signing/toybox/keystore.properties. With neither, assembleRelease
// yields an unsigned APK rather than a debug-signed one.
val keyProps = Properties().apply {
    val ciStore = System.getenv("TOYBOX_KEYSTORE_PATH")
    if (ciStore != null) {
        this["storeFile"] = ciStore
        this["storePassword"] = System.getenv("TOYBOX_KEYSTORE_PASSWORD")
        this["keyAlias"] = System.getenv("TOYBOX_KEY_ALIAS")
        this["keyPassword"] = System.getenv("TOYBOX_KEY_PASSWORD")
    } else {
        val keyFile = File(System.getProperty("user.home"), ".config/android-signing/toybox/keystore.properties")
        if (keyFile.exists()) keyFile.inputStream().use { load(it) }
    }
}

// Where the store reads its catalog (published by .github/workflows/catalog.yml). Override with -PtoyboxCatalogUrl=...
val catalogUrl = findProperty("toyboxCatalogUrl")?.toString() ?: "https://realmrlogan.github.io/toybox/index.json"

// CI sets -PversionCode=<1000 + run number>; it must only ever go up, or installed copies refuse the update.
val ciVersion = findProperty("versionCode")?.toString()?.toInt()

android {
    namespace = "io.github.realmrlogan.toybox"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.realmrlogan.toybox"
        minSdk = 33
        targetSdk = 37
        versionCode = ciVersion ?: 1
        versionName = if (ciVersion != null) "1.${ciVersion - 1000}" else "1.0"
    }
    buildFeatures { buildConfig = true }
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // android.jar's org.json is a stub on the JVM
}
