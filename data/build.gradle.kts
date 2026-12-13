plugins {
    id("java-library")
    alias(libs.plugins.jetbrains.kotlin.jvm)
    // Cobertura de las pruebas unitarias (retroalimentación semana 7)
    jacoco
}
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}
dependencies {
    // Validaciones y formato de montos usados por el modelo y el registro
    implementation(project(":utils"))
    // Coroutines: el repositorio expone funciones suspend y procesa la jornada fuera del hilo principal
    implementation(libs.kotlinx.coroutines.core)

    // Pruebas unitarias de la lógica de negocio (JUnit 4, ya definido en el catálogo de versiones)
    testImplementation(libs.junit)
}

// JaCoCo: al terminar las pruebas (test) se genera el reporte de cobertura
// HTML: data/build/reports/jacoco/test/html/index.html
jacoco {
    toolVersion = libs.versions.jacoco.get()
}
tasks.test {
    finalizedBy(tasks.jacocoTestReport)
}
tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        html.required = true
        xml.required = true
    }
}
