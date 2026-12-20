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
        targetSdk = 28
        versionCode = 2
        versionName = "1.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {\n        unitTests.isReturnDefaultValues = true\n    }\n    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}
\ndependencies {\n    testImplementation("junit:junit:4.13.2")\n}\n