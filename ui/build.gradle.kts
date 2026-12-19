// Módulo de UI: pantallas en Jetpack Compose, tema y ViewModel que expone los datos con StateFlow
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
    // enableAndroidTestCoverage: las pruebas instrumentadas de app también miden las clases de :ui
    buildTypes {
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }
    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }
}

// Optimización: clases inmutables de :data declaradas estables para el compilador de Compose
composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_estabilidad.conf"))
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

    // ViewModel: api porque las Activities (módulo app) crean los ViewModels con by viewModels()
    // Los ViewModels exponen StateFlow (kotlinx-coroutines); collectAsState viene incluido en Compose runtime
    api(libs.androidx.lifecycle.viewmodel.ktx)

    // PizzeriaRoute: BackHandler (botón atrás)
    implementation(libs.androidx.activity.compose)

    // Coroutines: viewModelScope lanza la carga en el hilo principal de Android
    implementation(libs.kotlinx.coroutines.android)

    // Pruebas unitarias de los ViewModels (JVM) con repositorios falsos y de integración con los reales
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    coreLibraryDesugaring(libs.desugar.jdk.libs)
}
