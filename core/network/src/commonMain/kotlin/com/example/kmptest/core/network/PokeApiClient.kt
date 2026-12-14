package com.example.kmptest.core.network

import dev.zacsweers.metro.Inject
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/**
 * PokeAPI (https://pokeapi.co) を叩く薄いクライアント。
 * HttpClient の設定 (ベース URL / JSON / エラー時に例外) は NetworkBindings で行っている。
 * 失敗時は Ktor の例外がそのまま飛ぶ (ドメインの例外への変換は Repository の責務)。
 */
@Inject
public class PokeApiClient(
    private val httpClient: HttpClient,
) {
    /** GET /api/v2/pokemon?limit=&offset= */
    public suspend fun getPokemonList(limit: Int, offset: Int = 0): PokemonListResponse =
        httpClient.get("pokemon") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()

    /** GET /api/v2/pokemon/{id} */
    public suspend fun getPokemon(id: Int): PokemonResponse =
        httpClient.get("pokemon/$id").body()
}
