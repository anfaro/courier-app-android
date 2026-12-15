plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val defaultApiBaseUrl: String = providers.gradleProperty("courier.apiBaseUrl")
    .orElse(providers.environmentVariable("API_BASE_URL"))
    .orElse("http://10.0.2.2:3000/")
    .get()
    .trim()
    .ifEmpty { "http://10.0.2.2:3000/" }

android {
    namespace = "com.anfaro.courier.core.network"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 26
        buildConfigField(
            "String",
            "DEFAULT_API_BASE_URL",
            "\"${defaultApiBaseUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"",
        )
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}
