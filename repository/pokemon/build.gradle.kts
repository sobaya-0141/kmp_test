plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.example.kmptest.repository.pokemon"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            // PokemonRepository の戻り値に出てくるもの
            api(projects.core.model)
            api(libs.kotlinx.coroutines.core)
            // 実装でだけ使うもの (上の層からは見えない)
            implementation(projects.core.network)
            implementation(projects.core.database)
        }
    }
}
