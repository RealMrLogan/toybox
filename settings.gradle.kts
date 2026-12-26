pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "toybox"
include(":app", ":gamekit", ":bench")

// Every games/<name>/app is a module called :<name>.
file("games").listFiles().orEmpty().filter { it.resolve("app/build.gradle.kts").exists() }.sorted().forEach { game ->
    include(":${game.name}")
    project(":${game.name}").projectDir = game.resolve("app")
}
