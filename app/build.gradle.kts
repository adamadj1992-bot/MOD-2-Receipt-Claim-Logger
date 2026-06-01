plugins {
    id("com.android.application")
}

android {
    namespace = "uk.gov.mod.jhub.receiptclaim"
    compileSdk = 36

    defaultConfig {
        applicationId = "uk.gov.mod.jhub.receiptclaim"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
}
