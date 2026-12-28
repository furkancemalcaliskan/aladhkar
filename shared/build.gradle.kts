import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
}

kotlin {
    jvm {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }

    if (providers.gradleProperty("aladhkarPlatform").orNull != "android" &&
        System.getProperty("os.name").startsWith("Mac", ignoreCase = true)
    ) {
        listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach { target ->
            target.binaries.framework {
                baseName = "AlAdhkar"
                isStatic = true
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-protobuf:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("com.squareup.okio:okio:3.16.4")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest {
            resources.srcDir("catalog/files/catalog")
        }
    }
}
