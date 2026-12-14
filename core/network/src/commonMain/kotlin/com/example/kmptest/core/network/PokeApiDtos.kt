package com.example.kmptest.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * PokeAPI のレスポンス (必要な項目だけ)。使わない項目は Json { ignoreUnknownKeys = true } で無視する。
 * DTO は Repository の中でドメインモデルに変換し、それより上の層には出さない。
 */

/** GET /pokemon の結果 */
@Serializable
public data class PokemonListResponse(
    val count: Int,
    val results: List<NamedApiResource>,
)

/** {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"} */
@Serializable
public data class NamedApiResource(
    val name: String,
    val url: String,
)

/** GET /pokemon/{id} の結果 */
@Serializable
public data class PokemonResponse(
    val id: Int,
    val name: String,
    // 単位はデシメートル (10cm)
    val height: Int,
    // 単位はヘクトグラム (100g)
    val weight: Int,
    val types: List<PokemonTypeSlot>,
)

@Serializable
public data class PokemonTypeSlot(
    val slot: Int,
    @SerialName("type") val type: NamedApiResource,
)
