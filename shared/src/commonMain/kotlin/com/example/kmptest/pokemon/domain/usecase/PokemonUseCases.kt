package com.example.kmptest.pokemon.domain.usecase

import com.example.kmptest.Pokemon
import com.example.kmptest.PokemonDetail
import com.example.kmptest.pokemon.domain.PokemonRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

/*
 * UseCase は「1 クラス 1 操作」。@Inject を付けると Metro がコンストラクタ注入してくれる。
 *
 * ここは internal なので Swift export の制約を気にせず Kotlin らしく書ける
 * (operator fun invoke、デフォルト引数など)。Swift に見せるのは PokemonSdk / ViewModel だけ。
 */

@Inject
internal class ObservePokemonListUseCase(
    private val repository: PokemonRepository,
) {
    operator fun invoke(): Flow<List<Pokemon>> = repository.observePokemonList()
}

@Inject
internal class RefreshPokemonListUseCase(
    private val repository: PokemonRepository,
) {
    suspend operator fun invoke(limit: Int) {
        require(limit in 1..1000) { "limit must be in 1..1000 but was $limit" }
        repository.refreshPokemonList(limit)
    }
}

@Inject
internal class GetPokemonDetailUseCase(
    private val repository: PokemonRepository,
) {
    // internal なのでデフォルト引数を使ってよい (Android の Kotlin コードからは普通に省略できる)
    suspend operator fun invoke(id: Int, forceRefresh: Boolean = false): PokemonDetail =
        repository.getPokemonDetail(id, forceRefresh)
}
