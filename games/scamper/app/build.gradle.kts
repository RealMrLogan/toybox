plugins { id("toybox-game") }

toyboxGame { title = "Scamper" }

dependencies {
    testImplementation(libs.json) // the real one: Android's is a stub in unit tests
}
