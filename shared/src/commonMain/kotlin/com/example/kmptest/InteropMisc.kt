package com.example.kmptest

import kotlin.jvm.JvmInline

// ─────────────────────────────────────────────
// interface / 継承 (Swift から Kotlin の型を実装する)
// ─────────────────────────────────────────────

// [✅ SE] interface -> Swift protocol。Swift 側で実装して Kotlin に渡せる (Kotlin 2.4.20〜)
//   Swift:
//     final class SwiftGreeter: KotlinBase, Greeter {
//         func greet(name: String) -> String { "こんにちは \(name) (from Swift)" }
//     }
//     useGreeter(greeter: SwiftGreeter(), name: "Kenji")
//
// [❌ 両方] Swift の struct / enum は Kotlin の interface に準拠できない。
//   必ず KotlinBase を継承した class で実装する (ObjC export でも NSObject 継承の class が必要だった)。
interface Greeter {
    fun greet(name: String): String
}

fun useGreeter(greeter: Greeter, name: String): String = "Kotlin got: " + greeter.greet(name)

// [✅ SE] open / abstract class は Swift でサブクラス化してオーバーライドできる
//   Swift:
//     final class LoudAnimal: Animal {
//         override func sound() -> String { "WOOF!" }
//     }
// [⚠️ SE] open でないメンバーを override すると実行時エラー、abstract メンバーの実装漏れも実行時エラー
//   (コンパイルは通ってしまう)。internal / protected メンバーは Swift のサブクラスからも見えない。
open class Animal {
    open fun sound(): String = "..."
    fun describe(): String = "This animal says ${sound()}"
}

// ─────────────────────────────────────────────
// value class
// ─────────────────────────────────────────────

// [✅ SE / 新規] value class はラッパークラスとして出る (型安全が保たれる)
//   Swift: let mail = email(value: "kotlin@jetbrains.com"); mail.domain
//   ObjC export では中身の String に消去されていたので、Swift 側で取り違えが起き得た。
@JvmInline
value class Email(val value: String) {
    val domain: String get() = value.substringAfter("@")
}

fun email(value: String): Email = Email(value)

// ─────────────────────────────────────────────
// 例外
// ─────────────────────────────────────────────

class ValidationException(message: String) : Exception(message)

// [✅ SE] @Throws を付けた関数だけが Swift の throws になる
//   Swift:
//     do { try validateAge(age: -1) }
//     catch let e as ValidationException { print(e.message ?? "") }
//     catch { print(error) }
// [⚠️ 両方] @Throws に無い例外が飛ぶとプロセスごとクラッシュする (ObjC export / SKIE でも同じ)
@Throws(ValidationException::class)
fun validateAge(age: Int): Int {
    if (age < 0) throw ValidationException("age must be >= 0 but was $age")
    return age
}

// ─────────────────────────────────────────────
// Swift コードの同梱
// ─────────────────────────────────────────────

// [❌ SE → SKIE] SKIE には「Swift コードの同梱 (Swift code bundling)」機能があり、
//   src/iosMain/swift/ に置いた .swift ファイルを Kotlin のフレームワークに一緒に入れて配布できた
//   (Kotlin の型に Swift の extension を生やして配る、など)。
//   Swift export にはこの仕組みが無いので、そういう Swift コードはアプリ側 or 別の Swift Package に置く。
//   このプロジェクトでは iosApp/KmpTestApp/FlowObserver.swift がその例。
