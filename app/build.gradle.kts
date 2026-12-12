plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
}

// El proyecto vive dentro de OneDrive, que bloquea archivos de la carpeta build/ durante la
// sincronización (error "Unable to delete directory ..."). Se mueve la salida de compilación
// a una carpeta local fuera de OneDrive.
layout.buildDirectory.set(file("${System.getProperty("user.home")}/AndroidBuilds/ReservasEM/app"))

android {
    namespace = "cl.duoc.reservasem"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.reservasem"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file("reservasem-release.jks")
            storePassword = "militar123"
            keyAlias = "reservasem"
            keyPassword = "militar123"
        }
    }

    val baseUrlDebug = (project.findProperty("BASE_URL_DEBUG") as? String ?: "http://10.203.51.94:8080/")
        .let { if (it.endsWith("/")) it else "$it/" }
    val baseUrlRelease = (project.findProperty("BASE_URL_RELEASE") as? String ?: "https://TU-BACKEND.onrender.com/")
        .let { if (it.endsWith("/")) it else "$it/" }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$baseUrlDebug\"")
            buildConfigField("long", "NETWORK_TIMEOUT_SECONDS", "10L")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "BASE_URL", "\"$baseUrlRelease\"")
            buildConfigField("long", "NETWORK_TIMEOUT_SECONDS", "15L")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    val composeBom = platform("androidx.compose:compose-bom:2024.02.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Navegación y ViewModel en Compose
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Room (Base de datos SQLite local - versión 2.7.1 compatible con Kotlin 2.2 / KSP2)
    val roomVersion = "2.7.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore (Persistencia local de sesión, Modo Oscuro y Modo Mantención)
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Credential Manager & Google Identity Services (Inicio de sesión con Google)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Autenticación Biométrica (Huella digital / Reconocimiento facial / Credencial de dispositivo)
    implementation("androidx.biometric:biometric:1.1.0")

    // WorkManager (Recordatorios locales de reservas)
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Testing
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.13.12")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Retrofit & Gson (Consumo de APIs externas y Microservicio Spring Boot)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    //
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
