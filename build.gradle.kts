import nl.littlerobots.vcu.plugin.resolver.VersionSelectors
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.version.catalogue.update)
    alias(libs.plugins.shadow.jar)
}

group = "com.jimmy"
version = "1.0-ALPHA"

repositories {
    mavenCentral()
    maven("https://snapshots.kord.dev/")
}

dependencies {
    implementation(libs.kord.core)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.dotenv.kotlin)
    implementation(libs.clash.api) {
        exclude("org.apache.commons", "commons-lang3")
    }
    implementation(libs.apache.commons.lang3)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)

    implementation(libs.postgresql)
    implementation(libs.hikaricp)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.flyway)

    implementation(libs.bundles.exposed)

    implementation(libs.bundles.ktor.client)
    implementation(libs.jsoup)

    implementation(libs.toml4j)

    implementation(libs.logback.classic)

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
    mergeServiceFiles {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }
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

tasks.named<KotlinCompile>("compileKotlin") {
    compilerOptions {
        freeCompilerArgs.add("-Xreturn-value-checker=full")
        freeCompilerArgs.add("-Xcontext-sensitive-resolution")
    }
}

versionCatalogUpdate {
    versionSelector(VersionSelectors.LATEST)
}