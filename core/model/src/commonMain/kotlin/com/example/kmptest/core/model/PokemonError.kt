package com.example.kmptest.core.model

/**
 * データ取得に失敗したことを表すドメインの例外。
 * Repository が Ktor / Room の例外をこれに変換して投げ、ViewModel が受け止めて UiState に変える。
 * (UI まで例外が届くことはないので、Swift には公開されない)
 */
public class PokemonError(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
