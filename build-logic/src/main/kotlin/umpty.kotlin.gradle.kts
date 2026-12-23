import com.autonomousapps.DependencyAnalysisExtension
import com.autonomousapps.DependencyAnalysisSubExtension
import dev.detekt.gradle.extensions.FailOnSeverity
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlinx.kover")
    id("dev.detekt")
    id("org.jlleitschuh.gradle.ktlint")
    id("com.autonomousapps.dependency-analysis")
}

val analysisTools = listOf("detekt", "ktlint", "ktlintRuleset")
val coverageFloor = providers.gradleProperty("coverage").map(String::toInt).getOrElse(90)
val ktlintVersion = versionCatalogs.named("libs").findVersion("ktlint").get().requiredVersion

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

configurations.matching { it.name in analysisTools }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.lz4:lz4-java"))
            .using(module("at.yawk.lz4:lz4-java:1.16.0"))
            .because("GHSA-vqf4-7m7x-wgfc and others, fixed only in the maintained fork")
    }
}

dependencies {
    constraints {
        analysisTools.forEach { tool ->
            add(tool, "com.google.guava:guava:33.8.0-jre") {
                because("GHSA-xxph-c9ww-hj94 in the version the Kotlin Analysis API asks for")
            }
            add(tool, "io.opentelemetry:opentelemetry-api:1.69.1") {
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

ktlint {
    version = ktlintVersion
}

if (project == rootProject) {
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
    outputFile = layout.buildDirectory.file("reports/dependencies.txt").get().asFile
}
