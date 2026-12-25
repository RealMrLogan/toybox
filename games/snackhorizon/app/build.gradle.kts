plugins { id("toybox-game") }

toyboxGame { title = "Snack Horizon" }

dependencies {
    testImplementation(libs.json) // the real one: Android's is a stub in unit tests
}
