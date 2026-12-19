// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.jetbrains.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
    // Reporte de cobertura consolidado
    jacoco
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Reporte de cobertura consolidado (retroalimentación semana 8): una sola vista para :data, :utils, :ui y :app
// Junta las pruebas unitarias (data y ui) y las instrumentadas (app, en el AVD)
// Uso (un solo comando, con un emulador encendido):
//   ./gradlew :data:test :ui:testDebugUnitTest :app:connectedDebugAndroidTest reporteCobertura
// Sin emulador también funciona solo con las unitarias: ./gradlew :data:test :ui:testDebugUnitTest reporteCobertura
// HTML: build/reports/jacoco/reporteCobertura/html/index.html
tasks.register<JacocoReport>("reporteCobertura") {
    group = "verification"
    description = "Cobertura consolidada de las pruebas unitarias e instrumentadas de todos los módulos"
    mustRunAfter(":data:test", ":ui:testDebugUnitTest", ":app:connectedDebugAndroidTest")

    // Código generado que no se prueba: recursos, Room (_Impl), Compose (ComposableSingletons) y vistas previas
    val excluidos = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/*_Impl*.*", "**/*ComposableSingletons*.*", "**/*PreviewKt*.*"
    )
    classDirectories.setFrom(
        fileTree("data/build/classes/kotlin/main") { exclude(excluidos) },
        fileTree("utils/build/classes/kotlin/main") { exclude(excluidos) },
        fileTree("ui/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes") { exclude(excluidos) },
        fileTree("app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes") { exclude(excluidos) }
    )
    sourceDirectories.setFrom(
        files("data/src/main/java", "utils/src/main/java", "ui/src/main/java", "app/src/main/java")
    )
    // Solo los archivos que existan: si no se corrieron las instrumentadas, el reporte usa las unitarias
    executionData.setFrom(
        fileTree(rootDir) {
            include(
                "data/build/jacoco/test.exec",
                "ui/build/outputs/unit_test_code_coverage/debugUnitTest/*.exec",
                "app/build/outputs/code_coverage/debugAndroidTest/connected/**/*.ec"
            )
        }
    )
    reports {
        html.required = true
        xml.required = true
    }
}