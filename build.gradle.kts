import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

kover {
    reports {
        filters {
            includes {
                classes("poker.model.*")
            }
        }

        verify {
            rule {
                bound {
                    minValue = 90
                    coverageUnits = CoverageUnit.LINE
                }

                bound {
                    minValue = 80
                    coverageUnits = CoverageUnit.BRANCH
                }
            }
        }
    }
}

plugins {
    kotlin("jvm") version "2.4.21"
    application
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
}

group = "com.example.poker"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("MainKt")
}

tasks.test {
    useJUnitPlatform()
}