plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.example.kmptest.core.network"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            // HttpClient / Json は NetworkBindings の公開関数に出てくるので、DI グラフ側からも見えるよう api にする
            api(libs.ktor.client.core)
            api(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        // appleMain = iOS + macOS
        appleMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}
