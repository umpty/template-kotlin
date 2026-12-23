plugins {
    id("umpty.kotlin")
    application
}

distributions {
    main {
        contents {
            from(rootProject.files("README.md", "LICENSE"))
        }
    }
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension = "tar.gz"
}

tasks.register<Copy>("dist") {
    description = "Copies the distribution archives to the place the release reads."
    from(tasks.distZip, tasks.distTar)
    into(rootProject.layout.buildDirectory.dir("dist"))
}
