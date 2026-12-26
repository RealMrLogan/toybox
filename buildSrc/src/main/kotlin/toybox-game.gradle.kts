// What every game's build shares. A game's own build file only names it and adds what is different:
//
//     plugins { id("toybox-game") }
//     toyboxGame { title = "Scamper" }

plugins { id("com.android.application") }

interface ToyboxGame {
    /** The name under the game's icon. */
    val title: Property<String>
}

val game = extensions.create<ToyboxGame>("toyboxGame")

// The folder under games/ names the package. CI sets -PversionCode; it must only ever go up, or
// installed copies refuse the update.
val packageId = "io.github.realmrlogan.${project.name}"
val ciVersion = findProperty("versionCode")?.toString()?.toInt()

android {
    androidDefaults()
    namespace = packageId
    defaultConfig {
        applicationId = packageId
        targetSdk = TARGET_SDK
        versionCode = ciVersion ?: 1
        versionName = if (ciVersion != null) "1.$ciVersion" else "1.0"
    }
    testOptions.unitTests.isIncludeAndroidResources = true // for tests that open the real screens
    buildTypes {
        debug { applicationIdSuffix = ".debug" } // installs beside the release app instead of clashing with its signature
        release { // unsigned: .github/workflows/games.yml signs it
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }
}

// Runs once the game's own build file has set the title.
androidComponents.finalizeDsl { android ->
    android.defaultConfig.manifestPlaceholders["appLabel"] = game.title.get()
    android.buildTypes.getByName("debug").manifestPlaceholders["appLabel"] = "${game.title.get()} Dev"
}

val libs = the<VersionCatalogsExtension>().named("libs")
dependencies {
    implementation(project(":gamekit"))
    testImplementation(libs.findLibrary("junit").get())
    testImplementation(project(":bench"))
}

// So that BenchTest sees every object a game makes, as an old tablet would, and who made it.
tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    // For javax.microedition.khronos, which Robolectric leaves out. Last, so that its stubs hide nothing.
    val android = files(androidComponents.sdkComponents.bootClasspath)
    doFirst { (this as Test).classpath += android }
    jvmArgs("-XX:-DoEscapeAnalysis", "-XX:TLABSize=2k", "-XX:MinTLABSize=2k", "-XX:-ResizeTLAB")
}
