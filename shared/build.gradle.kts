import org.jetbrains.kotlin.gradle.swiftexport.ExperimentalSwiftExportDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    // AGP 9 の KMP 専用 Android ライブラリプラグイン (com.android.library は KMP と併用不可になった)
    alias(libs.plugins.androidMultiplatformLibrary)
    // PokeAPI の JSON を DTO に変換する
    alias(libs.plugins.kotlinSerialization)
    // Room のコード生成 (DAO / Database の実装) は KSP で行う
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    // Metro は KSP ではなく Kotlin コンパイラプラグインとして動く (runtime 依存も自動で追加される)
    alias(libs.plugins.metro)

    // ❌ SKIE はここに足せません。
    //    SKIE (co.touchlab.skie) は「Objective-C export (binaries.framework)」の出力に
    //    Swift ラッパーを被せるプラグインです。Swift export は ObjC ヘッダを作らないので
    //    両者は排他です。SKIE を試したい場合は export { swift {} } を消して
    //    binaries.framework { } + id("co.touchlab.skie") の構成にする必要があります。
}

// ── ビルド時間計測 (bench/measure.sh) 用のスイッチ。普段の開発では何も指定しなくてよい ──
//   -Pkmptest.iosExport=swift|objc  iOS 向けの書き出し方式 (既定: swift = Swift export)
//   -Pkmptest.bench=true            Apple ターゲットを iosSimulatorArm64 だけにする (計測を公平・短時間にするため)
//   -Pkmptest.benchSize=N           ダミーの公開 API を N ファイル生成して commonMain に足す (規模を大きくしたときの傾向を見る)
val iosExport = providers.gradleProperty("kmptest.iosExport").getOrElse("swift")
val benchMode = providers.gradleProperty("kmptest.bench").map { it.toBoolean() }.getOrElse(false)
val benchSize = providers.gradleProperty("kmptest.benchSize").map { it.toInt() }.getOrElse(0)
require(iosExport == "swift" || iosExport == "objc") { "kmptest.iosExport must be swift or objc but was $iosExport" }
apply(from = rootProject.file("bench/bench-sources.gradle.kts"))

kotlin {
    // Android ターゲット。Android 側は Kotlin 同士なので Swift export / SKIE は一切関係ない
    // (デフォルト引数・ジェネリクス・MutableList など、iOS で制限があるものも全部そのまま使える)
    android {
        namespace = "com.example.kmptest.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    val appleTargets = if (benchMode) {
        listOf(iosSimulatorArm64())
    } else {
        listOf(
            iosArm64(),
            iosSimulatorArm64(),
            // macOS ターゲットも入れておくと、Xcode プロジェクト無しで `swift run` で動作確認できる (swift-demo/)
            macosArm64(),
        )
    }

    // 比較用: ObjC export (従来の .framework)。SKIE を使う場合もこちらが土台になる
    //   ./gradlew :shared:linkDebugFrameworkIosSimulatorArm64 -Pkmptest.iosExport=objc
    if (iosExport == "objc") {
        appleTargets.forEach { target ->
            target.binaries.framework {
                baseName = "Shared"
                isStatic = true
            }
        }
    }

    compilerOptions {
        // Room の `expect object PokemonDatabaseConstructor` (expect/actual クラス) を警告なしで使うため
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    if (iosExport == "swift") export {
        @OptIn(ExperimentalSwiftExportDsl::class)
        swift {
            // Swift 側の `import Shared`
            moduleName = "Shared"
            // このパッケージを Swift 側ではトップレベルに畳む
            // (指定しないと ExportedKotlinPackages.com.example.kmptest.xxx のようなネストになる)
            // → Swift に見せたい型 (PokemonSdk など) はこのパッケージに置いている
            rootPackage = "com.example.kmptest"

            // ./gradlew :shared:exportDebugSwiftPackage
            //   -> shared/SwiftPackage/Debug にローカル Swift Package が生成される
            // iOS アプリ (iosApp/) と macOS CLI (swift-demo/) の両方がこれを参照する
            swiftPackageIntegration {
                outputDirectory = layout.projectDirectory.dir("SwiftPackage")
            }

            // Xcode の Run Script で ./gradlew :shared:embedSwiftExportForXcode を叩く
            // 「直接統合」を使いたい場合はこちらを有効化 (従来の embedAndSignAppleFrameworkForXcode の置き換え)
            // xcodeIntegration { }
        }
    }

    sourceSets {
        if (benchSize > 0) {
            // bench/bench-sources.gradle.kts が生成したダミー API
            commonMain { kotlin.srcDir(tasks.named("generateBenchSources")) }
        }
        commonMain.dependencies {
            // Flow -> AsyncSequence, suspend -> async は coroutines が依存にあれば Swift export が自動で対応
            // (ObjC export では SKIE か KMP-NativeCoroutines が必要だった部分)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.androidx.room3.runtime)
            // SQLite 本体を同梱するドライバ (Android / iOS / macOS で同じ SQLite が使える)
            implementation(libs.androidx.sqlite.bundled)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        // appleMain = iOS + macOS (デフォルトの階層テンプレートで自動的に作られる)
        appleMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

room3 {
    // DB スキーマの JSON をここに出力する (マイグレーションの差分確認に使う。git に入れる)
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Room のコンパイラはターゲットごとに KSP を走らせる必要がある
    // (計測モードでは Apple ターゲットを減らしているので、存在する構成にだけ足す)
    listOf(
        "kspAndroid",
        "kspIosArm64",
        "kspIosSimulatorArm64",
        "kspMacosArm64",
    ).filter { configurations.findByName(it) != null }
        .forEach { add(it, libs.androidx.room3.compiler) }
}
