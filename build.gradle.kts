plugins {
    kotlin("jvm") version "2.1.10"
    `maven-publish`
}

group = "org.rph"
version = "1.8.0"

repositories {
    mavenCentral()

    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }

    maven {
        url = uri("https://libraries.minecraft.net/")
    }
}

dependencies {
    testImplementation(kotlin("test"))
    testCompileOnly("org.github.paperspigot:paperspigot-api:1.8.8-R0.1-20160806.221350-1")

    compileOnly("org.github.paperspigot:paperspigot-api:1.8.8-R0.1-20160806.221350-1")
    compileOnly("net.dmulloy2:ProtocolLib:5.1.0")
    compileOnly("com.mojang:authlib:1.5.21")
}

tasks.test {
    // no testing
}
kotlin {
    jvmToolchain(8)
}

java {
    withSourcesJar()
    withJavadocJar() // for Kotlin this is an empty stub unless you add Dokka; still harmless
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}