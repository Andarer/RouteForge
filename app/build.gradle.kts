plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.routeforge"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.routeforge"
        minSdk = 21
        targetSdk = 35
        versionCode = 18
        versionName = "1.15.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    signingConfigs {
        create("routeForge") {
            val keystorePath = providers.gradleProperty("routeforge.keystore").orNull
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = providers.gradleProperty("routeforge.storePassword").orNull
                keyAlias = providers.gradleProperty("routeforge.keyAlias").orNull
                keyPassword = providers.gradleProperty("routeforge.keyPassword").orNull
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("routeForge")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("routeForge")
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
