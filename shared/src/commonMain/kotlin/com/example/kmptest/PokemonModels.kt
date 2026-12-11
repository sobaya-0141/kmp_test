package com.example.kmptest

/*
 * ===== Pokédex の「公開 API」=====
 * Swift / Android の UI から見えるのはこのパッケージ (com.example.kmptest) の public な型だけ。
 *   - PokemonModels.kt        ドメインモデル (このファイル)
 *   - PokemonListViewModel.kt 一覧画面の状態
 *   - PokemonSdk.kt           入口 (ファサード)
 *
 * Repository / UseCase / Ktor / Room / Metro は pokemon.* パッケージに internal で置いてある。
 *
 * [⚠️ SE] Swift に見せる型をルートパッケージに置いている理由:
 *   build.gradle.kts の rootPackage = "com.example.kmptest" で Swift 側のトップレベルに畳まれるのはこのパッケージだけ。
 *   サブパッケージ (com.example.kmptest.pokemon.domain など) に置くと、Swift からは
 *   ExportedKotlinPackages.com.example.kmptest.pokemon.domain.Pokemon のような長い名前になる。
 *   ObjC export (+SKIE) ではパッケージ名は単に消える (代わりに名前の衝突が起きやすい)。
 */

// [✅ SE] data class -> Swift class。List<String> は [String] になる
data class Pokemon(
    val id: Int,
    val name: String,
    val imageUrl: String,
)

data class PokemonDetail(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val heightCm: Int,
    val weightKg: Double,
    val types: List<String>,
)

// [✅ SE] Exception のサブクラスは Swift でも型として catch できる
//   Swift: catch let e as PokemonError { e.message }
// コンストラクタは internal (Swift / Android からは作らせない)
class PokemonError internal constructor(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

// [✅ SE / 旧SKIE] sealed interface -> Swift では state.sealedType() で網羅 switch
//   Swift:
//     switch state.sealedType() {
//     case .loading:          ProgressView()
//     case let .content(c):   List(c.value.pokemons) ...
//     case let .failure(f):   Text(f.value.message)
//     }
//   SKIE なら onEnum(of: state) で同じことができた
sealed interface PokemonListState {
    data object Loading : PokemonListState

    data class Content(
        val pokemons: List<Pokemon>,
        val isRefreshing: Boolean,
        // キャッシュは表示できているが、最新化に失敗したときのメッセージ
        val errorMessage: String?,
    ) : PokemonListState

    // ※ `Error` という名前にすると Swift の Error プロトコルと紛らわしいので Failure にしている
    data class Failure(val message: String) : PokemonListState
}
