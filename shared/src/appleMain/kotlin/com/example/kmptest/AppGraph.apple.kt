package com.example.kmptest

import com.example.kmptest.core.database.pokemonDatabaseBuilder

/**
 * iOS / macOS 用の入口。アプリ起動時に 1 回だけ呼んで使い回す。
 *   Swift: let appGraph = createAppGraph()
 */
public fun createAppGraph(): AppGraph =
    buildAppGraph(pokemonDatabaseBuilder())
