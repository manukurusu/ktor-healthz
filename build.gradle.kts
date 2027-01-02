import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlin.gradle)
    alias(libs.plugins.vanniktech.publish)
    alias(libs.plugins.kover)
    alias(libs.plugins.sonarqube)
}

group = "dev.kurusu"

kotlin {
    jvmToolchain(25)

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_21
            freeCompilerArgs.add("-Xjdk-release=21")
        }

        testRuns["test"].executionTask.configure {
            useJUnitPlatform()
        }
    }

    linuxX64()
    linuxArm64()
    mingwX64()
    macosArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.server.core)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        jvmTest.dependencies {
            implementation(libs.ktor.server.test.host)
        }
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

val testJavaVersion =
    providers
        .gradleProperty("testJavaVersion")
        .map(String::toInt)
        .orElse(25)

tasks.named<Test>("jvmTest") {
    javaLauncher =
        javaToolchains.launcherFor {
            languageVersion = testJavaVersion.map(JavaLanguageVersion::of)
        }
}

providers.gradleProperty("ktorTestVersion").orNull?.let { ktorVersion ->
    configurations
        .matching {
            it.name.endsWith("CompileClasspath") ||
                it.name.endsWith("RuntimeClasspath")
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

kover {
    reports {
        total {
            xml { onCheck = true }
        }
    }
}

sonar {
    properties {
        property("sonar.projectKey", "ktor-healthz")
        property("sonar.projectName", "ktor-healthz")
        property("sonar.organization", "kurusu")
        property("sonar.host.url", "https://sonarcloud.io")

        property("sonar.sources", "src/commonMain")

        property(
            "sonar.tests",
            listOf(
                "src/commonTest/kotlin",
                "src/jvmTest/kotlin",
                "src/linuxX64Test/kotlin",
                "src/macosArm64Test/kotlin",
                "src/mingwX64Test/kotlin",
            ).joinToString(","),
        )

        property("sonar.sourceEncoding", "UTF-8")
        property("sonar.kotlin.file.suffixes", ".kt,.kts")

        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            "build/reports/kover/report.xml",
        )

        property(
            "sonar.junit.reportPaths",
            "build/test-results/test",
        )
    }
}
