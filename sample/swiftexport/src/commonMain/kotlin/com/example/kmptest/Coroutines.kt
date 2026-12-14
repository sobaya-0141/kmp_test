package com.example.kmptest

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────
// suspend 関数
// ─────────────────────────────────────────────

// [✅ SE / 旧SKIE] suspend fun -> Swift の async throws
//   Swift: let user = try await fetchUser(id: 1)
//   ObjC export だとコールバック版 (completionHandler) しか無く、
//   しかもメインスレッドからしか呼べなかった。SKIE はこれを本物の async にしていた。
//
// [⚠️ SE] 呼ばれた Kotlin 側は Dispatchers.Default で動く。
//   UI 更新は Swift 側で @MainActor に戻す / Kotlin 側で withContext を使う。
suspend fun fetchUser(id: Long): User {
    delay(300)
    return User(id, "User #$id")
}

// [✅ SE] suspend 関数の例外は Swift の throw になる。
//   @Throws を付けた例外型は `catch let e as MyException` で型付きで受けられる (Exceptions.kt 参照)
@Throws(IllegalStateException::class)
suspend fun fetchOrFail(fail: Boolean): String {
    delay(100)
    if (fail) throw IllegalStateException("fetch failed")
    return "ok"
}

// [✅ SE] suspend なラムダ型も async クロージャになる
//   Swift: let r = try await retry(times: 3) { try await something() }
suspend fun retry(times: Int, block: suspend () -> String): String {
    var last: Throwable? = null
    repeat(times) {
        try { return block() } catch (e: Throwable) { last = e }
    }
    throw last ?: IllegalStateException("no attempt")
}

// ─────────────────────────────────────────────
// Flow
// ─────────────────────────────────────────────

// [✅ SE / 旧SKIE] Flow<T> -> AsyncSequence (型引数 String は保持される)
//   Swift:
//     for try await s in words().asAsyncSequence() { print(s) }
//   ObjC export では Flow をそのまま Swift で回せず、SKIE か KMP-NativeCoroutines が必須だった。
fun words(): Flow<String> = flowOf("hello", "from", "kotlin", "flow")

// [✅ SE / 旧SKIE] キャンセル: Swift の Task.cancel() で Kotlin のコルーチンもキャンセルされる
//   Swift 側には CancellationError として届く。
// [⚠️ SE] ただし Swift は Kotlin の Job の終了を待たないので、
//   Task が終わった後も Kotlin の finally がまだ走っている可能性がある。
fun ticks(intervalMillis: Long): Flow<Int> = flow {
    var i = 0
    try {
        while (true) {
            emit(i++)
            delay(intervalMillis)
        }
    } finally {
        AppLogger.log("ticks() cancelled at $i")
    }
}

// [❌ 両方] Swift の AsyncSequence から Kotlin の Flow を直接作ることはできない。
//   Swift から Kotlin に「流れ」を渡したいなら、Kotlin 側に MutableStateFlow / MutableSharedFlow や
//   ビルダー関数を用意して Swift から値を流し込む (下の CounterViewModel.input のように)。

// ─────────────────────────────────────────────
// StateFlow / MutableStateFlow + ViewModel 的なクラス
// ─────────────────────────────────────────────

// [✅ SE / 旧SKIE] StateFlow<T> -> KotlinTypedStateFlow<T>。`.value` が型付きで読める。
//   MutableStateFlow<T> は Swift から `.value = ...` で書き込みもできる。
//   ObjC export だと value は Any? (id) になって毎回キャストが必要。SKIE は型付きにしていた。
class CounterViewModel {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var autoJob: Job? = null

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    // Swift から直接書き込める入力 (Swift -> Kotlin に値を流す例)
    val input: MutableStateFlow<String> = MutableStateFlow("")

    fun increment() { _count.value += 1 }

    fun startAutoIncrement() {
        if (autoJob != null) return
        autoJob = scope.launch {
            while (true) {
                delay(1000)
                _count.value += 1
            }
        }
    }

    fun stopAutoIncrement() {
        autoJob?.cancel()
        autoJob = null
    }

    fun clear() = scope.cancel()
}

// [❌ SE → SKIE] SwiftUI から StateFlow を直接「観測」するヘルパー
//   SKIE には SwiftUI 用の `Observing(viewModel.count) { count in ... }` ビューや
//   `.collect(flow:into:)` モディファイアが付属している。
//   Swift export にはこれが無いので、AsyncSequence を .task で回す小さなラッパーを自分で書く
//   → iosApp/KmpTestApp/FlowObserver.swift を参照。
