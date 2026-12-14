// Kotlin で定義した API を Swift export 経由で呼ぶデモ。
// 凡例は sample/swiftexport/src/commonMain/kotlin/com/example/kmptest/Basics.kt の先頭を参照。
import Foundation
import KotlinRuntime          // KotlinBase (Kotlin の interface を Swift で実装するときの基底クラス)
import SwiftExportSample      // :sample:swiftexport (Basics.kt など)
import Shared                 // :shared (AppGraph / createAppGraph)
import PokemonListFeature     // :feature:pokemonlist
import PokemonDetailFeature   // :feature:pokemondetail

func section(_ title: String) { print("\n=== \(title) ===") }

// ── Basics ─────────────────────────────────────
section("Basics")
print(greet(name: "Kenji"))                    // [✅ SE / 旧SKIE] グローバル関数
print(add(a: 1, b: 2))                         // Int32
let swiftInt = 10
print(add(a: Int32(swiftInt), b: 5))           // Swift の Int は変換が必要
print(joinAll(items: "a", "b", "c"))           // vararg -> 可変長引数
print(parseOrNull(text: "42") as Any, parseOrNull(text: "x") as Any)  // Int32?

let counter = Counter(count: 0)
_ = counter.increment()
print("counter =", counter.current)

AppLogger.shared.log(message: "hello from Swift")   // object -> .shared

let user = User(id: 1, name: "Alice")
let renamed = user.copy(id: user.id, name: "Bob")   // copy は全引数必須
print(user, renamed, user.isEqual(renamed))   // equals() -> isEqual(_:)

print("hello".shout())                         // 拡張関数 -> Swift extension

// ── Enum / Sealed ─────────────────────────────
section("Enum / Sealed")
let color = favoriteColor()
switch color {                                 // [✅ SE / 旧SKIE] default 不要
case .RED: print("red")                        // [⚠️ SE] ケース名は Kotlin のまま
case .GREEN: print("green")
case .BLUE: print("blue", color.label())
}

for state in sampleStates() {
    switch state.sealedType() {                // [✅ SE / 旧SKIE] sealed -> 網羅 switch
    case .loading:
        print("Loading...")
    case let .success(s):
        print("Success:", s.value.items)       // ケースの中身は XXX_SealedType。実体は .value
    case let .failure(f):
        print("Failure:", f.value.message)
    }
}

// [⚠️ SE] ジェネリックな sealed class にも sealedType() はあるが、型引数は消える
let result = loadNumber(fail: false)
switch result.sealedType() {
case let .ok(o):
    print("Ok:", o.value.value as! Int32)      // value は (any _KotlinBridgeable)? なのでキャストが必要
case let .err(e):
    print("Err:", e.value.reason)
}

// ── Default arguments ─────────────────────────
section("Default arguments")
// [❌ SE → SKIE] デフォルト引数は効かない。Kotlin 側で用意したオーバーロードだけが使える
print(makeGreeting(name: "Kenji"))
print(makeGreeting(name: "Kenji", greeting: "Hi"))
print(makeGreeting(name: "Kenji", greeting: "Yo", times: 2))
let config = Config(baseUrl: "https://example.com")          // セカンダリコンストラクタ
print(config.timeoutSeconds)
print(choose(value: 2 as Int32), choose(value: "two"))

// ── Generics / Collections ────────────────────
section("Generics / Collections")
let box = boxedText()
print(box.value as! String)                    // [⚠️ SE] 型消去 -> キャスト
// print(lengthOf(value: "abcd"))              // [⚠️ SE] String は kotlin.CharSequence ではないのでコンパイルエラー
print(describeAnimal(animal: Animal()))        // 上限が Kotlin のクラスなら OK
let names: [String] = userNames()              // List -> [String]
let s: [String: Int32] = scores()              // Map -> Dictionary
print(names, s, sumAll(values: [1, 2, 3]))
for i in oneToFive() { print(i, terminator: " ") }   // IntRange -> ClosedRange<Int32>
print()

// ── Interface / Inheritance / value class / Exceptions ─
section("Interop misc")
final class SwiftGreeter: KotlinBase, Greeter {      // [✅ SE] Swift で Kotlin の interface を実装
    func greet(name: String) -> String { "こんにちは \(name) (from Swift)" }
}
print(useGreeter(greeter: SwiftGreeter(), name: "Kenji"))

final class LoudAnimal: Animal {                     // [✅ SE] Kotlin の open class を継承
    override func sound() -> String { "WOOF!" }
}
print(LoudAnimal().describe())                       // Kotlin 側から Swift の override が呼ばれる

let mail = email(value: "kotlin@jetbrains.com")      // value class -> ラッパー
print(mail.domain)

do {
    _ = try validateAge(age: -1)
} catch let e as ValidationException {               // @Throws の型で catch
    print("ValidationException:", e.message ?? "")
} catch {
    print("other:", error)
}

// ── Coroutines ────────────────────────────────
section("Coroutines")
let fetched = try await fetchUser(id: 7)             // [✅ SE / 旧SKIE] suspend -> async throws
print(fetched)

do {
    _ = try await fetchOrFail(fail: true)
} catch {
    print("caught:", error)
}

let retried = try await retry(times: 3) { "done in suspend lambda" }  // suspend ラムダ
print(retried)

for try await w in words().asAsyncSequence() {       // [✅ SE / 旧SKIE] Flow -> AsyncSequence
    print("word:", w)
}

// キャンセル: Swift の Task を cancel すると Kotlin の Flow もキャンセルされる
let tickTask = Task {
    for try await t in ticks(intervalMillis: 200).asAsyncSequence() {
        print("tick", t)
    }
}
try await Task.sleep(for: .milliseconds(700))
tickTask.cancel()
_ = await tickTask.result
try await Task.sleep(for: .milliseconds(100))        // Kotlin 側の finally を待つ (⚠️ Swift は待ってくれない)

// StateFlow: .value が型付きで読める / MutableStateFlow は書ける
let vm = CounterViewModel()
vm.increment()
vm.increment()
print("count.value =", vm.count.value)               // [✅ SE / 旧SKIE] Int32 として読める
vm.input.value = "typed from Swift"                  // Swift -> Kotlin へ値を流す
print("input.value =", vm.input.value)
vm.clear()

// ── Pokédex (Ktor + Room + Metro) ─────────────
section("Pokédex (Ktor + Room + Metro)")
let appGraph = createAppGraph()                      // appleMain の入口。中で Metro の DI グラフを組み立てる

// 一覧: Room のキャッシュ → PokeAPI で最新化、の流れを ViewModel の StateFlow で受け取る
let listVM = appGraph.pokemonListViewModel()
listLoop: for try await state in listVM.state.asAsyncSequence() {
    switch state.sealedType() {
    case .loading:
        print("list: loading...")
    case let .content(c):
        let names = c.value.pokemons.prefix(5).map { "No.\($0.id) \($0.name)" }
        print("list: \(c.value.pokemons.count) 件 (refreshing=\(c.value.isRefreshing))", names)
        if !c.value.isRefreshing { break listLoop }    // 最新化が終わったら抜ける (= Kotlin 側の collect もキャンセル)
    case let .failure(f):
        print("list failure:", f.value.message)
        break listLoop
    }
}
listVM.close()

// 詳細: ViewModel を作ると読み込みが始まる (2 回目以降は Room のキャッシュから返る)
let detailVM = appGraph.pokemonDetailViewModel(pokemonId: 25)
detailLoop: for try await state in detailVM.state.asAsyncSequence() {
    switch state.sealedType() {
    case .loading:
        print("detail: loading...")
    case let .content(c):
        let d = c.value.detail
        print("detail:", d.name, d.types, "\(d.heightCm)cm", "\(d.weightKg)kg")
        if !c.value.isRefreshing { break detailLoop }
    case let .failure(f):
        print("detail failure:", f.value.message)
        break detailLoop
    }
}
detailVM.close()

print("\nDone.")
