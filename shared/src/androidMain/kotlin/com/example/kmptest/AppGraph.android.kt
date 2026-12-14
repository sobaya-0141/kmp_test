package com.example.kmptest

import android.content.Context
import com.example.kmptest.core.database.pokemonDatabaseBuilder

/**
 * Android 用の入口。Application で 1 回だけ呼んで使い回す。
 *   class KmpTestApplication : Application() {
 *       val appGraph by lazy { createAppGraph(this) }
 *   }
 */
public fun createAppGraph(context: Context): AppGraph =
    buildAppGraph(pokemonDatabaseBuilder(context))
