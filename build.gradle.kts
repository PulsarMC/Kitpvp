plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

group = "ltd.pulsar"
version = "2.5.0-26.3"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://jitpack.io") {
        content { includeGroup("com.github.MilkBowl") }
    }
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
    maven("https://maven.enginehub.org/repo/") {
        metadataSources {
            mavenPom()
            artifact()
            ignoreGradleMetadataRedirection()
        }
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.271-stable")
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.13") {
        exclude(group = "org.bstats", module = "bstats-bukkit")
    }
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") {
        isTransitive = false
    }
    compileOnly("com.googlecode.json-simple:json-simple:1.1.1")
    compileOnly("com.google.code.findbugs:jsr305:3.0.2")
    compileOnly("org.xerial:sqlite-jdbc:3.36.0.3")

    implementation("com.github.cryptomorin:XSeries:14.0.0")
    implementation("mysql:mysql-connector-java:5.1.44")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25)
    }

    processResources {
        inputs.property("version", project.version.toString())
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand("version" to project.version.toString())
        }
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveClassifier.set("")
        archiveFileName.set("${project.name}-${project.version}.jar")
        relocate("com.cryptomorin.xseries", "ltd.pulsar.kitpvp.libs.xseries")
        relocate("com.mysql", "ltd.pulsar.sql")
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    }

    assemble {
        dependsOn(shadowJar)
    }
}
