import dev.detekt.gradle.extensions.FailOnSeverity
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

buildscript {
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
    }
    dependencies {
        constraints {
            classpath("org.freemarker:freemarker:2.3.35") {
                because("GHSA-27j2-h3m2-8237 in the version Kover asks for")
            }
        }
    }
}

plugins {
    application
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.dependency.analysis)
}

group = "umpty"
version = "0.1.0"

kotlin {
    explicitApi()
    compilerOptions {
        allWarningsAsErrors = true
        extraWarnings = true
        progressiveMode = true
    }
}

application {
    mainClass = "umpty.templatekotlin.MainKt"
}

dependencyLocking {
    lockAllConfigurations()
    lockMode = LockMode.STRICT
}

val analysisTools = listOf("detekt", "ktlint", "ktlintRuleset")

configurations.matching { it.name in analysisTools }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.lz4:lz4-java"))
            .using(module("at.yawk.lz4:lz4-java:1.16.0"))
            .because("GHSA-vqf4-7m7x-wgfc and others, fixed only in the maintained fork")
    }
}

dependencies {
    testImplementation(kotlin("test"))
    testImplementation(platform(libs.junit.bom))
    testRuntimeOnly(libs.junit.platform.launcher)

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

tasks.test {
    useJUnitPlatform()
}

kover {
    reports {
        verify {
            rule {
                minBound(90, CoverageUnit.LINE)
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom("detekt.yml")
    failOnSeverity = FailOnSeverity.Warning
}

ktlint {
    version = libs.versions.ktlint
}

dependencyAnalysis {
    issues {
        all {
            onAny {
                severity("fail")
            }
        }
    }
}

distributions {
    main {
        contents {
            from("README.md", "LICENSE")
        }
    }
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension = "tar.gz"
}
