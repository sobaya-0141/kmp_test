package com.example.kmptest.android

import android.app.Application
import com.example.kmptest.PokemonSdk
import com.example.kmptest.createPokemonSdk

/**
 * PokemonSdk (中身は Metro の AppGraph) はアプリ全体で 1 つにする。
 * HttpClient や Room の DB は @SingleIn(AppScope::class) なので、SDK を作り直すと二重に作られてしまう。
 */
class KmpTestApplication : Application() {
    val pokemonSdk: PokemonSdk by lazy { createPokemonSdk(this) }
}
