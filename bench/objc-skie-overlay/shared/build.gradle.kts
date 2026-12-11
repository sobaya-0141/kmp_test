// ===== objc-skie ブランチ版 (比較用) =====
// main ブランチとの違い:
//   - Kotlin 2.4.21 (SKIE 0.10.16 が Kotlin 2.5.0 に未対応のため)
//   - Swift export (export { swift { } }) を使わず、ObjC export の .framework を作る
//   - SKIE を適用する (-Pkmptest.skie=false で外せる → 「SKIE そのもの」のコストを切り分けられる)
// Kotlin のソースコードは main と同じ。

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    alias(libs.plugins.metro)
}

// ── スイッチ ──
//   -Pkmptest.skie=true|false   SKIE を使うか (既定: true)
//   -Pkmptest.bench=true        Apple ターゲットを iosSimulatorArm64 だけにする (計測用)
//   -Pkmptest.benchSize=N       ダミーの公開 API を N ファイル生成する (計測用)
val useSkie = providers.gradleProperty("kmptest.skie").map { it.toBoolean() }.getOrElse(true)
val benchMode = providers.gradleProperty("kmptest.bench").map { it.toBoolean() }.getOrElse(false)
val benchSize = providers.gradleProperty("kmptest.benchSize").map { it.toInt() }.getOrElse(0)
if (useSkie) {
    // SKIE は ObjC export の .framework のリンク時に Swift のラッパーを生成・コンパイルして埋め込む
    apply(plugin = "co.touchlab.skie")
}
apply(from = rootProject.file("bench/bench-sources.gradle.kts"))

kotlin {
    android {
        namespace = "com.example.kmptest.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    val appleTargets = if (benchMode) {
        listOf(iosSimulatorArm64())
    } else {
        listOf(iosArm64(), iosSimulatorArm64())
    }
    appleTargets.forEach { target ->
        target.binaries.framework {
            // Swift 側の `import Shared`
            baseName = "Shared"
            isStatic = true
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        if (benchSize > 0) {
            commonMain { kotlin.srcDir(tasks.named("generateBenchSources")) }
        }
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.androidx.room3.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        appleMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    listOf(
        "kspAndroid",
        "kspIosArm64",
        "kspIosSimulatorArm64",
    ).filter { configurations.findByName(it) != null }
        .forEach { add(it, libs.androidx.room3.compiler) }
}
