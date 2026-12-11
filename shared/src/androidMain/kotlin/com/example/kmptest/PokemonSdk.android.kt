package com.example.kmptest

import android.content.Context
import androidx.room3.Room
import com.example.kmptest.pokemon.data.local.PokemonDatabase

/**
 * Android 用の入口。Application で 1 回だけ呼んで使い回す。
 *   class KmpTestApplication : Application() {
 *       val pokemonSdk by lazy { createPokemonSdk(this) }
 *   }
 */
fun createPokemonSdk(context: Context): PokemonSdk {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(PokemonDatabase.FILE_NAME)
    return buildPokemonSdk(
        Room.databaseBuilder<PokemonDatabase>(
            context = appContext,
            name = dbFile.absolutePath,
        ),
    )
}
