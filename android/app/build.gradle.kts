import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Read backend URL + shared secret from local.properties (NOT committed).
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun prop(key: String, default: String) = (localProps.getProperty(key) ?: default)

android {
    namespace = "kz.dosym"
    compileSdk = 36

    defaultConfig {
        applicationId = "kz.dosym"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // Backend config injected into BuildConfig. Override in local.properties.
        // libvosk.so weighs ~8.5 MB per ABI. x86/x86_64 exist only for emulators,
        // so shipping all four cost ~17 MB that no real phone can use.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        buildConfigField("String", "BASE_URL", "\"${prop("DOSYM_BASE_URL", "http://10.0.2.2:8787/")}\"")
        // No real fallback on purpose: a default here ships the shared secret to
        // every clone of the repo. Set DOSYM_SHARED_SECRET in local.properties
        // (see local.properties.example) — an unset build fails loudly at the
        // first request instead of silently using a well-known value.
        buildConfigField("String", "SHARED_SECRET", "\"${prop("DOSYM_SHARED_SECRET", "")}\"")

        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.retrofit)
    implementation(libs.retrofit.moshi)
    implementation(libs.okhttp.logging)
    implementation(libs.moshi.kotlin)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.coroutines.android)

    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    implementation(libs.workmanager)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.billing.ktx)

    // Offline wake-word / speech: Apache 2.0, no per-user licensing.
    implementation(libs.vosk.android)

    testImplementation(libs.junit)
    // org.json is stubbed out in unit tests on the JVM; this brings the real one.
    testImplementation(libs.json)
}
