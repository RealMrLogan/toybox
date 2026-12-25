plugins { id("toybox-game") }

toyboxGame { title = "Jawbreaker" }

android { testOptions { unitTests.isIncludeAndroidResources = true } }

dependencies {
    testImplementation("org.robolectric:robolectric:4.18.1") // opens the real screens in ScreensTest
}

tasks.withType<Test>().configureEach { maxHeapSize = "2g" }
