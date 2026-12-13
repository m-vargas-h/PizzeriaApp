// Módulo de UI: pantallas en Jetpack Compose, tema y ViewModel que expone los datos con LiveData
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "cl.duoc.pizzeriaapp.ui"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // Desugaring: java.time (LocalDate) con minSdk 24, igual que en app
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }

    // JaCoCo (retroalimentación semana 7): cobertura de las pruebas unitarias de los ViewModels
    // Reporte: ./gradlew :ui:createDebugUnitTestCoverageReport -> ui/build/reports/coverage/test/debug/index.html
    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
    }
    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }
}

dependencies {
    // api: la pantalla y el ViewModel exponen tipos de data (EstadoPizzeria, Pedido...) a quien use :ui
    api(project(":data"))
    implementation(project(":utils"))

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    // Íconos del menú y de la barra superior
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // ViewModel y LiveData: api porque MainActivity (módulo app) crea los ViewModels con by viewModels()
    api(libs.androidx.lifecycle.viewmodel.ktx)
    api(libs.androidx.lifecycle.livedata.ktx)

    // PizzeriaRoute: observeAsState (LiveData -> estado de Compose) y BackHandler (botón atrás)
    implementation(libs.androidx.compose.runtime.livedata)
    implementation(libs.androidx.activity.compose)

    // Coroutines: viewModelScope lanza la carga en el hilo principal de Android
    implementation(libs.kotlinx.coroutines.android)

    // Pruebas unitarias de los ViewModels (JVM) con repositorios falsos y de integración con los reales
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.arch.core.testing)

    coreLibraryDesugaring(libs.desugar.jdk.libs)
}
