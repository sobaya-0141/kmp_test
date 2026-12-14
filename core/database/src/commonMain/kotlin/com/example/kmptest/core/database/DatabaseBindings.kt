package com.example.kmptest.core.database

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * Room まわりの部品。RoomDatabase.Builder (DB ファイルの場所) だけはプラットフォームごとに違うので、
 * :shared の DI グラフを作るときに外から渡してもらう (pokemonDatabaseBuilder() を参照)。
 */
@ContributesTo(AppScope::class)
@BindingContainer
public object DatabaseBindings {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideDatabase(builder: RoomDatabase.Builder<PokemonDatabase>): PokemonDatabase =
        builder
            // Room 3 では SQLiteDriver の指定が必須
            .setDriver(BundledSQLiteDriver())
            // クエリを実行するスレッドは指定しなければ Dispatchers.IO
            .build()

    @Provides
    public fun providePokemonDao(database: PokemonDatabase): PokemonDao = database.pokemonDao()
}
