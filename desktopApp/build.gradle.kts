import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val demo: SourceSet = sourceSets.create("demo") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

configurations["demoImplementation"].extendsFrom(configurations["implementation"])
configurations["demoRuntimeOnly"].extendsFrom(configurations["runtimeOnly"])

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)

    "demoImplementation"(project(":shared"))
    "demoImplementation"(compose.desktop.currentOs)
}

tasks.register<JavaExec>("runDemo") {
    group = "application"
    description = "Run the isolated fast demo build against the demo backend."
    mainClass.set("com.mailventure.app.demo.DemoMainKt")
    classpath = demo.runtimeClasspath
    systemProperty("apple.awt.application.name", "Mailventure Demo")
}

compose.desktop {
    application {
        mainClass = "com.mailventure.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Mailventure"
            packageVersion = "1.0.0"
            description = "Letters that travel the world."
        }
    }
}
