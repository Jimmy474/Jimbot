import nl.littlerobots.vcu.plugin.resolver.VersionSelectors

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.version.catalogue.update)
}

group = "com.jimmy"
version = "1.0-ALPHA"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(21)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

versionCatalogUpdate {
    versionSelector(VersionSelectors.LATEST)
}