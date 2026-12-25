plugins { id("toybox-game") }

toyboxGame { title = "Dangledusk" }

android { testOptions { unitTests.isIncludeAndroidResources = true } }

dependencies {
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}

tasks.withType<Test>().configureEach { maxHeapSize = "2g"; maxParallelForks = 3 }
