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

// These optional machine-local paths also work in Android Studio launched without a shell.
val tools = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
fun tool(name: String) = providers.environmentVariable(name).orNull ?: tools.getProperty(name)
val ndkHome = tool("ANDROID_NDK_HOME") ?: error("Set ANDROID_NDK_HOME for SoundFlow Core")
val pinnedNdk = rootProject.file("soundflow-core/ndk.version").readText().trim()
val installedNdk = Properties().apply {
    file("$ndkHome/source.properties").inputStream().use { load(it) }
}.getProperty("Pkg.Revision")?.trim()
check(installedNdk == pinnedNdk) { "SoundFlow Core requires Android NDK $pinnedNdk (found $installedNdk)" }
val coreAbis = listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
val buildSoundFlowCore by tasks.registering(Exec::class) {
    val source = rootProject.file("soundflow-core")
    inputs.files(fileTree(source) { exclude("target/**") })
    inputs.property("ndk", ndkHome)
    inputs.file(file("$ndkHome/source.properties"))
    environment("ANDROID_NDK_HOME", ndkHome)
    listOf("RUSTUP_HOME", "CARGO_HOME").forEach { name ->
        tool(name)?.let { environment(name, it) }
    }
    tool("CARGO_HOME")?.let {
        environment("PATH", "$it/bin" + File.pathSeparator + System.getenv("PATH"))
    }
    outputs.dir(layout.buildDirectory.dir("nativeCore"))
    commandLine(tool("SF_PYTHON") ?: "python3",
        source.resolve("android.py").absolutePath)
}
val verifyCore by tasks.registering {
    dependsOn(buildSoundFlowCore)
    val base = layout.buildDirectory.dir("nativeCore")
    inputs.dir(base)
    doLast {
        val actual = base.get().asFile.walkTopDown().filter { it.extension == "so" }
            .map { it.relativeTo(base.get().asFile).invariantSeparatorsPath }.toSet()
        check(actual == coreAbis.map { "$it/libsoundflow_core.so" }.toSet()) {
            "Missing SoundFlow Core or unexpected native library in nativeCore"
        }
    }
}
tasks.named("preBuild") { dependsOn(verifyCore) }

android {
    sourceSets.getByName("main").jniLibs.srcDir(file("build/nativeCore"))
    namespace = "com.example.comarleyaetheraudio"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.comarleyaetheraudio"
        minSdk = 24
        targetSdk = 35
        versionCode = 50
        versionName = "4.3.0"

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

    buildTypes {
        debug {
            versionNameSuffix = "-debug"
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
