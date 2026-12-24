import org.cyclonedx.gradle.CyclonedxDirectTask
import org.cyclonedx.model.Component

plugins {
    id("umpty.kotlin-release")
    application
}

application {
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

distributions {
    main {
        contents {
            from(rootProject.files("README.md", "LICENSE", "NOTICES"))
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

tasks.startScripts {
    val needed = JavaVersion.current().majorVersion
    doLast {
        val versionCheck =
            """
            |if [ -n "${'$'}JAVA_HOME" ] && [ -r "${'$'}JAVA_HOME/release" ] ; then
            |    version=${'$'}( sed -n 's/^JAVA_VERSION="\([0-9]*\).*/\1/p' "${'$'}JAVA_HOME/release" )
            |else
            |    version=${'$'}( "${'$'}JAVACMD" -version 2>&1 | sed -n 's/^[^"]*version "\([0-9]*\).*/\1/p' )
            |fi
            |if [ "${'$'}{version:-$needed}" -lt $needed ] ; then
            |    die "ERROR: ${'$'}APP_BASE_NAME needs Java $needed or newer. ${'$'}JAVACMD is an older one."
            |fi
            |
            |
            """.trimMargin()
        val launch = "exec \"\$JAVACMD\""
        val script = unixScript.readText()
        check(script.contains(launch)) { "the start script of Gradle has changed" }
        unixScript.writeText(script.replace(launch, versionCheck + launch))
    }
}

tasks.named("shipped") {
    dependsOn(tasks.installDist)
}

tasks.named<CyclonedxDirectTask>("cyclonedxDirectBom") {
    projectType = Component.Type.APPLICATION
}

tasks.register<Copy>("dist") {
    description = "Copies the distribution archives to the place the release reads."
    from(tasks.distZip, tasks.distTar)
    into(rootProject.layout.buildDirectory.dir("dist"))
}
