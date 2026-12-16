plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val versionNameValue: String = providers.environmentVariable("VERSION_NAME")
    .orElse(providers.gradleProperty("courier.versionName"))
    .orElse("0.1.0")
    .get()
val versionCodeValue: Int = providers.environmentVariable("VERSION_CODE")
    .orElse(providers.gradleProperty("courier.versionCode"))
    .orElse("1")
    .get()
    .toIntOrNull() ?: 1

val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
val keystorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val keystoreKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val keystoreKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
val hasReleaseKeystore = !keystorePath.isNullOrBlank() && file(keystorePath).exists()

// Stable debug signing: when ANDROID_DEBUG_KEYSTORE_* env vars are present
// (CI decodes GitHub secrets into a keystore file), debug builds are signed
// with a persistent key so APK updates install in place instead of failing
// with a signature mismatch against each runner's ephemeral debug key.
val debugKeystorePath = System.getenv("ANDROID_DEBUG_KEYSTORE_PATH")
val debugKeystorePassword = System.getenv("ANDROID_DEBUG_KEYSTORE_PASSWORD")
val debugKeystoreKeyAlias = System.getenv("ANDROID_DEBUG_KEY_ALIAS")
val debugKeystoreKeyPassword = System.getenv("ANDROID_DEBUG_KEY_PASSWORD")
val hasDebugKeystore = !debugKeystorePath.isNullOrBlank() && file(debugKeystorePath).exists()

android {
    namespace = "com.anfaro.courier"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.anfaro.courier"
        minSdk = 26
        targetSdk = 36
        versionCode = versionCodeValue
        versionName = versionNameValue
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(keystorePath!!)
                storePassword = keystorePassword
                keyAlias = keystoreKeyAlias
                keyPassword = keystoreKeyPassword
            }
        }
        if (hasDebugKeystore) {
            create("debugStable") {
                storeFile = file(debugKeystorePath!!)
                storePassword = debugKeystorePassword
                keyAlias = debugKeystoreKeyAlias
                keyPassword = debugKeystoreKeyPassword
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            if (hasDebugKeystore) {
                signingConfig = signingConfigs.findByName("debugStable")
            }
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:database"))
    implementation(project(":core:network"))
    implementation(project(":core:data"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:home"))
    implementation(project(":feature:customers"))
    implementation(project(":feature:clusters"))
    implementation(project(":feature:sessions"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:map"))
    implementation(project(":feature:gallery"))
    implementation(project(":feature:admin"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
}
