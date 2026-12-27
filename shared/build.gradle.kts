import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val localContent = providers.gradleProperty("aladhkarContentDir").orElse("../aladhkar-content")
val referenceFonts = providers.gradleProperty("aladhkarReferenceFontsDir")
    .orElse("../alhikma/app/src/main/res/font")
val bundledContent = tasks.register<Sync>("bundleCatalog") {
    val source = rootProject.file(localContent.get())
    from("src/commonMain/composeResources") {
        exclude("drawable/adhkar_calligraphy.svg", "drawable/muhammad_pbuh.svg")
    }
    val fontSource = rootProject.file(referenceFonts.get())
    val referenceFontNames = listOf(
        "google_sans_regular.ttf", "google_sans_medium.ttf", "google_sans_bold.ttf",
        "lora_regular.ttf", "lora_italic.ttf", "lora_bold.ttf", "lora_bold_italic.ttf",
        "kfgqpc_uthman_taha_naskh.ttf", "kfgqpc_uthman_taha_naskh_bold.ttf",
        "noto_nastaliq_urdu_regular.ttf", "noto_serif_bengali_regular.ttf", "noto_serif_bengali_bold.ttf",
    )
    from(fontSource) {
        include(referenceFontNames)
        into("font")
    }
    from(rootProject.layout.projectDirectory.dir("third_party/fonts")) {
        into("files/licenses")
    }
    from(source.resolve("translations")) {
        include("ar.pb.gz")
        // Keep AAPT from expanding GZIP assets while packaging the APK.
        rename { name -> "$name.bin" }
        into("files/catalog")
    }
    from(source.resolve("inventory/versions")) {
        include("resources.pb.gz")
        // Keep AAPT from expanding GZIP assets while packaging the APK.
        rename { name -> "$name.bin" }
        into("files/catalog")
    }
    doFirst {
        require(referenceFontNames.all { fontSource.resolve(it).isFile }) {
            "Reference typography is missing from ${fontSource.path}. Set aladhkarReferenceFontsDir to the font directory."
        }
        require(source.resolve("inventory/versions/resources.pb.gz").isFile &&
            source.resolve("translations/ar.pb.gz").isFile) {
            "Verified content is missing from ${source.path}. Set aladhkarContentDir to its location."
        }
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
            it.compilations.getByName("main").cinterops.create("gzip")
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
    }
}
