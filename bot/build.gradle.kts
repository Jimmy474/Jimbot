import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath(libs.flyway.database.postgresql)
        classpath(libs.postgresql)
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadow.jar)
    alias(libs.plugins.ksp)
    alias(libs.plugins.flyway)
}

group = "com.jimmy"
version = "1.0-ALPHA"

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://snapshots.kord.dev/")
}

dependencies {
    implementation(libs.kord.core)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(files("libs/klashapi-0.1.0-alpha.1.jar"))
    implementation(libs.dotenv.kotlin)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.okhttp3)

    implementation(libs.postgresql)
    implementation(libs.hikaricp)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.flyway)

    implementation(libs.bundles.exposed)

    implementation(libs.bundles.ktor.client)
    implementation(libs.jsoup)

    implementation(libs.toml4j)

    implementation(libs.logback.classic)

    implementation(project(":ksp-processor"))
    ksp(project(":ksp-processor"))

    testImplementation(libs.h2)

    testImplementation(kotlin("test"))
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit)
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "com.jimmy.MainKt"
    }
}

tasks.shadowJar {
    mergeServiceFiles()
    duplicatesStrategy = DuplicatesStrategy.INCLUDE

    archiveFileName.set("bot.jar")
}

kotlin {
    jvmToolchain(21)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

flyway {
    url = "jdbc:postgresql://localhost:5432/"
    user = ""
    password = ""
    schemas = arrayOf("public")
}

tasks.named<KotlinCompile>("compileKotlin") {
    compilerOptions {
        freeCompilerArgs.add("-Xreturn-value-checker=full")
    }
}