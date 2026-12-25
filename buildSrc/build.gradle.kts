plugins { `kotlin-dsl` }

repositories { google(); mavenCentral(); gradlePluginPortal() }

dependencies {
    implementation("com.android.tools.build:gradle:9.5.3")
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21") // AGP 9 compiles Kotlin itself; this pins the Kotlin version
}
