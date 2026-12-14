plugins {
    alias(libs.plugins.androidApplication)
    // AGP 9 は Kotlin を内蔵しているので org.jetbrains.kotlin.android は付けない
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.example.kmptest.android"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.kmptest.android"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // DI グラフ (AppGraph) と Swift export デモ (:sample:swiftexport は :shared の api なので一緒に見える)
    implementation(projects.shared)
    // 画面が使う ViewModel / UiState / モデル。UseCase や Repository のモジュールには依存しない
    implementation(projects.feature.pokemonlist)
    implementation(projects.feature.pokemondetail)
    implementation(projects.core.model)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // ポケモンの画像表示 (iOS は SwiftUI 標準の AsyncImage を使う)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
}
