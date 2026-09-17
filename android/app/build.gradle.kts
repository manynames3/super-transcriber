import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use(localProperties::load)
}

fun configuredValue(propertyName: String, environmentName: String): String {
    return localProperties.getProperty(propertyName)
        ?: System.getenv(environmentName)
        ?: ""
}

fun quoteBuildConfigValue(value: String): String {
    return "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
}

android {
    namespace = "com.supremeaiventures.supertranscriber"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.supremeaiventures.supertranscriber"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        // Choice: reuse the existing API and Cognito app client so web and Android share one backend contract.
        buildConfigField(
            "String",
            "API_BASE_URL",
            quoteBuildConfigValue(configuredValue("superTranscriber.apiBaseUrl", "SUPER_TRANSCRIBER_API_BASE_URL")),
        )
        buildConfigField(
            "String",
            "AWS_REGION",
            quoteBuildConfigValue(configuredValue("superTranscriber.awsRegion", "SUPER_TRANSCRIBER_AWS_REGION")),
        )
        buildConfigField(
            "String",
            "COGNITO_CLIENT_ID",
            quoteBuildConfigValue(configuredValue("superTranscriber.cognitoClientId", "SUPER_TRANSCRIBER_COGNITO_CLIENT_ID")),
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.activity:activity:1.8.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("androidx.compose.runtime:runtime-android:1.9.0")
    implementation("androidx.compose.ui:ui-android:1.9.0")
    implementation("androidx.compose.ui:ui-text-android:1.9.0")
    implementation("androidx.compose.ui:ui-graphics-android:1.9.0")
    implementation("androidx.compose.foundation:foundation-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}
