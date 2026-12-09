import com.android.build.api.variant.impl.VariantOutputImpl
import java.text.SimpleDateFormat
import java.util.Date

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.decktimer.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.decktimer.app"
        minSdk = 26
        targetSdk = 35
        // Raise both with every update, and describe the update in CHANGELOG.md.
        versionCode = 2
        versionName = "1.1.0"
    }

    buildTypes {
        debug {
            // Every debug build is identifiable, e.g. 1.1.0-test.1209.1530 (MMdd.HHmm).
            versionNameSuffix = "-test." + SimpleDateFormat("MMdd.HHmm").format(Date())
        }
        release {
            // R8 matters here: it strips the unused part of material-icons-extended.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        // Ships already stripped; listing it avoids a build warning when no NDK is installed.
        jniLibs.keepDebugSymbols += "**/libandroidx.graphics.path.so"
    }
}

// Name APKs after their version, e.g. deck-timer-1.1.0-test.1209.1530.apk.
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            (output as? VariantOutputImpl)?.outputFileName?.set(output.versionName.map { "deck-timer-$it.apk" })
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
