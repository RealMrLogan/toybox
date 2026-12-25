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
    namespace = packageId
    compileSdk = 37
    defaultConfig {
        applicationId = packageId
        minSdk = 30
        targetSdk = 37
        versionCode = ciVersion ?: 1
        versionName = if (ciVersion != null) "1.${ciVersion - 1000}" else "1.0"
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" } // installs beside the release app instead of clashing with its signature
        release { // unsigned: .github/workflows/games.yml signs it
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

// Runs once the game's own build file has set the title.
androidComponents.finalizeDsl { android ->
    android.defaultConfig.manifestPlaceholders["appLabel"] = game.title.get()
    android.buildTypes.getByName("debug").manifestPlaceholders["appLabel"] = "${game.title.get()} Dev"
}

dependencies { "testImplementation"("junit:junit:4.13.2") }
