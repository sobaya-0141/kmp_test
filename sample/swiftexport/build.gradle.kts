// Swift export の検証用コード (Basics.kt など) と、ビルド時間計測用のダミー API。
// アプリ本体 (Pokédex) とは無関係。:shared が api で取り込んで、Swift には SwiftExportSample モジュールとして公開する。
plugins {
    id("kmptest.kmp.library")
}

val benchSize = providers.gradleProperty("kmptest.benchSize").map { it.toInt() }.getOrElse(0)
apply(from = rootProject.file("bench/bench-sources.gradle.kts"))

kotlin {
    android {
        namespace = "com.example.kmptest.sample.swiftexport"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    // 検証用のコードは「Swift からどう見えるか」を試すためにわざと public だらけなので、explicitApi は切る
    explicitApi = null

    sourceSets {
        if (benchSize > 0) {
            // bench/bench-sources.gradle.kts が生成したダミー API (bench/measure.sh 用)
            commonMain { kotlin.srcDir(tasks.named("generateBenchSources")) }
        }
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
    }
}
