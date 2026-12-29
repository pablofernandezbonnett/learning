import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    kotlin("jvm") version "2.5.0" apply false
    kotlin("plugin.spring") version "2.5.0" apply false
}

group = "dev.learning"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

val labLanguage = providers.gradleProperty("labLanguage").getOrElse("java")
require(labLanguage in setOf("java", "kotlin")) {
    "Use -PlabLanguage=java or -PlabLanguage=kotlin"
}

if (labLanguage == "kotlin") {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    sourceSets.named("main") {
        java.setSrcDirs(emptyList<String>())
    }
    layout.buildDirectory.set(layout.projectDirectory.dir("build/kotlin"))
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    if (labLanguage == "kotlin") {
        implementation(kotlin("reflect"))
        implementation("tools.jackson.module:jackson-module-kotlin")
    }
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.bootJar {
    archiveFileName.set("backend-engineering-lab.jar")
}
