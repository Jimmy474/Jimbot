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
    implementation(libs.text.case)
    implementation(libs.text.case.ktx)
}

kotlin {
    jvmToolchain(25)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

idea {
    module {
        sourceDirs = sourceDirs + file("build/generated/ksp/main/kotlin")
        generatedSourceDirs =
            generatedSourceDirs + file("build/generated/ksp/main/kotlin") + file("build/generated/ksp/test/kotlin")
    }
}