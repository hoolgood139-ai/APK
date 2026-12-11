plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.wazir.engineers.nativeapp"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"intricate-history-g5p7n\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"1:915189224862:web:6a1e743ec0bbc0150b728f\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"AIzaSyC8bV1zpM9S9jJGj69fyQf51g8Rq3Y9LzE\"")
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", "\"intricate-history-g5p7n.firebasestorage.app\"")
        buildConfigField("String", "FIRESTORE_DATABASE_ID", "\"ai-studio-remix-1c2ce137-5929-49dd-b4d3-d595cd1add14\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"915189224862-vghen6289fpchokt383p2n9j181pn9ej.apps.googleusercontent.com\"")
        buildConfigField("String", "BOOTSTRAPPED_OWNER_EMAIL", "\"hoolgood139@gmail.com\"")
    }

    flavorDimensions += "role"
    productFlavors {
        create("owner") {
            dimension = "role"
            applicationId = "com.wazir.engineers.owner"
            buildConfigField("String", "APP_ROLE", "\"owner\"")
            resValue("string", "app_name", "وزير المهندسين — المالك")
        }
        create("staff") {
            dimension = "role"
            applicationId = "com.wazir.engineers.staff"
            buildConfigField("String", "APP_ROLE", "\"staff\"")
            resValue("string", "app_name", "وزير المهندسين — الموظفين")
        }
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("WAZIR_KEYSTORE_PATH")
            if (!ksPath.isNullOrEmpty()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("WAZIR_KEYSTORE_PASS")
                keyAlias = System.getenv("WAZIR_KEY_ALIAS")
                keyPassword = System.getenv("WAZIR_KEY_PASS")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (!System.getenv("WAZIR_KEYSTORE_PATH").isNullOrEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    val firebaseBom = platform("com.google.firebase:firebase-bom:33.6.0")
    implementation(firebaseBom)
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")

    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
