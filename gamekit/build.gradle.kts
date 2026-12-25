// Code the games share. Anything only one game needs belongs in that game.
plugins { id("com.android.library") }

android {
    androidDefaults()
    namespace = "io.github.realmrlogan.gamekit"
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.json) // the real one: Android's is a stub in unit tests
}
