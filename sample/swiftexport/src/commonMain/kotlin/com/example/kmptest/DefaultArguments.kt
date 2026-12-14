package com.example.kmptest

// [❌ SE → SKIE] デフォルト引数
//   Swift export はデフォルト値を Swift に持っていかないので、Swift からは「全引数必須」。
//     Swift: makeGreeting(name: "Kenji", greeting: "Hello", times: 1)   // OK
//            makeGreeting(name: "Kenji")                               // コンパイルエラー
//   SKIE は DefaultArgumentInterop を有効にすると、省略可能な組み合わせのオーバーロードを
//   自動生成してくれる (※ SKIE 側でもデフォルトは無効で、明示的にオンにする機能)。
//
//   ※ @JvmOverloads は JVM 専用なので Kotlin/Native では効かない。
fun makeGreeting(name: String, greeting: String = "Hello", times: Int = 1): String =
    List(times) { "$greeting, $name!" }.joinToString(" ")

// ↓ Swift export での回避策: Swift に見せたい呼び出し形をオーバーロードで明示する
fun makeGreeting(name: String): String = makeGreeting(name, "Hello", 1)
fun makeGreeting(name: String, greeting: String): String = makeGreeting(name, greeting, 1)

// [❌ SE → SKIE] コンストラクタのデフォルト引数も同じ。
//   Swift: Config(baseUrl: "https://...", timeoutSeconds: 30, debug: false)  // 全部書く必要がある
//   回避策はセカンダリコンストラクタ。
class Config(
    val baseUrl: String,
    val timeoutSeconds: Int = 30,
    val debug: Boolean = false,
) {
    // Swift export 用の回避策
    constructor(baseUrl: String) : this(baseUrl, 30, false)
}

// [⚠️ SE] オーバーロードでリテラルの型が曖昧になったら Swift 側でキャストが必要
//   Swift: choose(value: 2 as Int32) / choose(value: "x")
fun choose(value: Int): String = "Int: $value"
fun choose(value: String): String = "String: $value"
