import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun appNameFor(buildType: String) = "InSync" + buildType.replaceFirstChar { it.uppercaseChar() }

android {
    namespace = "csd.elyric.insync"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "csd.elyric.insync"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        val apiBaseUrl = providers.gradleProperty("apiBaseUrl").orElse("").get().trim()
        if (apiBaseUrl.isNotEmpty()) {
            val endpoint = URI(apiBaseUrl)
            require(endpoint.scheme == "https" && endpoint.host != null && apiBaseUrl.endsWith('/')) {
                "apiBaseUrl must be an HTTPS URL ending in /"
            }
        }
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        configureEach {
            resValue("string", "in_sync", appNameFor(name))
        }
        debug {
            val mockNetwork = providers.gradleProperty("mockNetwork").orNull?.toBooleanStrict() ?: true
            buildConfigField("boolean", "MOCK_NETWORK", mockNetwork.toString())
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("boolean", "SHOW_MEETING_DIAGNOSTICS", "true")
        }
        release {
            buildConfigField("boolean", "MOCK_NETWORK", "false")
            // Local, installable prototype build. This development certificate is not for store publication.
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            buildConfigField("boolean", "SHOW_MEETING_DIAGNOSTICS", "false")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        val appName = appNameFor(variant.name)
        variant.outputs.forEach { it.outputFileName.set("$appName.apk") }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
