package com.example.kmptest.pokemon.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * 通信まわりの部品。@ContributesTo(AppScope::class) を付けておくと AppGraph に自動で取り込まれる
 * (AppGraph 側に列挙しなくてよい = Anvil 方式の集約)。
 */
@ContributesTo(AppScope::class)
@BindingContainer
internal object NetworkBindings {

    @Provides
    @SingleIn(AppScope::class)
    fun provideJson(): Json = Json {
        // PokeAPI のレスポンスは項目が非常に多いので、DTO に無い項目は無視する
        ignoreUnknownKeys = true
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideHttpClient(json: Json): HttpClient =
        // エンジンは指定しない → 依存に入っているもの (Android: OkHttp / iOS・macOS: Darwin) が使われる
        HttpClient {
            // 2xx 以外は例外にする (Repository で PokemonError に変換)
            expectSuccess = true
            install(ContentNegotiation) {
                json(json)
            }
            defaultRequest {
                url("https://pokeapi.co/api/v2/")
            }
        }
}
