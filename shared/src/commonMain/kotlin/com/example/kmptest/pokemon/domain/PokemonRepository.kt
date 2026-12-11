package com.example.kmptest.pokemon.domain

import com.example.kmptest.Pokemon
import com.example.kmptest.PokemonDetail
import kotlinx.coroutines.flow.Flow

/**
 * ドメイン層から見たデータ取得の窓口。実装 (PokemonRepositoryImpl) は data 層にあり、
 * Metro の @ContributesBinding でこの interface に結び付けられる。
 *
 * 失敗時は PokemonError を投げる (Ktor や Room の例外は外に漏らさない)。
 */
internal interface PokemonRepository {
    /** キャッシュ (Room) にあるポケモン一覧を流し続ける */
    fun observePokemonList(): Flow<List<Pokemon>>

    /** PokeAPI から一覧を取り直してキャッシュを更新する */
    suspend fun refreshPokemonList(limit: Int)

    /** 詳細を返す。キャッシュがあればそれを、無ければ (または forceRefresh なら) PokeAPI から取る */
    suspend fun getPokemonDetail(id: Int, forceRefresh: Boolean): PokemonDetail
}
