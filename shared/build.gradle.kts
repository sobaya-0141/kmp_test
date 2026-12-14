import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.swiftexport.ExperimentalSwiftExportDsl

/*
 * :shared = アプリの「組み立て役」
 *   - Metro の DI グラフ (全モジュールの部品をここで組み立てる)
 *   - Android / iOS の UI に渡す入口 (AppGraph)
 *   - iOS 向けの書き出し (Swift export)
 *
 * UI から見えるのは AppGraph が返す ViewModel と UiState (+ モデル) だけ。
 * UseCase / Repository / Ktor / Room は implementation で取り込んでいるので、UI からも Swift からも見えない。
 */
plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.metro)

    // ❌ SKIE はここに足せません (Swift export と SKIE は排他。比較用の objc-skie ブランチを参照)
}

// ── ビルド時間計測 (bench/measure.sh) 用。普段は何も指定しなくてよい ──
//   -Pkmptest.iosExport=swift|objc  iOS 向けの書き出し方式 (既定: swift = Swift export)
val iosExport = providers.gradleProperty("kmptest.iosExport").getOrElse("swift")
require(iosExport == "swift" || iosExport == "objc") { "kmptest.iosExport must be swift or objc but was $iosExport" }

kotlin {
    android {
        namespace = "com.example.kmptest.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            // UI に渡すもの (AppGraph の戻り値に出てくる)
            implementation(projects.feature.pokemonlist)
            implementation(projects.feature.pokemondetail)
            // DI グラフの組み立てにだけ使うもの
            implementation(projects.domain.pokemon)
            implementation(projects.repository.pokemon)
            implementation(projects.core.network)
            implementation(projects.core.database)

            // Swift export の検証用コード。api = 公開 API を丸ごと Swift に出す
            api(projects.sample.swiftexport)
        }
    }

    // 比較用: ObjC export (従来の .framework)
    //   ./gradlew :shared:linkDebugFrameworkIosSimulatorArm64 -Pkmptest.iosExport=objc
    if (iosExport == "objc") {
        targets.withType<KotlinNativeTarget>().configureEach {
            binaries.framework {
                baseName = "Shared"
                isStatic = true
                export(projects.sample.swiftexport)
            }
        }
    }

    if (iosExport == "swift") export {
        @OptIn(ExperimentalSwiftExportDsl::class)
        swift {
            // Swift 側の `import Shared` (AppGraph / createAppGraph が入る)
            moduleName = "Shared"
            rootPackage = "com.example.kmptest"

            // ./gradlew :shared:exportDebugSwiftPackage → shared/SwiftPackage/Debug
            swiftPackageIntegration {
                outputDirectory = layout.projectDirectory.dir("SwiftPackage")

                // Gradle のモジュールは Swift でもそれぞれ別のモジュールになる。名前とパッケージの畳み方をここで決める
                //   Swift: import PokemonListFeature
                // [⚠️ SE] Kotlin 2.5.0 では、rootPackage が効くのは api で依存しているモジュール (SwiftExportSample) だけだった。
                //   implementation のモジュール (feature / core:model) は moduleName だけ効き、型は
                //   ExportedKotlinPackages.com.example.kmptest.feature.pokemonlist.PokemonListViewModel のような長い名前になる。
                //   → iOS アプリ側の iosApp/KmpTestApp/KotlinTypes.swift で typealias して短い名前で使っている
                configure(projects.feature.pokemonlist) {
                    moduleName = "PokemonListFeature"
                    rootPackage = "com.example.kmptest.feature.pokemonlist"
                }
                configure(projects.feature.pokemondetail) {
                    moduleName = "PokemonDetailFeature"
                    rootPackage = "com.example.kmptest.feature.pokemondetail"
                }
                configure(projects.core.model) {
                    moduleName = "PokemonModel"
                    rootPackage = "com.example.kmptest.core.model"
                }
                configure(projects.sample.swiftexport) {
                    moduleName = "SwiftExportSample"
                    rootPackage = "com.example.kmptest"
                }
            }
        }
    }
}
