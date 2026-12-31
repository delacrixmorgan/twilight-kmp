import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.sql.delight)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val appVersionCode = 18
val appVersionName = "2027.01"

repositories {
    google()
    mavenCentral()
}

sqldelight {
    databases {
        create("TwilightDatabase") {
            packageName.set("com.delacrixmorgan.twilight")
            // One .db per released schema, so verifySqlDelightMigration can check each .sqm against it.
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}

// Android and iOS read their version from the installed app; the web has no equivalent.
val generateWebAppVersion by tasks.registering {
    val versionCode = appVersionCode
    val versionName = appVersionName
    val outputDir = layout.buildDirectory.dir("generated/webAppVersion/kotlin")
    inputs.property("versionCode", versionCode)
    inputs.property("versionName", versionName)
    outputs.dir(outputDir)
    doLast {
        outputDir.get().file("WebAppVersion.kt").asFile.writeText(
            """
            internal object WebAppVersion {
                const val CODE = "$versionCode"
                const val NAME = "$versionName"
            }
            """.trimIndent() + "\n"
        )
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_20)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("composeApp")
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.gitlive.firebase.app)
            implementation(libs.gitlive.firebase.crashlytics)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.koin.android)
            implementation(libs.sqldelight.android)
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.work.runtime)
        }
        iosMain.dependencies {
            implementation(libs.gitlive.firebase.app)
            implementation(libs.gitlive.firebase.crashlytics)
            implementation(libs.sqldelight.native)
        }
        commonMain.dependencies {
            // Common
            implementation(libs.kermit)
            implementation(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.composeVM)
            implementation(libs.sqldelight.coroutines.extensions)

            // Compose
            implementation(project.dependencies.platform(libs.compose.bom))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.compose.material3.adaptive)

            // AndroidX
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.androidx.datastore.preference)
        }
        wasmJsMain {
            kotlin.srcDir(generateWebAppVersion)
            dependencies {
                // Without this kotlinx-datetime only knows UTC in the browser.
                implementation(npm("@js-joda/timezone", libs.versions.jsJodaTimezone.get()))
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.koin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

android {
    namespace = "com.delacrixmorgan.twilight.android"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")
    sourceSets["main"].resources.srcDirs("src/commonMain/resources")

    defaultConfig {
        applicationId = "com.delacrixmorgan.twilight.android"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("int", "VERSION_CODE", versionCode.toString())
        buildConfigField("String", "VERSION_NAME", "\"${versionName}\"")

        // Crashlytics starts from a ContentProvider before Application.onCreate,
        // so collection is gated via the manifest rather than in code.
        manifestPlaceholders["crashlyticsCollectionEnabled"] = "true"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("debug") {
            manifestPlaceholders["crashlyticsCollectionEnabled"] = "false"
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_20
        targetCompatibility = JavaVersion.VERSION_20
    }
    buildFeatures {
        buildConfig = true
    }
    dependencies {
        debugImplementation(libs.compose.ui.tooling)
        baselineProfile(projects.benchmark)
    }
}

// The builds that profiles are made and measured with are copies of release. Nothing they do should reach Firebase.
fun isForBenchmarks(buildType: String?) = buildType == "nonMinifiedRelease" || buildType == "benchmarkRelease"

androidComponents {
    onVariants { variant ->
        if (isForBenchmarks(variant.buildType)) variant.manifestPlaceholders.put("crashlyticsCollectionEnabled", "false")
    }
}

android.buildTypes.configureEach {
    if (isForBenchmarks(name)) configure<CrashlyticsExtension> { mappingFileUploadEnabled = false }
}
