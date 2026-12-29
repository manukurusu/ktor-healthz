import org.jetbrains.kotlin.gradle.dsl.JvmTarget


plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlin.gradle)
}

group = "dev.kurusu"
version = "0.1.0-SNAPSHOT"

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
