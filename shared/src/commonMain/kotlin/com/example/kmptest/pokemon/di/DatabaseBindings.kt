package com.example.kmptest.pokemon.di

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.kmptest.pokemon.data.local.PokemonDao
import com.example.kmptest.pokemon.data.local.PokemonDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/** Room まわりの部品 */
@ContributesTo(AppScope::class)
@BindingContainer
internal object DatabaseBindings {

    @Provides
    @SingleIn(AppScope::class)
    fun provideDatabase(builder: RoomDatabase.Builder<PokemonDatabase>): PokemonDatabase =
        builder
            // Room 3 では SQLiteDriver の指定が必須。BundledSQLiteDriver は SQLite 本体を同梱していて、
            // Android / iOS / macOS で同じバージョンの SQLite が使える
            .setDriver(BundledSQLiteDriver())
            // クエリを実行するスレッドは指定しなければ Dispatchers.IO
            .build()

    @Provides
    fun providePokemonDao(database: PokemonDatabase): PokemonDao = database.pokemonDao()
}
