package com.example.kmptest

import androidx.room3.RoomDatabase
import com.example.kmptest.core.database.PokemonDatabase
import com.example.kmptest.feature.pokemondetail.PokemonDetailViewModel
import com.example.kmptest.feature.pokemondetail.PokemonDetailViewModelFactory
import com.example.kmptest.feature.pokemonlist.PokemonListViewModel
import com.example.kmptest.feature.pokemonlist.PokemonListViewModelFactory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory

/**
 * UI (Android / iOS) が ViewModel を受け取るための DI グラフの入口。アプリ全体で 1 つ作る。
 *   Android: createAppGraph(context)  (androidMain)
 *   iOS/mac: createAppGraph()         (appleMain)
 *
 * UI が手にできるのは ViewModel だけ。UseCase / Repository などはこのクラスの外には出ない。
 *
 * [Swift export] Metro のグラフ (AppDependencyGraph) は internal にして、このクラスで包んでいる。
 *   Metro がコンパイラプラグインで生成するグラフの実装クラスを Swift export の変換対象にしないため。
 */
public class AppGraph internal constructor(
    private val graph: AppDependencyGraph,
) {
    /** 一覧画面ごとに新しい ViewModel を作る。画面を閉じたら close() すること */
    public fun pokemonListViewModel(): PokemonListViewModel =
        graph.pokemonListViewModelFactory.create()

    /** 詳細画面ごとに新しい ViewModel を作る。画面を閉じたら close() すること */
    public fun pokemonDetailViewModel(pokemonId: Int): PokemonDetailViewModel =
        graph.pokemonDetailViewModelFactory.create(pokemonId)
}

/**
 * Metro の DI グラフ。実装はビルド時に Metro が生成する。
 * 部品は各モジュールの @Inject クラスと @ContributesTo(AppScope::class) の BindingContainer から集められる:
 *   :core:network       NetworkBindings     (HttpClient / Json)
 *   :core:database      DatabaseBindings    (PokemonDatabase / PokemonDao)
 *   :repository:pokemon RepositoryBindings  (PokemonRepository)
 *   :domain:pokemon     @Inject UseCase
 *   :feature:*          @Inject ViewModelFactory
 * 依存が足りない・循環しているなどの間違いは、実行時ではなくコンパイルエラーになる。
 */
@SingleIn(AppScope::class)
@DependencyGraph(AppScope::class)
internal interface AppDependencyGraph {
    val pokemonListViewModelFactory: PokemonListViewModelFactory
    val pokemonDetailViewModelFactory: PokemonDetailViewModelFactory

    @DependencyGraph.Factory
    fun interface Factory {
        /** DB のファイルの場所 (と Android の Context) はプラットフォームごとに違うので外から渡す */
        fun create(@Provides databaseBuilder: RoomDatabase.Builder<PokemonDatabase>): AppDependencyGraph
    }
}

internal fun buildAppGraph(databaseBuilder: RoomDatabase.Builder<PokemonDatabase>): AppGraph =
    AppGraph(createGraphFactory<AppDependencyGraph.Factory>().create(databaseBuilder))
