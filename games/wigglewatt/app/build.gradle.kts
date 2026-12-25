plugins { id("toybox-game") }

toyboxGame { title = "Wigglewatt" }

android { testOptions { unitTests.isIncludeAndroidResources = true } }

dependencies {
    testImplementation(libs.robolectric) // opens the real screens in ScreensTest
}

val android = files(androidComponents.sdkComponents.bootClasspath)
tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"; maxParallelForks = 3
    jvmArgs("-XX:-DoEscapeAnalysis") // so that ArenaTest counts every object made, as an old tablet would
    providers.gradleProperty("tune").orNull?.let { systemProperty("tune", it); testLogging.showStandardStreams = true } // see Tune
    // For javax.microedition.khronos, which Robolectric leaves out. Last, so that its stubs hide nothing.
    doFirst { (this as Test).classpath += android }
}
