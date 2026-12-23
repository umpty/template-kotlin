plugins {
    id("umpty.kotlin-release")
    `java-library`
}

java {
    withSourcesJar()
}

tasks.withType<Jar>().configureEach {
    metaInf.from(rootProject.file("LICENSE"))
}

tasks.register<Copy>("dist") {
    description = "Copies the jars to the place the release reads."
    from(tasks.jar, tasks.named("sourcesJar"))
    into(rootProject.layout.buildDirectory.dir("dist"))
}
