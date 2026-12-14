plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.example.kmptest.feature.pokemondetail"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            // UiState に出てくるもの (UI から見える)
            api(projects.core.model)
            api(libs.kotlinx.coroutines.core)
            // ViewModel が呼ぶ UseCase。Repository や通信・DB はここからは見えない
            implementation(projects.domain.pokemon)
        }
    }
}
