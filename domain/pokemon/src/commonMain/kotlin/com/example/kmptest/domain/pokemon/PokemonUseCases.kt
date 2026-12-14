package com.example.kmptest.domain.pokemon

import com.example.kmptest.core.model.Pokemon
import com.example.kmptest.core.model.PokemonDetail
import com.example.kmptest.repository.pokemon.PokemonRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

/*
 * UseCase は「1 クラス 1 操作」。@Inject を付けると Metro がコンストラクタ注入してくれる。
 * 呼び出すのは feature モジュールの ViewModel だけ (UI からは見えない)。
 */

/** ポケモン一覧 (キャッシュ) を購読する */
@Inject
public class ObservePokemonListUseCase(
    private val repository: PokemonRepository,
) {
    public operator fun invoke(): Flow<List<Pokemon>> = repository.observePokemonList()
}

/** ポケモン一覧を PokeAPI から取り直す */
@Inject
public class RefreshPokemonListUseCase(
    private val repository: PokemonRepository,
) {
    public suspend operator fun invoke(limit: Int) {
        require(limit in 1..1000) { "limit must be in 1..1000 but was $limit" }
        repository.refreshPokemonList(limit)
    }
}

/** ポケモンの詳細を取る */
@Inject
public class GetPokemonDetailUseCase(
    private val repository: PokemonRepository,
) {
    public suspend operator fun invoke(id: Int, forceRefresh: Boolean = false): PokemonDetail =
        repository.getPokemonDetail(id, forceRefresh)
}
