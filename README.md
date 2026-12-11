# kmp_test — Kotlin 2.5 Swift export の検証プロジェクト

Kotlin 2.5.0 の Swift export (Beta, 新 DSL `kotlin { export { swift { } } }`) を使って、
Kotlin の API が Swift からどう見えるかと、**SKIE が無くてもできること・SKIE が無いとできないこと**を確かめるプロジェクトです。

## 大前提: SKIE と Swift export は同時に使えない

SKIE は「Objective-C export (`binaries.framework`)」の出力に Swift ラッパーを被せるプラグインです。
Swift export は ObjC ヘッダを作らないので、SKIE を一緒に入れることはできません。

なので比べるのは次の 2 つです。

| 方式 | 構成 |
|---|---|
| A. Swift export | `export { swift { } }` (このプロジェクト) |
| B. ObjC export + SKIE | `binaries.framework { }` + `id("co.touchlab.skie")` |

コード中の「SKIE が必要」は、**「A ではできないので B に戻る必要がある」**という意味です。

## コメントの凡例

| ラベル | 意味 |
|---|---|
| `[✅ SE]` | Swift export だけでできる |
| `[✅ SE / 旧SKIE]` | ObjC export 時代は SKIE が必要だったが、Swift export なら標準でできる |
| `[⚠️ SE]` | Swift export でできるが制約あり |
| `[❌ SE → SKIE]` | **Swift export ではできない。ObjC export + SKIE ならできる** |
| `[❌ SE → ObjC]` | Swift export ではできないが、素の ObjC export (SKIE 無し) でもできる |
| `[❌ 両方]` | どちらでもできない |

## 早見表

| 機能 | Swift export | ObjC export (素) | ObjC export + SKIE | ファイル |
|---|---|---|---|---|
| トップレベル関数をグローバル関数に | ✅ | ❌ `FileKt.f()` | ✅ | Basics.kt |
| enum → Swift enum (網羅 switch) | ✅ ケース名は `.RED` のまま | ❌ | ✅ `.red` に変換 | EnumsAndSealed.kt |
| sealed → 網羅 switch | ✅ `sealedType()` | ❌ | ✅ `onEnum(of:)` | EnumsAndSealed.kt |
| ジェネリックな sealed class の網羅 switch | ⚠️ `sealedType()` はあるが型引数は消える | ❌ | ✅ | EnumsAndSealed.kt |
| F-bounded ジェネリクス (`T : Comparable<T>`) を public に | ❌ エクスポート全体が StackOverflowError で失敗 (2.5.0) | ✅ | ✅ | GenericsAndCollections.kt |
| suspend → async | ✅ | ⚠️ コールバック版のみ | ✅ | Coroutines.kt |
| Flow → AsyncSequence | ✅ | ❌ | ✅ | Coroutines.kt |
| StateFlow の型付き `.value` | ✅ | ❌ `Any?` | ✅ | Coroutines.kt |
| Swift Task キャンセル → Kotlin キャンセル | ✅ | ❌ | ✅ | Coroutines.kt |
| SwiftUI 用 `Observing` / `.collect` | ❌ 自作 (FlowObserver.swift) | ❌ | ✅ | FlowObserver.swift |
| デフォルト引数 | ❌ オーバーロードを手書き | ❌ | ✅ (オプトイン) | DefaultArguments.kt |
| Swift コードの同梱 | ❌ アプリ側に置く | ❌ | ✅ | InteropMisc.kt |
| vararg → 可変長引数 | ✅ | ❌ KotlinArray | ❌ | Basics.kt |
| `Int?` をボクシング無しで | ✅ `Int32?` | ❌ `KotlinInt?` | ❌ | Basics.kt |
| value class を型として保持 | ✅ | ❌ 中身に消去 | ❌ | InteropMisc.kt |
| パッケージ名前空間 | ✅ | ❌ | ❌ | build.gradle.kts |
| クラスのジェネリクス | ⚠️ 型消去 | ✅ lightweight generics | ✅ | GenericsAndCollections.kt |
| MutableList など | ❌ | ✅ NSMutableArray | ✅ | GenericsAndCollections.kt |
| Swift から Kotlin の interface 実装 / open class 継承 | ✅ (KotlinBase 継承) | ✅ | ✅ | InteropMisc.kt |
| Swift struct を Kotlin interface に準拠 | ❌ | ❌ | ❌ | InteropMisc.kt |
| Swift から Kotlin の Flow を生成 | ❌ | ❌ | — | Coroutines.kt |

ざっくり言うと、**SKIE の主な機能 (sealed / enum / suspend / Flow) は Swift export が標準でカバー**しています。
SKIE が無いと困るのは **デフォルト引数・SwiftUI ヘルパー・Swift コード同梱** あたりです。
逆に Swift export のほうが不利なのは **ジェネリクスの型消去と Mutable コレクション** で、これは SKIE ではなく ObjC export 自体の強みです。

## Pokédex (実アプリ想定の構成)

[PokeAPI](https://pokeapi.co) を使った一覧・詳細の機能を、実際の開発に近い層構成で `shared` に入れています。

| 役割 | ライブラリ | 場所 (`shared/src/commonMain/kotlin/com/example/kmptest/`) | 公開範囲 |
|---|---|---|---|
| 入口 (ファサード) | — | `PokemonSdk.kt` (+ `androidMain` / `appleMain` の `createPokemonSdk`) | public |
| 画面の状態 | coroutines | `PokemonListViewModel.kt` / `PokemonModels.kt` | public |
| UseCase | — | `pokemon/domain/usecase/` | internal |
| Repository (interface) | — | `pokemon/domain/PokemonRepository.kt` | internal |
| Repository (実装) | — | `pokemon/data/repository/` | internal |
| 通信 | Ktor 3.6 | `pokemon/data/remote/` | internal |
| キャッシュ | Room 3 (KMP) | `pokemon/data/local/` | internal |
| DI | Metro 1.6 | `pokemon/di/` | internal |

データの流れはオフラインファーストです。画面には常に Room の内容を出し、PokeAPI からの取得は Room を更新するためだけに使います。
2 回目以降の起動や通信できないときは、キャッシュがそのまま表示されます。

### Swift export との付き合い方

- **Swift に見せる型はルートパッケージ (`com.example.kmptest`) に置く。** `rootPackage` で Swift のトップレベルに畳まれるのはこのパッケージだけ
- **DI / 通信 / DB は `internal` に閉じ込める。** Metro はコンパイラプラグインで `@Inject` クラスにファクトリなどを生成するので、public だと Swift export の変換対象になって失敗するリスクがある。Ktor や Room の型が公開 API に出ると、それらのライブラリまで変換対象が広がる
- **デフォルト引数は使えない** ので、Swift から呼ぶ `PokemonSdk.pokemonDetail` は 2 つのオーバーロードにしている (SKIE なら 1 つで済む)
- **SwiftUI から StateFlow を観測する仕組みは無い** ので、iOS は自作の `FlowObserver` で `state` を購読している (SKIE なら `Observing`)

## ビルド時間の比較 (Swift export vs ObjC export + SKIE)

```sh
bench/measure.sh                       # 既定: 規模 0 / 200 / 600、各 1 回 (30〜90 分ほど)
SIZES="0 300" RUNS=3 bench/measure.sh  # 規模や回数を変える
```

- 初回は `bench/setup-skie-branch.sh` が自動で動き、git リポジトリ化と比較用の `objc-skie` ブランチ作成
  (`bench/worktrees/objc-skie` に展開) を行う。詳しくはそのブランチの `BRANCH.md`
- SKIE 0.10.16 が Kotlin 2.5.0 に未対応のため、SKIE 構成だけ Kotlin 2.4.21。Kotlin のバージョン差と SKIE の差を
  切り分けられるよう、SKIE なしの ObjC export も 2.5.0 / 2.4.21 の両方で測る
- 「規模」は `bench/bench-sources.gradle.kts` が生成するダミーの公開 API のファイル数。アプリが大きくなったときの傾向を見る用
- 計測は `iosSimulatorArm64` の Debug のみ。Xcode 側は `bench/consumers/` の最小アプリ (Kotlin の取り込みコストだけを測る)
- 結果: `bench/results/summary.md` (表) / `results.csv` (生データ) / `logs/` (ビルドログ)

## Android について

`androidApp/` は同じ `shared` を Jetpack Compose から使うアプリです。
Android は Kotlin から Kotlin を呼ぶだけなので、**Swift export の制限も SKIE の有無も関係ありません**
(デフォルト引数・ジェネリックな sealed・型付きジェネリクスも全部そのまま使えます)。
`DemoScreen.kt` に iOS 側との違いをコメントしてあるので、`iosApp/ContentView.swift` と見比べてください。

## 要件

- Kotlin 2.5.0 以上 / Gradle 9.4.1 (wrapper) / AGP 9.2.1
- Ktor 3.6.2 / Room 3.0.3 / Metro 1.6.1 / KSP 2.3.12
- Android: compileSdk 37 / minSdk 24、AGP 9.2 に対応した Android Studio
- macOS + Xcode 16 以上
- デプロイメントターゲット iOS 18.0 / macOS 15.0 以上 (未満だとビルド失敗)
- CocoaPods 連携は非対応 (Swift Package 連携か直接統合を使う)

## 動かし方

```sh
chmod +x gradlew scripts/export-swift.sh

# 1) Kotlin -> Swift Package を生成 (shared/SwiftPackage/Debug)
./scripts/export-swift.sh

# 2a) macOS CLI で一通り試す (Xcode プロジェクト不要)
./scripts/run-swift-demo.sh
#   ※ swiftly などで入れた Swift が PATH の先頭にあると、生成コードがコンパイルできない
#     (unknown argument: '-target-arch-variant' / Set を NSSet に変換できない、などのエラー)。
#     スクリプトは xcrun で Xcode 付属の Swift を使うようにしてある。

# 2c) Android アプリ: Android Studio でプロジェクトを開き、実行構成 androidApp を Run
#     (コマンドラインなら ./gradlew :androidApp:installDebug)

# 2b) iOS アプリで試す (XcodeGen が必要: brew install xcodegen)
cd iosApp && xcodegen generate && open KmpTestApp.xcodeproj
```

Kotlin を変更したら 1) をやり直してください (Swift Package は自動では更新されません)。

`xcodegen generate` は生成後に `scripts/fix-xcode-package-references.py` を実行します。
Xcode 27.2 では同じディレクトリを通常のフォルダと Swift Package の両方として開くと、
`already open as a "Folder"` / `Missing package product 'SharedLibrary'` でビルドが失敗するため、
通常のフォルダ参照だけを削除し、Swift Package の依存関係を残しています。
以前のプロジェクトを開いている場合は一度閉じてから再生成し、開き直してください。

生成された Swift API を直接見たいときは `shared/SwiftPackage/Debug/` 以下の `.swift` ファイルを開くと、
Kotlin の各宣言がどう変換されたか (あるいはエクスポートされずに消えたか) が確認できます。

## 構成

```
kmp_test/
├── shared/                         Kotlin (KMP) モジュール
│   ├── build.gradle.kts            export { swift { } } の設定
│   └── src/commonMain/kotlin/com/example/kmptest/
│       ├── Basics.kt               関数・クラス・object・data class・拡張 (凡例あり)
│       ├── EnumsAndSealed.kt       enum / sealed
│       ├── Coroutines.kt           suspend / Flow / StateFlow / ViewModel
│       ├── DefaultArguments.kt     デフォルト引数 (SKIE が必要な代表例)
│       ├── GenericsAndCollections.kt
│       ├── InteropMisc.kt          interface 実装・継承・value class・例外
│       ├── PokemonSdk.kt           Pokédex の入口 (ここから下が Pokédex)
│       ├── PokemonListViewModel.kt
│       ├── PokemonModels.kt
│       └── pokemon/{domain,data,di}/  UseCase / Repository / Ktor / Room / Metro (internal)
├── androidApp/                     Jetpack Compose アプリ (PokedexScreen.kt / DemoScreen.kt)
├── swift-demo/                     macOS CLI (swift run)
├── iosApp/                         SwiftUI アプリ (XcodeGen)
│   └── KmpTestApp/
│       ├── PokedexView.swift       Pokédex 画面
│       └── FlowObserver.swift      SKIE の Observing の代わり
└── scripts/export-swift.sh
```

## 参考

- [Swift export 概要](https://kotlinlang.org/docs/native-swift-export.html)
- [セットアップ](https://kotlinlang.org/docs/native-swift-export-setup.html)
- [Kotlin と Swift の対応表・制限](https://kotlinlang.org/docs/native-swift-export-mappings.html)
- [ObjC export からの移行ガイド (SKIE 節あり)](https://kotlinlang.org/docs/native-swift-export-migration-guide.html)
- [公式サンプル Kotlin/swift-export-sample](https://github.com/Kotlin/swift-export-sample)
