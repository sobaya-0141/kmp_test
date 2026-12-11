package com.example.kmptest.pokemon.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

@Database(
    entities = [PokemonEntity::class, PokemonDetailEntity::class],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(PokemonDatabaseConstructor::class)
internal abstract class PokemonDatabase : RoomDatabase() {
    abstract fun pokemonDao(): PokemonDao

    companion object {
        const val FILE_NAME = "pokemon.db"
    }
}

// KMP の Room は、リフレクションが使えない iOS / macOS のために
// 「DB インスタンスを作る関数」をこの expect object として KSP に生成させる (actual は自動生成)。
@Suppress("KotlinNoActualForExpect")
internal expect object PokemonDatabaseConstructor : RoomDatabaseConstructor<PokemonDatabase> {
    override fun initialize(): PokemonDatabase
}
