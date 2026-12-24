plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// URL API disuntikkan saat build (-PapiUrl=...). Tidak ada key/secret di
// aplikasi: YouTube API key dan key database hanya di server (Vercel).
val apiUrl = (project.findProperty("apiUrl") as String?) ?: ""

android {
    namespace = "com.devcoderama.clipincome"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.devcoderama.clipincomepublic"
        minSdk = 26
        targetSdk = 34
        versionCode = 29
        versionName = "0.1.28"
        buildConfigField("String", "API_URL", "\"$apiUrl\"")
    }

    signingConfigs {
        create("release") {
            val storeFilePath = project.findProperty("releaseStoreFile") as String?
            if (storeFilePath != null) {
                storeFile = file(storeFilePath)
                storePassword = project.findProperty("releaseStorePassword") as String?
                keyAlias = project.findProperty("releaseKeyAlias") as String?
                keyPassword = project.findProperty("releaseKeyPassword") as String?
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.webkit:webkit:1.11.0")
}
