plugins { id("toybox-game") }

toyboxGame { title = "Skidderwink" }

dependencies {
    testImplementation(libs.json) // the real one: Android's is a stub in unit tests
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}
