plugins {
    id("kmptest.kmp.library")
}

kotlin {
    android {
        namespace = "com.example.kmptest.core.model"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
}
