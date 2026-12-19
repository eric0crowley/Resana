plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseKeystoreFile = rootProject.file("release/rasana-release.p12")
val releasePasswordFile = rootProject.file("release/release-password.txt")
val releasePasswordValue = if (releasePasswordFile.exists())
    releasePasswordFile.readText().trim().lines().firstOrNull()?.trim().orEmpty()
else ""

android {
    namespace = "com.resano.rasana"
    compileSdk = 36

    signingConfigs {
        create("release") {
            if (releaseKeystoreFile.exists() && releasePasswordValue.isNotBlank()) {
                storeFile = releaseKeystoreFile
                storePassword = releasePasswordValue
                keyAlias = "rasana"
                keyPassword = releasePasswordValue
            }
        }
    }

    defaultConfig {
        applicationId = "com.resano.rasana"
        minSdk = 29
        targetSdk = 36
        versionCode = 15
        versionName = "1.0.11"
    }

    buildTypes {
        release {
            if (releaseKeystoreFile.exists() && releasePasswordValue.isNotBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
            // R8/minify must be enabled on a machine with >=4GB RAM: the 2GB build sandbox
            // cannot complete R8 (daemon starved, see BUILD-LOG-FA.md 1.0.0 round).
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlinOptions {
        jvmTarget = "21"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.google.android.gms:play-services-nearby:19.3.0")
    implementation("com.google.zxing:core:3.5.3")
}
