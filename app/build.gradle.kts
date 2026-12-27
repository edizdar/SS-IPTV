plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "tr.dizdar.ssiptv"
    compileSdk = 36

    defaultConfig {
        applicationId = "tr.dizdar.ssiptv"
        minSdk = 21
        targetSdk = 36
        versionCode = 16
        versionName = "1.3.12"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("hybrid") {
            dimension = "edition"
            buildConfigField("boolean", "HAS_VLC", "true")
            buildConfigField("String", "EDITION_NAME", "\"Hybrid\"")
            resValue("string", "app_name", "SS IPTV")
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
        }
        create("lite") {
            dimension = "edition"
            applicationIdSuffix = ".lite"
            buildConfigField("boolean", "HAS_VLC", "false")
            buildConfigField("String", "EDITION_NAME", "\"Lite\"")
            resValue("string", "app_name", "SS IPTV Lite")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
        buildConfig = true
        resValues = true
        aidl = false
        shaders = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(17)
}

val buildDirFile = layout.buildDirectory.asFile.get()
val appVersionName = android.defaultConfig.versionName ?: "1.0.0"

tasks.register("copyRenameApk") {
    val buildDir = buildDirFile
    val version = appVersionName
    doLast {
        val copies = listOf(
            "outputs/apk/hybrid/debug/app-hybrid-debug.apk" to "outputs/apk/hybrid/debug/SS-IPTV-Hybrid-v$version-debug.apk",
            "outputs/apk/lite/debug/app-lite-debug.apk" to "outputs/apk/lite/debug/SS-IPTV-Lite-v$version-debug.apk",
            "outputs/apk/hybrid/release/app-hybrid-release-unsigned.apk" to "outputs/apk/hybrid/release/SS-IPTV-Hybrid-v$version-release-unsigned.apk",
            "outputs/apk/lite/release/app-lite-release-unsigned.apk" to "outputs/apk/lite/release/SS-IPTV-Lite-v$version-release-unsigned.apk"
        )
        for ((srcRel, dstRel) in copies) {
            val srcFile = File(buildDir, srcRel)
            if (srcFile.exists()) {
                val dstFile = File(buildDir, dstRel)
                srcFile.copyTo(dstFile, overwrite = true)
                println("APK copied: ${dstFile.absolutePath}")
            }
        }
    }
}

tasks.matching { it.name.startsWith("assemble") }.configureEach {
    finalizedBy("copyRenameApk")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation(libs.androidx.media3.exoplayer.rtsp)
    implementation(libs.androidx.media3.ui)

    "hybridImplementation"(libs.libvlc.all)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
