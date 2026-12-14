import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * 全 KMP ライブラリモジュール共通の設定。
 *   plugins { id("kmptest.kmp.library") }
 *
 * - Kotlin Multiplatform + AGP の KMP 用 Android ライブラリプラグインを適用
 * - Apple ターゲット (iosArm64 / iosSimulatorArm64 / macosArm64) を追加
 *     -Pkmptest.bench=true のときは iosSimulatorArm64 だけ (ビルド時間計測用、bench/measure.sh)
 * - explicitApi(): public / internal の書き忘れをコンパイルエラーにする
 *     Swift export は public な宣言をすべて Swift に変換するので、うっかり公開を防ぐ
 *
 * Android ターゲット (namespace など) はモジュールごとに `kotlin { android { ... } }` で設定する。
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")

            val benchMode = providers.gradleProperty("kmptest.bench").map { it.toBoolean() }.getOrElse(false)

            extensions.configure<KotlinMultiplatformExtension> {
                iosSimulatorArm64()
                if (!benchMode) {
                    iosArm64()
                    // macOS ターゲットがあると、Xcode プロジェクト無しで `swift run` で動作確認できる (swift-demo/)
                    macosArm64()
                }

                explicitApi()

                compilerOptions {
                    // Room の `expect object ...Constructor` などの expect/actual クラスを警告なしで使う
                    freeCompilerArgs.add("-Xexpect-actual-classes")
                }
            }
        }
    }
}
