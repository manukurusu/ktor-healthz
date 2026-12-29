import org.jetbrains.kotlin.gradle.dsl.JvmTarget


plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlin.gradle)
    alias(libs.plugins.vanniktech.publish)
}

group = "dev.kurusu"

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
        freeCompilerArgs.add("-Xjdk-release=21")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

ktlint {
    version.set(
        libs.versions.ktlint.engine
            .get(),
    )
}

dependencies {
    compileOnly(libs.ktor.server.core)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test)
}

val testJavaVersion =
    providers
        .gradleProperty("testJavaVersion")
        .map(String::toInt)
        .orElse(25)

tasks.test {
    useJUnitPlatform()
    javaLauncher =
        javaToolchains.launcherFor {
            languageVersion = testJavaVersion.map(JavaLanguageVersion::of)
        }
}

providers.gradleProperty("ktorTestVersion").orNull?.let { ktorVersion ->
    configurations
        .matching {
            it.name in setOf("testCompileClasspath", "testRuntimeClasspath")
        }.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group == "io.ktor") {
                    useVersion(ktorVersion)
                    because("Verify compatibility with Ktor $ktorVersion")
                }
            }
        }
}

mavenPublishing {
    publishToMavenCentral()
    if (!version.toString().endsWith("-SNAPSHOT")) {
        signAllPublications()
    }

    coordinates(group.toString(), "ktor-healthz", version.toString())

    pom {
        name = "ktor-healthz"
        description = "Minimalist, reflection-free health check plugin for Ktor."
        inceptionYear = "2026"
        url = "https://github.com/manukurusu/ktor-healthz"

        licenses {
            license {
                name = "The MIT License"
                url = "https://opensource.org/licenses/MIT"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "manukurusu"
                name = "Manuel"
                email = "manu.kurusu@gmail.com"
                url = "https://github.com/manukurusu"
                organization = "Individual"
                organizationUrl = "https://github.com/manukurusu"
            }
        }
        scm {
            url = "https://github.com/manukurusu/ktor-healthz"
            connection = "scm:git:git://github.com/manukurusu/ktor-healthz.git"
            developerConnection = "scm:git:ssh://git@github.com/manukurusu/ktor-healthz.git"
        }
    }
}

tasks
    .matching {
        it.name.startsWith("publish") && it.name.contains("MavenCentral")
    }.configureEach {
        val currentVersion = project.version.toString()
        doFirst {
            require(!currentVersion.endsWith("-SNAPSHOT")) {
                "Refusing to publish SNAPSHOT version ($currentVersion) to Maven Central."
            }
        }
    }

tasks.withType<Jar>().configureEach {
    from(rootProject.layout.projectDirectory.file("LICENSE")) {
        into("META-INF")
    }
}
