import org.cyclonedx.gradle.CyclonedxDirectTask
import org.cyclonedx.model.Component

plugins {
    id("umpty.kotlin-release")
    application
}

distributions {
    main {
        contents {
            from(rootProject.files("README.md", "LICENSE"))
        }
    }
}

listOf(tasks.distTar, tasks.distZip).forEach {
    it.configure { archiveVersion = "" }
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension = "tar.gz"
}

tasks.named<CyclonedxDirectTask>("cyclonedxDirectBom") {
    projectType = Component.Type.APPLICATION
}

tasks.register<Copy>("dist") {
    description = "Copies the distribution archives to the place the release reads."
    from(tasks.distZip, tasks.distTar)
    into(rootProject.layout.buildDirectory.dir("dist"))
}
