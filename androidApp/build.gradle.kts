plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

abstract class PrepareSplashArtwork : DefaultTask() {
    @get:InputFile
    abstract val calligraphy: RegularFileProperty

    @get:OutputDirectory
    abstract val androidResources: DirectoryProperty

    @TaskAction
    fun prepareVector() {
        val themedVector = calligraphy.get().asFile.readText()
            .replaceFirst("<vector ", "<vector android:tint=\"?attr/startupInk\" ")
        val destination = androidResources.file("drawable/splash_calligraphy.xml").get().asFile
        destination.parentFile.mkdirs()
        destination.writeText(themedVector)
    }
}

val splashArtwork = tasks.register<PrepareSplashArtwork>("prepareSplashArtwork") {
    calligraphy.set(rootProject.layout.projectDirectory.file(
        "androidApp/src/main/res/drawable/adhkar_calligraphy.xml",
    ))
    androidResources.set(layout.buildDirectory.dir("generated/splashCalligraphy"))
}

androidComponents {
    onVariants {
        it.sources.res?.addGeneratedSourceDirectory(splashArtwork, PrepareSplashArtwork::androidResources)
    }
}

val releaseSigning = listOf(
    "ALADHKAR_KEYSTORE_FILE",
    "ALADHKAR_KEYSTORE_PASSWORD",
    "ALADHKAR_KEY_ALIAS",
    "ALADHKAR_KEY_PASSWORD",
).associateWith { providers.environmentVariable(it).orNull }
val useReleaseSigning = releaseSigning.values.any { !it.isNullOrBlank() }
require(!useReleaseSigning || releaseSigning.values.all { !it.isNullOrBlank() }) {
    "Provide all Al-Adhkar Android release signing values, or build without signing."
}

android {
    namespace = "com.aladhkar.android"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    sourceSets.getByName("main") {
        assets.directories.add(rootProject.file("shared/catalog").absolutePath)
        assets.directories.add(rootProject.file("third_party/fonts").absolutePath)
        res.directories.add(rootProject.file("assets").absolutePath)
    }
    defaultConfig {
        applicationId = "com.aladhkar.android"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.0"
        resValue("string", "app_name_generated", "Al-Adhkar")
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
    val productionSigning = if (useReleaseSigning) signingConfigs.create("production") {
        storeFile = file(releaseSigning.getValue("ALADHKAR_KEYSTORE_FILE")!!)
        storePassword = releaseSigning.getValue("ALADHKAR_KEYSTORE_PASSWORD")
        keyAlias = releaseSigning.getValue("ALADHKAR_KEY_ALIAS")
        keyPassword = releaseSigning.getValue("ALADHKAR_KEY_PASSWORD")
    } else null
    buildTypes.getByName("release") {
        signingConfig = productionSigning
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
    }
    buildTypes.getByName("debug") {
        applicationIdSuffix = ".debug"
        versionNameSuffix = "-debug"
        resValue("string", "app_name_generated", "Al-Adhkar Debug")
    }
    buildTypes.configureEach {
        val contentUrl = providers.gradleProperty("aladhkarContentBaseUrl").orNull
        require(contentUrl.isNullOrEmpty() || Regex("https://[A-Za-z0-9./_-]+").matches(contentUrl))
        buildConfigField("String", "CONTENT_BASE_URL", contentUrl?.let { "\"$it\"" } ?: "null")
    }
}
dependencies {
    implementation(project(":shared"))
    implementation(platform("androidx.compose:compose-bom:2026.05.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3:1.5.0-alpha18")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("com.squareup.okio:okio:3.16.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
}
