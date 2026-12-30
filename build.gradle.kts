plugins {
    `java-library`
}

group = "ru.javaroot"
version = "1.0.0"

val targetJava = 25
val paperApiVersion: String by project

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(targetJava))
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(targetJava)
        options.compilerArgs.add("-Xlint:all")
    }

    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf("version" to project.version.toString())
        inputs.properties(props)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }

    jar {
        archiveBaseName.set("JQuests")
    }
}
