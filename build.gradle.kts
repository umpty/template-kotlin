plugins {
    id("umpty.kotlin-application")
}

group = "umpty"
version = "0.1.1"

application {
    mainClass = "umpty.templatekotlin.MainKt"
}

dependencies {
    testImplementation(kotlin("test"))
    testImplementation(platform(libs.junit.bom))
    testRuntimeOnly(libs.junit.platform.launcher)
}
