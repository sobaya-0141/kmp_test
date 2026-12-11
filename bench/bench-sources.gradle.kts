// ビルド時間計測用のダミー API 生成 (shared/build.gradle.kts から apply される)。
//
//   ./gradlew ... -Pkmptest.benchSize=300
//     → shared/build/generated/bench/kotlin/com/example/kmptest/bench/Bench1.kt 〜 Bench300.kt
//
// 1 ファイルあたりに、SKIE / Swift export が特に手間をかける要素をひと通り入れている:
//   data class / enum / sealed interface (3 ケース) / StateFlow / Flow / suspend / デフォルト引数
// アプリが大きくなったときにビルド時間がどう伸びるかを、ファイル数を変えて確かめるためのもの。

val benchSize = providers.gradleProperty("kmptest.benchSize").map { it.toInt() }.getOrElse(0)

val benchTemplate = """
package com.example.kmptest.bench

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

data class BenchModel__N__(val id: Int, val name: String, val tags: List<String>)

enum class BenchKind__N__ { ALPHA, BETA, GAMMA }

sealed interface BenchState__N__ {
    data object Loading : BenchState__N__
    data class Loaded(val model: BenchModel__N__) : BenchState__N__
    data class Failed(val message: String) : BenchState__N__
}

class BenchRepository__N__ {
    private val _state = MutableStateFlow<BenchState__N__>(BenchState__N__.Loading)
    val state: StateFlow<BenchState__N__> = _state.asStateFlow()

    fun models(): Flow<BenchModel__N__> = flowOf(BenchModel__N__(__N__, "model__N__", listOf("a", "b")))

    suspend fun load(id: Int): BenchModel__N__ {
        delay(1)
        val model = BenchModel__N__(id, "model${'$'}id", emptyList())
        _state.value = BenchState__N__.Loaded(model)
        return model
    }

    fun describe(kind: BenchKind__N__, prefix: String = "bench"): String = "${'$'}prefix-${'$'}{kind.name}-__N__"
}
""".trimStart()

tasks.register("generateBenchSources") {
    val outDir = layout.buildDirectory.dir("generated/bench/kotlin")
    val size = benchSize
    val template = benchTemplate
    inputs.property("size", size)
    inputs.property("template", template)
    outputs.dir(outDir)
    doLast {
        val root = outDir.get().asFile
        root.deleteRecursively()
        val dir = root.resolve("com/example/kmptest/bench").apply { mkdirs() }
        for (i in 1..size) {
            dir.resolve("Bench$i.kt").writeText(template.replace("__N__", i.toString()))
        }
    }
}
