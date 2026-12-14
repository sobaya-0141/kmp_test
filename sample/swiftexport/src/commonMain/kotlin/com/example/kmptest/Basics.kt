package com.example.kmptest

/*
 * ===== コメントの凡例 (全ファイル共通) =====
 *  [✅ SE]           Swift export だけでできる。SKIE 不要
 *  [✅ SE / 旧SKIE]  ObjC export 時代は SKIE が必要だったが、Swift export なら標準でできる
 *  [⚠️ SE]           Swift export でできるが制約あり
 *  [❌ SE → SKIE]    Swift export ではできない。ObjC export + SKIE ならできる  ← 「SKIE が必要」なもの
 *  [❌ SE → ObjC]    Swift export ではできないが、素の ObjC export (SKIE 無し) でもできる
 *  [❌ 両方]         どちらの方式でもできない
 *
 *  ※ SKIE と Swift export は同時に使えない (SKIE は ObjC export 専用のプラグイン)。
 *    なので「SKIE が必要」= 「Swift export をやめて ObjC export + SKIE に戻る必要がある」という意味。
 */

// [✅ SE / 旧SKIE] トップレベル関数がそのまま Swift のグローバル関数になる
//   Swift: greet(name: "Kenji")
//   ObjC export だと BasicsKt.greet(name:) になる。SKIE はこれをグローバル関数に直していた。
fun greet(name: String): String = "Hello, $name from Kotlin!"

// [✅ SE] Int は Swift の Int32、Long は Int64 になる (Swift の Int ではない点に注意)
//   Swift: add(a: 1, b: 2)            // リテラルならそのまま渡せる
//          add(a: Int32(x), b: 2)      // Swift の Int 変数は変換が必要
fun add(a: Int, b: Int): Int = a + b

// [✅ SE / 旧SKIE] vararg -> Swift の可変長引数 (Kotlin 2.3.0〜)
//   Swift: joinAll(items: "a", "b", "c")
//   ObjC export だと KotlinArray を渡す必要があった
fun joinAll(vararg items: String): String = items.joinToString(", ")

// [✅ SE] nullable はそのまま Swift の Optional (ボクシング無し: Int? -> Int32?)
//   ObjC export だと Int? は KotlinInt? (NSNumber のサブクラス) になっていた
fun parseOrNull(text: String): Int? = text.toIntOrNull()

// [✅ SE] class -> Swift class / コンストラクタ -> init
class Counter(private var count: Int) {
    fun increment(): Int = ++count
    val current: Int get() = count
}

// [✅ SE] object -> `shared` プロパティを持つ Swift class
//   Swift: AppLogger.shared.log(message: "hi")
object AppLogger {
    private val lines = mutableListOf<String>()
    fun log(message: String) {
        lines += message
        println("[Kotlin] $message")
    }
    fun history(): List<String> = lines.toList()
}

// [⚠️ SE] data class -> Swift class
//   - toString() -> description, equals() -> == / isEqual(_:), hashCode() -> hash
//   - copy() は使えるが「全引数必須」(デフォルト引数が効かないため。DefaultArguments.kt 参照)
//   - component1() などの分割宣言用関数はエクスポートされない
//   Swift: let u2 = user.copy(id: user.id, name: "New")
data class User(val id: Long, val name: String)

// [✅ SE] typealias -> Swift typealias
typealias UserId = Long

fun findUserName(id: UserId): String = "user-$id"

// [✅ SE] ルートパッケージ (rootPackage で畳んだパッケージ) の拡張関数 -> Swift extension
//   Swift: "hello".shout()
//   ※ 別パッケージの拡張は static 関数 (receiver が第1引数) になる
//   ObjC export だと BasicsKt.shout(receiver) だった
fun String.shout(): String = uppercase() + "!"

// [⚠️ SE] プロパティ名 description / debugDescription / hash / hashValue は
//   NSObject と衝突するため「警告なしで」エクスポートから落ちる。
//   Swift で item.description と書くと NSObject 側 (= toString()) が呼ばれてしまう。
class Product(val name: String, val description: String) // ← description は Swift から見えない!
