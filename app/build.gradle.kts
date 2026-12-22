plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// El CI pasa el número de commits (-PversionCodeCi) y la llave de publicación por variables de entorno.
// En el PC el release queda sin firmar.
val versionCodeCi = findProperty("versionCodeCi")?.toString()?.toIntOrNull()
val llaveDePublicacion = System.getenv("RELEASE_KEYSTORE_PATH")?.takeIf { file(it).exists() }

// Arcanos UI: tema y recursos desde el submódulo
val arcanosUi = rootProject.file("tema/arcanos-ui/salidas/android")
androidComponents {
    onVariants { variante ->
        variante.sources.kotlin?.addStaticSourceDirectory(arcanosUi.path)
        variante.sources.res?.addStaticSourceDirectory(arcanosUi.resolve("res").path)
    }
}

android {
    namespace = "io.github.el_ermitanho.elcolgado.app"
    // Compose 1.13 exige compilar contra Android 37.1 (API menor de la QPR).
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.el_ermitanho.elcolgado.app"
        minSdk = 26
        targetSdk = 36
        versionCode = versionCodeCi ?: 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (llaveDePublicacion != null) {
            create("release") {
                storeFile = file(llaveDePublicacion)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (llaveDePublicacion != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":logica"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.osmdroid.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
