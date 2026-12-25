plugins { id("toybox-game") }

toyboxGame { title = "Scamper" }

dependencies {
    testImplementation("org.json:json:20260522") // the real one: Android's is a stub in unit tests
}
