package com.example.kmptest.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Room 3 は「コルーチン前提」なので、DAO の関数は suspend か Flow を返す形にする。
 */
@Dao
public interface PokemonDao {
    /** テーブルが更新されるたびに新しいリストが流れてくる */
    @Query("SELECT * FROM pokemon ORDER BY id")
    public fun observeAll(): Flow<List<PokemonEntity>>

    @Upsert
    public suspend fun upsertAll(pokemons: List<PokemonEntity>)

    @Query("SELECT * FROM pokemon_detail WHERE id = :id")
    public suspend fun findDetail(id: Int): PokemonDetailEntity?

    @Upsert
    public suspend fun upsertDetail(detail: PokemonDetailEntity)
}
