package com.example.kmptest.pokemon.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * PokeAPI のレスポンス (必要な項目だけ)。使わない項目は Json { ignoreUnknownKeys = true } で無視する。
 * DTO は data 層の中だけで使い、外にはドメインモデル (Pokemon / PokemonDetail) に変換して渡す。
 */

/** GET /pokemon の結果 */
@Serializable
internal data class PokemonListResponse(
    val count: Int,
    val results: List<NamedApiResource>,
)

/** {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"} */
@Serializable
internal data class NamedApiResource(
    val name: String,
    val url: String,
)

/** GET /pokemon/{id} の結果 */
@Serializable
internal data class PokemonResponse(
    val id: Int,
    val name: String,
    // 単位はデシメートル (10cm)
    val height: Int,
    // 単位はヘクトグラム (100g)
    val weight: Int,
    val types: List<PokemonTypeSlot>,
)

@Serializable
internal data class PokemonTypeSlot(
    val slot: Int,
    @SerialName("type") val type: NamedApiResource,
)
