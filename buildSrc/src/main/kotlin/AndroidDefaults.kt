import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion

const val TARGET_SDK = 37

/** What the store, the games and gamekit all build with. */
fun CommonExtension.androidDefaults() {
    compileSdk = TARGET_SDK
    defaultConfig.minSdk = 30 // Android 11, so Fire tablets on Fire OS 8 work
    compileOptions.sourceCompatibility = JavaVersion.VERSION_21
    compileOptions.targetCompatibility = JavaVersion.VERSION_21
}
