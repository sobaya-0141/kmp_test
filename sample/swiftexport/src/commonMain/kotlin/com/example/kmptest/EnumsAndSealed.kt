package com.example.kmptest

// ─────────────────────────────────────────────
// enum class
// ─────────────────────────────────────────────

// [✅ SE / 旧SKIE] enum class -> 本物の Swift enum (Kotlin 2.3.0〜)
//   Swift:
//     switch color {
//     case .RED: ...
//     case .GREEN: ...
//     case .BLUE: ...
//     }                 // default 不要 (網羅チェックが効く)
//
//   ObjC export だと enum はただのクラスになり、switch に default が必須だった。
//   SKIE はこれを Swift enum に変換していた。
//
// [⚠️ SE] ケース名は Kotlin のまま (.RED)。
//   SKIE はケース名を lowerCamel (.red) に変換するので、SKIE から移行すると呼び出し側が壊れる。
//   Swift っぽい名前にしたいなら Kotlin 側で Red / Green / Blue と名付けるしかない。
enum class Color(val hex: String) {
    RED("#FF0000"),
    GREEN("#00FF00"),
    BLUE("#0000FF");

    // [✅ SE] enum のプロパティ・メソッドは Swift enum のメンバーになる
    fun label(): String = "$name($hex)"
}

fun favoriteColor(): Color = Color.BLUE

// ─────────────────────────────────────────────
// sealed class / sealed interface
// ─────────────────────────────────────────────

// [✅ SE / 旧SKIE] sealed 階層 -> sealedType() で Swift enum に変換して網羅 switch (Kotlin 2.4.20〜)
//   Swift:
//     switch state.sealedType() {
//     case .loading:            ...
//     case let .success(s):     s.value.items     // s は Success_SealedType。実体は .value
//     case let .failure(f):     f.value.message
//     }
//   サブクラスを足すと Swift 側でコンパイラ警告が出るので default が要らない。
//
//   SKIE だと同じことを onEnum(of: state) で書いていた。
sealed interface UiState {
    object Loading : UiState
    data class Success(val items: List<String>) : UiState
    data class Failure(val message: String) : UiState
}

fun sampleStates(): List<UiState> = listOf(
    UiState.Loading,
    UiState.Success(listOf("apple", "banana")),
    UiState.Failure("network error"),
)

// [⚠️ SE] ジェネリックな sealed class でも sealedType() は生成される (Kotlin 2.5.0 の生成コードで確認済み)。
//   ただし型引数は消えるので、Ok の value は (any _KotlinBridgeable)? になりキャストが必要。
//     Swift:
//       switch loadNumber(fail: false).sealedType() {
//       case let .ok(o):  o.value.value as! Int32
//       case let .err(e): e.value.reason
//       }
//   ※ 公式の移行ガイドでは「ジェネリックな sealed *interface* には sealedType() が無い」とされている。
//     interface 版を足して確かめてみるのも面白いです。
sealed class LoadResult<out T> {
    data class Ok<T>(val value: T) : LoadResult<T>()
    data class Err(val reason: String) : LoadResult<Nothing>()
}

fun loadNumber(fail: Boolean): LoadResult<Int> =
    if (fail) LoadResult.Err("failed") else LoadResult.Ok(42)
