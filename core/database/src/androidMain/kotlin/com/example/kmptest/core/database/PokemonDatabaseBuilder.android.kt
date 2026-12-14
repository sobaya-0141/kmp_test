package com.example.kmptest.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

/** Android 用: アプリのデータベース領域に pokemon.db を作る */
public fun pokemonDatabaseBuilder(context: Context): RoomDatabase.Builder<PokemonDatabase> {
    val appContext = context.applicationContext
    return Room.databaseBuilder<PokemonDatabase>(
        context = appContext,
        name = appContext.getDatabasePath(PokemonDatabase.FILE_NAME).absolutePath,
    )
}
