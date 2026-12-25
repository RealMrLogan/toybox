plugins { id("toybox-game") }

toyboxGame { title = "Hopstitch" }

android { testOptions { unitTests.isIncludeAndroidResources = true } }

dependencies {
    testImplementation(libs.json) // the real one: Android's is a stub in unit tests
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}

val android = files(androidComponents.sdkComponents.bootClasspath)
tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    // For javax.microedition.khronos, which Robolectric leaves out. Last, so that its stubs hide nothing.
    doFirst { (this as Test).classpath += android }
}
