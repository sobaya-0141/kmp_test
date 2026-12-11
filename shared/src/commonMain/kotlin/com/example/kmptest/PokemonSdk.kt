package com.example.kmptest

import androidx.room3.RoomDatabase
import com.example.kmptest.pokemon.data.local.PokemonDatabase
import com.example.kmptest.pokemon.di.AppGraph
import dev.zacsweers.metro.createGraphFactory
import kotlin.coroutines.cancellation.CancellationException

/**
 * Pokédex 機能の入口 (ファサード)。アプリ全体で 1 つ作って使い回す。
 *
 *   Android: createPokemonSdk(context)   (androidMain/PokemonSdk.android.kt)
 *   iOS/mac: createPokemonSdk()          (appleMain/PokemonSdk.apple.kt)
 *
 * 層の構成:
 *   UI (Compose / SwiftUI)
 *    └ PokemonSdk / PokemonListViewModel      ← public (このパッケージ)
 *       └ UseCase                             ← internal (pokemon.domain.usecase)
 *          └ PokemonRepository (interface)    ← internal (pokemon.domain)
 *             └ PokemonRepositoryImpl         ← internal (pokemon.data.repository)
 *                ├ PokeApiClient (Ktor)       ← internal (pokemon.data.remote)
 *                └ PokemonDao (Room)          ← internal (pokemon.data.local)
 *   依存関係の組み立ては Metro の AppGraph (pokemon.di) が行う。
 *
 * [⚠️ SE] なぜ UseCase などを internal にして、このファサードを挟んでいるのか:
 *   Swift export は public な宣言を全部 Swift に変換しようとする。Metro は @Inject クラスに
 *   ファクトリクラスを、@DependencyGraph に実装クラスを「コンパイラプラグインで」生成するので、
 *   それらが public だと Swift export が変換しようとして失敗する危険がある
 *   (前に F-bounded ジェネリクスでエクスポート全体が落ちたのと同じ種類のリスク)。
 *   同様に Ktor の HttpClient や Room の RoomDatabase が公開 API に出てくると、
 *   それらのライブラリまで Swift に変換対象が広がる。
 *   → DI / 通信 / DB は internal に閉じ込め、Swift に見せる面はこのファイルとモデルだけにしている。
 *   ObjC export (+SKIE) でも公開 API を絞るのは同じくベストプラクティス。
 */
class PokemonSdk internal constructor(
    private val graph: AppGraph,
) {
    /** 一覧画面ごとに新しい ViewModel を作る。使い終わったら close() を呼ぶこと */
    fun pokemonListViewModel(): PokemonListViewModel =
        PokemonListViewModel(
            observePokemonList = graph.observePokemonListUseCase,
            refreshPokemonList = graph.refreshPokemonListUseCase,
        )

    // [❌ SE → SKIE] デフォルト引数 (forceRefresh: Boolean = false) は Swift export では効かない。
    //   Swift から pokemonDetail(id:) と書けるように、オーバーロードを 2 つ用意している。
    //   SKIE なら `fun pokemonDetail(id: Int, forceRefresh: Boolean = false)` 1 つで済む。
    //
    // [✅ SE] @Throws に書いた例外は Swift の throws になり、型付きで catch できる
    //   Swift: do { let d = try await sdk.pokemonDetail(id: 25) } catch let e as PokemonError { ... }
    //   CancellationException も書いておくと、Swift の Task キャンセル時に正しく伝わる。
    @Throws(PokemonError::class, CancellationException::class)
    suspend fun pokemonDetail(id: Int): PokemonDetail =
        graph.getPokemonDetailUseCase(id = id, forceRefresh = false)

    /** forceRefresh = true ならキャッシュを無視して PokeAPI から取り直す */
    @Throws(PokemonError::class, CancellationException::class)
    suspend fun pokemonDetail(id: Int, forceRefresh: Boolean): PokemonDetail =
        graph.getPokemonDetailUseCase(id = id, forceRefresh = forceRefresh)
}

/** プラットフォーム別の createPokemonSdk() から呼ばれる共通の組み立て処理 */
internal fun buildPokemonSdk(databaseBuilder: RoomDatabase.Builder<PokemonDatabase>): PokemonSdk {
    // Metro が生成した AppGraph の実装を作る。DB のファイルの場所だけはプラットフォームごとに違うので外から渡す
    val graph = createGraphFactory<AppGraph.Factory>().create(databaseBuilder)
    return PokemonSdk(graph)
}
