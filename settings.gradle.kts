pluginManagement {
    // 共通のビルド設定 (convention plugin)。各モジュールは plugins { id("kmptest.kmp.library") } で使う
    includeBuild("build-logic")
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

// implementation(projects.core.model) のように型安全にモジュールを参照する
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "kmp_test"

// 依存の向き: feature → domain → repository → core (逆向きの依存は作らない)
include(":core:model")             // ドメインモデル (Pokemon, PokemonDetail, PokemonError)
include(":core:network")           // Ktor クライアントと DTO
include(":core:database")          // Room (Entity / DAO / Database)
include(":repository:pokemon")     // PokemonRepository
include(":domain:pokemon")         // UseCase
include(":feature:pokemonlist")    // 一覧の ViewModel + UiState
include(":feature:pokemondetail")  // 詳細の ViewModel + UiState
include(":sample:swiftexport")     // Swift export の検証用コード (アプリ本体とは無関係)
include(":shared")                 // DI グラフ (Metro) と iOS への窓口 (Swift export)
include(":androidApp")
