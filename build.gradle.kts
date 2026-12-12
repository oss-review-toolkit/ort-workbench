import dev.detekt.gradle.Detekt
import dev.detekt.gradle.report.ReportMergeTask

import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

val javaLanguageVersion = project.property("javaLanguageVersion") as String

plugins {
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kotlin)
}

group = "org.ossreviewtoolkit.workbench"
version = "1.0.0"

dependencies {
    implementation(libs.bundles.compose)
    implementation(libs.bundles.fileKit)
    implementation(libs.bundles.richtext)
    implementation(libs.composeFoundation)
    implementation(libs.composeMaterial3)
    implementation(libs.composeUi)
    implementation(libs.composeUiToolingPreview)
    implementation(libs.dataTableMaterial3)
    implementation(libs.jacksonModuleKotlin)
    implementation(libs.kotlinxCoroutinesSwing)
    implementation(libs.lifecycleViewModel)
    implementation(libs.lifecycleViewModelCompose)
    implementation(libs.lifecycleViewModelNavigation3)
    implementation(libs.log4jApiKotlin)
    implementation(libs.log4jApiToSlf4j)
    implementation(libs.logbackClassic)
    implementation(libs.navigation3Ui)
    implementation(ortLibs.analyzer)
    implementation(ortLibs.model)
    implementation(ortLibs.reporter)
    implementation(ortLibs.utils.common)
    implementation(ortLibs.utils.spdxExpression)
    implementation(platform(ortLibs.ortPlugins.packageConfigurationProviders))

    testImplementation(libs.bundles.kotest)
    testImplementation(libs.composeUiTest)

    detektPlugins(libs.composeRulesDetekt)
    detektPlugins(libs.detektFormatting)
    detektPlugins(ortLibs.detektRules)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(javaLanguageVersion)
        vendor = JvmVendorSpec.ADOPTIUM
    }
}

tasks.named<UpdateDaemonJvm>("updateDaemonJvm") {
    languageVersion = JavaLanguageVersion.of(javaLanguageVersion)
    vendor = JvmVendorSpec.ADOPTIUM
}

val maxKotlinJvmTarget = runCatching { JvmTarget.fromTarget(javaLanguageVersion) }
    .getOrDefault(enumValues<JvmTarget>().max())

tasks.withType<KotlinCompile> {
    compilerOptions {
        allWarningsAsErrors = true
        jvmTarget = maxKotlinJvmTarget
    }
}

detekt {
    config.from(files("detekt.yml"))
    buildUponDefaultConfig = true
    basePath = rootDir
    source.from(fileTree(".") { include("*.gradle.kts") })
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = maxKotlinJvmTarget.target

    // Do not analyze generated code, like the accessors for the Compose resources.
    val generatedSourcesDir = layout.buildDirectory.dir("generated").get().asFile
    exclude { it.file.startsWith(generatedSourcesDir) }

    reports {
        sarif.required = true
    }
}

tasks.register<ReportMergeTask>("mergeDetektReports") {
    input = fileTree(layout.buildDirectory.dir("reports/detekt")) {
        include("*.sarif")
        exclude("merged.sarif")
    }

    output = layout.buildDirectory.file("reports/detekt/merged.sarif")

    // Merge the reports of the detekt tasks that run in the same build.
    mustRunAfter(tasks.withType<Detekt>())
}

tasks.test {
    useJUnitPlatform()

    // Do not use the ORT data directory of the user, e.g. for the workbench settings, and start without settings.
    val ortDataDir = layout.buildDirectory.dir("ort-data-test").get().asFile
    environment("ORT_DATA_DIR", ortDataDir.absolutePath)
    doFirst { ortDataDir.deleteRecursively() }
}

compose {
    desktop {
        application {
            mainClass = "org.ossreviewtoolkit.workbench.MainKt"

            nativeDistributions {
                targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
                packageName = "ort-workbench"
                packageVersion = project.version.toString()

                val iconsRoot = project.file("src/main/composeResources/drawable")

                macOS {
                    iconFile = iconsRoot.resolve("app-icon.icns")
                    jvmArgs("-Dapple.awt.application.appearance=system")
                }

                windows {
                    iconFile = iconsRoot.resolve("app-icon.ico")
                }

                linux {
                    iconFile = iconsRoot.resolve("app-icon.png")
                }
            }
        }
    }
}
