import com.autonomousapps.DependencyAnalysisExtension
import com.autonomousapps.DependencyAnalysisSubExtension
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlinx.kover")
    id("dev.detekt")
    id("org.jlleitschuh.gradle.ktlint")
    id("com.autonomousapps.dependency-analysis")
}

val analysisTools = listOf("detekt", "ktlint", "ktlintRuleset")
val coverageFloor = providers.gradleProperty("coverage").map(String::toInt).getOrElse(90)
val tools = versionCatalogs.named("tools")
val dynamicVersion = Regex("""[\[\](),+]|^latest\.|-SNAPSHOT$""")
val lz4 = tools.findLibrary("lz4-java").get().get()

if (project != rootProject) {
    group = rootProject.group
    version = rootProject.version
}

kotlin {
    explicitApi()
    compilerOptions {
        allWarningsAsErrors = true
        extraWarnings = true
        progressiveMode = true
    }
}

dependencyLocking {
    lockAllConfigurations()
    lockMode = LockMode.STRICT
}

configurations.configureEach {
    dependencies.withType<ExternalDependency>().configureEach {
        require(!version.orEmpty().contains(dynamicVersion)) { "$group:$name:$version is not an exact version" }
    }
}

configurations.matching { it.name in analysisTools }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.lz4:lz4-java"))
            .using(module("$lz4"))
            .because("GHSA-vqf4-7m7x-wgfc and others, fixed only in the maintained fork")
    }
}

dependencies {
    constraints {
        analysisTools.forEach { tool ->
            add(tool, tools.findLibrary("guava").get()) {
                because("GHSA-xxph-c9ww-hj94 in the version the Kotlin Analysis API asks for")
            }
            add(tool, tools.findLibrary("opentelemetry-api").get()) {
                because("GHSA-ccrj-gw8r-854m in the version the Kotlin Analysis API asks for")
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

kover {
    reports {
        verify {
            rule {
                minBound(coverageFloor, CoverageUnit.LINE)
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("detekt.yml"))
    failOnSeverity = FailOnSeverity.Warning
}

tasks.withType<Detekt>().configureEach {
    val generated = layout.buildDirectory.get().asFile
    exclude { it.file.startsWith(generated) }
}

tasks.register("detektSources") {
    description = "Runs detekt with type resolution over every source set."
    dependsOn(sourceSets.names.map { "detekt${it.replaceFirstChar(Char::uppercase)}" })
}

ktlint {
    version = tools.findVersion("ktlint").get().requiredVersion
    filter {
        val generated = layout.buildDirectory.get().asFile
        exclude { it.file.startsWith(generated) }
    }
}

if (project == rootProject) {
    val scripts =
        fileTree(projectDir) {
            include("*.kts", "build-logic/*.kts", "build-logic/src/**/*.kts")
        }
    listOf("runKtlintCheckOverKotlinScripts", "runKtlintFormatOverKotlinScripts").forEach {
        tasks.named<BaseKtLintCheckTask>(it) { setSource(scripts) }
    }
    configure<DependencyAnalysisExtension> {
        issues {
            all {
                onAny {
                    severity("fail")
                }
            }
        }
    }
} else {
    configure<DependencyAnalysisSubExtension> {
        issues {
            onAny {
                severity("fail")
            }
        }
    }
}

tasks.register<DependencyReportTask>("lockDependencies") {
    description = "Resolves every configuration so that --write-locks records all of them."
    outputFile =
        layout.buildDirectory
            .file("reports/dependencies.txt")
            .get()
            .asFile
}
