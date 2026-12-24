import org.cyclonedx.gradle.CyclonedxDirectTask

plugins {
    id("umpty.kotlin")
    id("org.cyclonedx.bom")
}

tasks.jar {
    manifest.attributes("Implementation-Title" to project.name, "Implementation-Version" to project.version)
}

val directBom =
    tasks.named<CyclonedxDirectTask>("cyclonedxDirectBom") {
        includeConfigs = listOf("runtimeClasspath")
        failOnUnresolvedDependencies = true
        includeBuildSystem = false
        jsonOutput = layout.buildDirectory.file("reports/cyclonedx/${project.name}.cdx.json")
        xmlOutput.convention(null as RegularFile?)
    }

tasks.register("shipped") {
    description = "Puts what a program ships into build/install, where make notices reads it."
}

tasks.register<Copy>("sbom") {
    description = "Copies the bill of materials of the runtime dependencies to the place the release reads."
    from(directBom.flatMap { it.jsonOutput })
    into(rootProject.layout.buildDirectory.dir("dist"))
}
