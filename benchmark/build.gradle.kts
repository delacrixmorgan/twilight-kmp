import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/** Speed on Android: how fast the app opens and drags, and the profiles that make it faster. See the README. */
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.delacrixmorgan.twilight.benchmark"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = 28 // Android can't make or measure these profiles on anything older.
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_20
        targetCompatibility = JavaVersion.VERSION_20
    }
    targetProjectPath = ":composeApp"
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_20)
    }
}

baselineProfile {
    useConnectedDevices = true
}

// Otherwise it looks for the desktop versions of the libraries that Twilight shares with iOS and the web.
configurations.configureEach {
    if (name.endsWith("TestedApks")) {
        attributes {
            attribute(KotlinPlatformType.attribute, KotlinPlatformType.androidJvm)
            attribute(
                TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
                objects.named(TargetJvmEnvironment.ANDROID),
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
}
