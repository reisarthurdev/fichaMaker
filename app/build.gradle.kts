plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// O CI passa -PversionCode=<número da execução>; localmente vale 1.
val buildNumber = providers.gradleProperty("versionCode").orNull?.toIntOrNull() ?: 1

// Assinatura de release:
//  - se existir release.keystore + KEYSTORE_PASSWORD (secrets do GitHub), usa a chave privada;
//  - senão, usa ci-debug.keystore, versionado no repo com as credenciais públicas de debug do Android.
//    Assim todo APK do CI tem a mesma assinatura e instala por cima do anterior sem perder as fichas.
val releaseKeystore = file("release.keystore")
val keystorePassword: String? = System.getenv("KEYSTORE_PASSWORD")
val hasReleaseKey = releaseKeystore.exists() && !keystorePassword.isNullOrEmpty()

android {
    namespace = "com.reisarthurdev.fichamaker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.reisarthurdev.fichamaker"
        minSdk = 28
        targetSdk = 35
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
        // O app é só em português: corta as traduções de outros idiomas que vêm nas bibliotecas
        // (inglês fica como reserva para os textos internos do Android).
        resourceConfigurations += listOf("pt", "en")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKey) {
                storeFile = releaseKeystore
                storePassword = keystorePassword
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            } else {
                storeFile = file("ci-debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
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
        resources {
            // Metadados de bibliotecas que o app nunca lê em tempo de execução (sem kotlin-reflect).
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.version",
                "/kotlin/**",
                "DebugProbesKt.bin",
            )
        }
    }
    // Bloco de dependências assinado pelo Google Play; inútil num APK distribuído pelo GitHub.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
}
