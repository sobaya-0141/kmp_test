package com.example.kmptest.pokemon.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Room 3 は「コルーチン前提」なので、DAO の関数は suspend か Flow を返す形にする
 * (Room 2.x の同期 API は無くなった)。
 */
@Dao
internal interface PokemonDao {
    /** テーブルが更新されるたびに新しいリストが流れてくる */
    @Query("SELECT * FROM pokemon ORDER BY id")
    fun observeAll(): Flow<List<PokemonEntity>>

    @Upsert
    suspend fun upsertAll(pokemons: List<PokemonEntity>)

    @Query("SELECT * FROM pokemon_detail WHERE id = :id")
    suspend fun findDetail(id: Int): PokemonDetailEntity?

    @Upsert
    suspend fun upsertDetail(detail: PokemonDetailEntity)
}
