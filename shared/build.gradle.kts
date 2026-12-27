import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val bundledContent = tasks.register<Sync>("bundleCatalog") {
    from("src/commonMain/composeResources") {
        exclude("drawable/adhkar_calligraphy.svg", "drawable/muhammad_pbuh.svg")
    }
    from(rootProject.layout.projectDirectory.dir("third_party/fonts")) {
        into("files/licenses")
    }
    into(layout.buildDirectory.dir("generated/catalog"))
}
compose.resources {
    customDirectory(sourceSetName = "commonMain", directoryProvider = bundledContent.map {
        it.destinationDir.let { directory -> layout.projectDirectory.dir(directory.absolutePath) }
    })
    packageOfResClass = "com.aladhkar.resources"
}

kotlin {
    android {
        namespace = "com.aladhkar.shared"
        compileSdk = 36
        minSdk = 24
        androidResources.enable = true
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        withHostTestBuilder {}
    }

    if (System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
        listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach {
            it.binaries.framework {
                baseName = "AlAdhkar"
                isStatic = true
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-protobuf:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("com.squareup.okio:okio:3.16.4")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        named("androidHostTest") {
            resources.srcDir("src/commonMain/composeResources/files/catalog")
        }
    }
}
