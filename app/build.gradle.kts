plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.cleaner.tiktokfollower"
    compileSdk = 35
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.cleaner.tiktokfollower"
        minSdk = 24
        targetSdk = 34
        versionCode = 7
        versionName = "1.2.5"
    }

    signingConfigs {
        create("release") {
            val ksFile = file("release.keystore")
            val ksPass = System.getenv("TT_KEYSTORE_PASSWORD")
            val ksAlias = System.getenv("TT_KEY_ALIAS") ?: "tiktokcleaner"
            val keyPass = System.getenv("TT_KEY_PASSWORD") ?: ksPass
            if (ksFile.exists() && !ksPass.isNullOrBlank() && !keyPass.isNullOrBlank()) {
                storeFile = ksFile
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            val relSigning = signingConfigs.getByName("release")
            signingConfig = if (relSigning.storeFile != null) {
                relSigning
            } else {
                signingConfigs.getByName("debug")
            }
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

    kotlinOptions {
        jvmTarget = "17"
    }

    applicationVariants.all {
        val variant = this
        outputs.all {
            val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output.outputFileName = if (variant.buildType.name == "release") {
                "Tiktok-Cleaner.apk"
            } else {
                "Tiktok-Cleaner-${variant.buildType.name}.apk"
            }
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
}
