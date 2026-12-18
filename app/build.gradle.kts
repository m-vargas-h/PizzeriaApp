plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // KSP: genera la implementación de la base de datos Room
    alias(libs.plugins.ksp)
}

android {
    namespace = "cl.duoc.pizzeriaapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.pizzeriaapp"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        // Runner propio: deja una sesión iniciada antes de las pruebas instrumentadas (pantallas protegidas por login)
        testInstrumentationRunner = "cl.duoc.pizzeriaapp.PizzeriaTestRunner"
    }

    buildTypes {
        // JaCoCo (retroalimentación semana 7): cobertura de las pruebas instrumentadas (AVD) y unitarias
        // Reporte: ./gradlew :app:createDebugAndroidTestCoverageReport
        //   -> app/build/reports/coverage/androidTest/debug/connected/index.html
        debug {
            enableAndroidTestCoverage = true
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // Desugaring: permite usar java.time (LocalDate) con minSdk 24 (nativo desde API 26)
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }
    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }
}

dependencies {
    // Módulos del proyecto
    implementation(project(":ui"))
    implementation(project(":data"))
    implementation(project(":utils"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Coroutines en EntregaService (serviceScope, delay)
    implementation(libs.kotlinx.coroutines.android)
    // Room: cuentas de usuario (login, bloqueo por intentos y código de recuperación)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.espresso.intents)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}