plugins { id("toybox-game") }

toyboxGame { title = "Skiddlefrost" }

dependencies {
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}
