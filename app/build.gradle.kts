import java.util.Properties
import java.security.KeyStore
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
}

ksp { arg("room.schemaLocation", file("schemas").absolutePath) }

val soundFlowSigningFile = rootProject.file("signing.properties")
val official = providers.gradleProperty("sfOfficial").orNull == "true"
val soundFlowSigning = Properties().apply {
    if (official) {
        check(soundFlowSigningFile.isFile) { "Missing private signing configuration" }
        soundFlowSigningFile.inputStream().use { load(it) }
        val store = KeyStore.getInstance(
            rootProject.file(requireNotNull(getProperty("storeFile"))),
            requireNotNull(getProperty("storePassword")).toCharArray()
        )
        val alias = requireNotNull(getProperty("keyAlias"))
        check(store.isKeyEntry(alias)) { "Signing entry unavailable" }
        val fingerprint = MessageDigest.getInstance("SHA-256")
            .digest(store.getCertificate(alias).encoded).joinToString("") { "%02x".format(it) }
        check(fingerprint == "31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b") {
            "Identity differs from SoundFlow 4.0.1"
        }
    }
}

// Opt-in debug variant only. Release never sees the experimental binaries.
val sfRust = providers.gradleProperty("sfRust").orNull == "true"
val buildSoundFlowCore by tasks.registering(Exec::class) {
    val source = rootProject.file("soundflow-core")
    inputs.files(fileTree(source) { exclude("target/**") })
    inputs.property("ndk", providers.environmentVariable("ANDROID_NDK_HOME"))
    outputs.dir(layout.buildDirectory.dir("nativeCore"))
    commandLine(providers.environmentVariable("SF_PYTHON").orElse("python3").get(),
        source.resolve("android.py").absolutePath)
}
tasks.named("preBuild") { dependsOn(buildSoundFlowCore) }

android {
    sourceSets.getByName("main").jniLibs.srcDir(file("build/nativeCore"))
    namespace = "com.example.comarleyaetheraudio"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.comarleyaetheraudio"
        minSdk = 24
        targetSdk = 35
        versionCode = 45
        versionName = "4.1.0"
        buildConfigField("boolean", "RUST_ENABLED", "false")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (official) create("soundFlowRelease") {
            storeFile = rootProject.file(requireNotNull(soundFlowSigning.getProperty("storeFile")))
            storePassword = requireNotNull(soundFlowSigning.getProperty("storePassword"))
            keyAlias = requireNotNull(soundFlowSigning.getProperty("keyAlias"))
            keyPassword = requireNotNull(soundFlowSigning.getProperty("keyPassword"))
        }
    }

    if (sfRust) {
        val nativeDir = file("build/sfPilot")
        listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86").forEach {
            check(nativeDir.resolve("$it/libsflab.so").isFile) { "Build sfPilot for $it first" }
        }
        sourceSets.getByName("debug").jniLibs.srcDir(nativeDir)
    }
    buildTypes {
        debug {
            buildConfigField("boolean", "RUST_ENABLED", sfRust.toString())
            versionNameSuffix = if (sfRust) "-pilot" else "-debug"
        }
        release {
            if (official) signingConfig = signingConfigs.getByName("soundFlowRelease")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true // ⚡ HABILITADO CORRECTAMENTE AQUÍ
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // Core & Lifecycle
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.documentfile)

    // Jetpack Compose UI
    implementation(platform(libs.androidx.compose.bom))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation(libs.androidx.palette.ktx)

    // Room
    val roomVersion = "2.7.2"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Media3
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")

    // Coil
    implementation("io.coil-kt:coil-compose:2.7.0")

    // ID3 lyrics are read locally without a file writer.

    // Testing
    debugImplementation("androidx.concurrent:concurrent-futures:1.2.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
