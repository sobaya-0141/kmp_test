package com.example.kmptest.repository.pokemon

import com.example.kmptest.core.database.PokemonDao
import com.example.kmptest.core.database.PokemonDetailEntity
import com.example.kmptest.core.database.PokemonEntity
import com.example.kmptest.core.model.Pokemon
import com.example.kmptest.core.model.PokemonDetail
import com.example.kmptest.core.model.PokemonError
import com.example.kmptest.core.network.NamedApiResource
import com.example.kmptest.core.network.PokeApiClient
import com.example.kmptest.core.network.PokemonResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

/**
 * オフラインファーストの Repository。
 *   - 画面に出すデータは常に Room から (observePokemonList)
 *   - 通信は「Room を更新するため」だけに使う (refreshPokemonList)
 *   - 詳細はキャッシュがあればそれを返す (getPokemonDetail)
 *
 * 実装クラスは internal。DI グラフへの登録は RepositoryBindings が行う。
 */
internal class PokemonRepositoryImpl(
    private val api: PokeApiClient,
    private val dao: PokemonDao,
) : PokemonRepository {

    override fun observePokemonList(): Flow<List<Pokemon>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun refreshPokemonList(limit: Int) {
        val response = callApi { api.getPokemonList(limit = limit) }
        dao.upsertAll(response.results.map { it.toEntity() })
    }

    override suspend fun getPokemonDetail(id: Int, forceRefresh: Boolean): PokemonDetail {
        if (!forceRefresh) {
            dao.findDetail(id)?.let { return it.toDomain() }
        }
        val entity = callApi { api.getPokemon(id) }.toEntity()
        dao.upsertDetail(entity)
        return entity.toDomain()
    }

    /** Ktor の例外をドメインの PokemonError に変換する。キャンセルはそのまま通す */
    private suspend fun <T> callApi(block: suspend () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw PokemonError("PokeAPI との通信に失敗しました: ${e.message}", e)
        }
}

// ── DTO / Entity / ドメインモデルの変換 ─────────────────────────────

private fun NamedApiResource.toEntity(): PokemonEntity =
    // url は "https://pokeapi.co/api/v2/pokemon/25/" の形。末尾の数字が ID
    PokemonEntity(id = url.trimEnd('/').substringAfterLast('/').toInt(), name = name)

private fun PokemonResponse.toEntity(): PokemonDetailEntity =
    PokemonDetailEntity(
        id = id,
        name = name,
        heightCm = height * 10,
        weightKg = weight / 10.0,
        types = types.sortedBy { it.slot }.joinToString(",") { it.type.name },
    )

private fun PokemonEntity.toDomain(): Pokemon =
    Pokemon(id = id, name = name.displayName(), imageUrl = artworkUrl(id))

private fun PokemonDetailEntity.toDomain(): PokemonDetail =
    PokemonDetail(
        id = id,
        name = name.displayName(),
        imageUrl = artworkUrl(id),
        heightCm = heightCm,
        weightKg = weightKg,
        types = types.split(",").filter { it.isNotBlank() },
    )

private fun String.displayName(): String = replaceFirstChar { it.uppercase() }

private fun artworkUrl(id: Int): String =
    "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$id.png"
