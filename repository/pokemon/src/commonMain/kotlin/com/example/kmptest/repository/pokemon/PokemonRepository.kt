package com.example.kmptest.repository.pokemon

import com.example.kmptest.core.model.Pokemon
import com.example.kmptest.core.model.PokemonDetail
import kotlinx.coroutines.flow.Flow

/**
 * ポケモンのデータの窓口。UseCase (:domain:pokemon) から使う。
 * 通信 (Ktor) と DB (Room) の存在は外に見せず、失敗時は PokemonError を投げる。
 */
public interface PokemonRepository {
    /** キャッシュ (Room) にあるポケモン一覧を流し続ける */
    public fun observePokemonList(): Flow<List<Pokemon>>

    /** PokeAPI から一覧を取り直してキャッシュを更新する */
    public suspend fun refreshPokemonList(limit: Int)

    /** 詳細を返す。キャッシュがあればそれを、無ければ (または forceRefresh なら) PokeAPI から取る */
    public suspend fun getPokemonDetail(id: Int, forceRefresh: Boolean): PokemonDetail
}
