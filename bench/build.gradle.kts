// Measures how hard the games work, in unit tests. No game ships any of it.
plugins { id("com.android.library") }

android {
    androidDefaults()
    namespace = "io.github.realmrlogan.bench"
    lint { disable += "NewApi" } // it only ever runs on the computer's Java, never on a tablet
}

dependencies {
    api(libs.junit)
    api(libs.robolectric)
}

tasks.withType<Test>().configureEach { jvmArgs("-XX:-DoEscapeAnalysis", "-XX:TLABSize=2k", "-XX:MinTLABSize=2k", "-XX:-ResizeTLAB") } // as in toybox-game.gradle.kts
