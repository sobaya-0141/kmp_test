package com.example.kmptest.pokemon.di

import androidx.room3.RoomDatabase
import com.example.kmptest.pokemon.data.local.PokemonDatabase
import com.example.kmptest.pokemon.domain.usecase.GetPokemonDetailUseCase
import com.example.kmptest.pokemon.domain.usecase.ObservePokemonListUseCase
import com.example.kmptest.pokemon.domain.usecase.RefreshPokemonListUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * アプリ全体の依存グラフ。実装は Metro (コンパイラプラグイン) がビルド時に生成する。
 *
 * - 下のプロパティが「グラフから取り出せるもの」
 * - 部品の作り方は次の 3 か所から集められる:
 *     @Inject クラス              … UseCase / PokeApiClient (コンストラクタ注入)
 *     @ContributesBinding        … PokemonRepositoryImpl → PokemonRepository
 *     @ContributesTo + @Provides … NetworkBindings (HttpClient), DatabaseBindings (Room)
 * - 依存が足りない・循環しているなどの間違いは「コンパイルエラー」になる (実行時ではない)
 *
 * [⚠️ SE] internal にしている理由は PokemonSdk.kt のコメント参照。
 */
@SingleIn(AppScope::class)
@DependencyGraph(AppScope::class)
internal interface AppGraph {
    val observePokemonListUseCase: ObservePokemonListUseCase
    val refreshPokemonListUseCase: RefreshPokemonListUseCase
    val getPokemonDetailUseCase: GetPokemonDetailUseCase

    @DependencyGraph.Factory
    fun interface Factory {
        /**
         * DB のファイルの場所 (と Android の Context) はプラットフォームごとに違うので、
         * Room の Builder だけは外から渡してグラフに載せる。
         */
        fun create(@Provides databaseBuilder: RoomDatabase.Builder<PokemonDatabase>): AppGraph
    }
}
