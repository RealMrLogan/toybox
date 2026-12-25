plugins { id("toybox-game") }

toyboxGame { title = "Sandy Claws" }

dependencies {
    implementation(libs.dyn4j) // 2D physics in plain Java, BSD licence in assets/licenses
}
