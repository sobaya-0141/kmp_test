package com.example.kmptest.repository.pokemon

import com.example.kmptest.core.database.PokemonDao
import com.example.kmptest.core.network.PokeApiClient
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * PokemonRepository を DI グラフに登録する。
 * 実装クラス (PokemonRepositoryImpl) は internal のまま、interface だけを他のモジュールに見せるため
 * @ContributesBinding ではなく、このモジュールの中で実装を組み立てて返す。
 */
@ContributesTo(AppScope::class)
@BindingContainer
public object RepositoryBindings {

    @Provides
    @SingleIn(AppScope::class)
    public fun providePokemonRepository(api: PokeApiClient, dao: PokemonDao): PokemonRepository =
        PokemonRepositoryImpl(api, dao)
}
