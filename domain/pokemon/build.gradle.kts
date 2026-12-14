plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.example.kmptest.domain.pokemon"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.kotlinx.coroutines.core)
            // implementation にしておくと、feature モジュール (ViewModel) から Repository が見えない
            // = 「ViewModel は必ず UseCase を通す」をコンパイラが守ってくれる
            implementation(projects.repository.pokemon)
        }
    }
}
