plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
    idea
}

group = "com.jimmy"
version = "1.0-ALPHA"

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.ksp.api)
}

kotlin {
    jvmToolchain(21)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

idea {
    module {
        sourceDirs = sourceDirs + file("build/generated/ksp/main/kotlin")
        generatedSourceDirs =
            generatedSourceDirs + file("build/generated/ksp/main/kotlin") + file("build/generated/ksp/test/kotlin")
    }
}