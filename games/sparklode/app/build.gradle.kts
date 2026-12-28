plugins { id("toybox-game") }

toyboxGame { title = "Sparklode" }

dependencies {
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}
