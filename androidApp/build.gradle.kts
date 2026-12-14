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
        // apksim での UI テスト・動作動画の録画 (scripts/apksim) で使う
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    // UI テスト (PR の動作動画もこのテストで操作して撮る)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
