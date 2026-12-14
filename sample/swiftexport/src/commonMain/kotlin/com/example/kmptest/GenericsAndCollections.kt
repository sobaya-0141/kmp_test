package com.example.kmptest

// ─────────────────────────────────────────────
// ジェネリクス
// ─────────────────────────────────────────────

// [⚠️ SE] ジェネリクスは型消去される。T は Swift では (any _KotlinBridgeable)? になり、キャストが必要。
//   Swift:
//     let box = Box(value: "text")
//     let s = box.value as! String
//
// [❌ SE → ObjC] 素の ObjC export (SKIE 不要) ではクラスのジェネリクスが
//   ObjC lightweight generics として残るので Box<NSString> のように型付きで扱えた。
//   ※ これは SKIE の機能ではなく ObjC export 自体の機能。Swift export の方が後退している点。
class Box<T>(val value: T) {
    fun <R> map(transform: (T) -> R): Box<R> = Box(transform(value))
}

fun boxedText(): Box<String> = Box("boxed!")

// [⚠️ SE] 上限付きの T は上限の型で出る (T : CharSequence -> Swift では kotlin.CharSequence 型)。
//   ただし Swift の String は kotlin.CharSequence に準拠しないので、Swift からは実質呼べない
//   (実際に `lengthOf(value: "abcd")` はコンパイルエラーになった)。
fun <T : CharSequence> lengthOf(value: T): Int = value.length

// [✅ SE] 上限が自前の Kotlin クラスなら Swift からも普通に呼べる
//   Swift: describeAnimal(animal: Animal())
fun <T : Animal> describeAnimal(animal: T): String = animal.describe()

// [❌ SE] F-bounded (T : Comparable<T>) なジェネリック関数。
//   ドキュメント上は「エクスポートされないだけ」だが、Kotlin 2.5.0 では Swift export が
//   StackOverflowError (UpperBoundTypeProjectionRenderer の無限再帰) でエクスポート全体ごと失敗した。
//   public にするだけで iOS ビルドが壊れるので、Swift に見せない (internal にする / 別モジュールに置く) こと。
//   ObjC export (+SKIE) ではこの関数は単に id 型で出るだけで、ビルドは壊れない。
// fun <T : Comparable<T>> maxOf2(a: T, b: T): T = if (a >= b) a else b
internal fun <T : Comparable<T>> maxOf2(a: T, b: T): T = if (a >= b) a else b

// [❌ SE → ObjC] 具体的な型引数を持つジェネリック型を「引数」に取る関数はエクスポートされない
//   (戻り値なら OK)。Swift からは unboxLength が見えない。
fun unboxLength(box: Box<String>): Int = box.value.length

// [❌ 両方(別理由)] reified な inline 関数はそもそも Swift から呼べない (ObjC export でも不可)
inline fun <reified T> typeName(): String = T::class.simpleName ?: "?"

// ─────────────────────────────────────────────
// コレクション
// ─────────────────────────────────────────────

// [✅ SE] List / Set / Map -> Swift の [T] / Set<T> / [K: V]  (境界でコピーされる)
//   Swift: let names: [String] = userNames()
fun userNames(): List<String> = listOf("alice", "bob")
fun scores(): Map<String, Int> = mapOf("alice" to 90, "bob" to 75)
fun sumAll(values: List<Int>): Int = values.sum()

// [✅ SE / 新規] IntRange -> ClosedRange<Int32>
//   Swift: for i in oneToFive() { ... }
fun oneToFive(): IntRange = 1..5

// [❌ SE → ObjC] MutableList / MutableSet / MutableMap は Swift export 非対応。
//   素の ObjC export では NSMutableArray などとして渡せた (SKIE 不要)。
//   回避策: 読み取り専用 List を返し、変更は Kotlin 側の関数経由で行う。
//   ※ エクスポート全体を壊さないようコメントアウトしてある。外して挙動を確かめてみてください。
// fun mutableNames(): MutableList<String> = mutableListOf("x", "y")

// [⚠️ SE] Array<T> や IntArray は Swift で生成できない不透明型 (ExportedKotlinPackages.kotlin.Array) になる。
//   Swift に見せる API は List を使う方が扱いやすい。
fun primes(): IntArray = intArrayOf(2, 3, 5, 7)
