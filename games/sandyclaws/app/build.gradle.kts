plugins { id("toybox-game") }

toyboxGame { title = "Sandy Claws" }

dependencies {
    implementation("org.dyn4j:dyn4j:6.0.0") // 2D physics in plain Java, BSD licence in assets/licenses
}
