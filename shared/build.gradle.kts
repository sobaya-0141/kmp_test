import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

// ===== objc-skie ブランチ版 (比較用) =====
// main ブランチとの違い:
//   - Kotlin 2.4.21 (SKIE 0.10.16 が Kotlin 2.5.0 に未対応のため)
//   - Swift export (export { swift { } }) を使わず、ObjC export の Shared.framework を作る
//   - SKIE を適用する (-Pkmptest.skie=false で外せる → 「SKIE そのもの」のコストを切り分けられる)
// Kotlin のソースコードとモジュール構成は main と同じ。

plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.metro)
}

// ── スイッチ ──
//   -Pkmptest.skie=true|false   SKIE を使うか (既定: true)
val useSkie = providers.gradleProperty("kmptest.skie").map { it.toBoolean() }.getOrElse(true)
if (useSkie) {
    // SKIE は ObjC export の .framework のリンク時に Swift のラッパーを生成・コンパイルして埋め込む
    apply(plugin = "co.touchlab.skie")
}

kotlin {
    android {
        namespace = "com.example.kmptest.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            // ObjC export で Swift にきれいな名前で出すには export() が必要で、export() するものは api にする必要がある
            api(projects.feature.pokemonlist)
            api(projects.feature.pokemondetail)
            api(projects.core.model)
            api(projects.sample.swiftexport)
            // DI グラフの組み立てにだけ使うもの
            implementation(projects.domain.pokemon)
            implementation(projects.repository.pokemon)
            implementation(projects.core.network)
            implementation(projects.core.database)
        }
    }

    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            // Swift 側の `import Shared` (ObjC export はすべてのモジュールが 1 つの framework に入る)
            baseName = "Shared"
            isStatic = true
            export(projects.feature.pokemonlist)
            export(projects.feature.pokemondetail)
            export(projects.core.model)
            export(projects.sample.swiftexport)
        }
    }
}
