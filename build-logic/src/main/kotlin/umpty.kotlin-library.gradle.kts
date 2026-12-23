plugins {
    id("umpty.kotlin")
    `java-library`
}

java {
    withSourcesJar()
}

tasks.register<Copy>("dist") {
    description = "Copies the jars to the place the release reads."
    from(tasks.jar, tasks.named("sourcesJar"))
    into(rootProject.layout.buildDirectory.dir("dist"))
}
