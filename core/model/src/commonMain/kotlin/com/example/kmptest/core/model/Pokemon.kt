package com.example.kmptest.core.model

/*
 * アプリ全体で使うドメインモデル。どのライブラリ (Ktor / Room など) にも依存しない。
 * feature モジュールの UiState に入って、Swift export で iOS にも公開される。
 */

/** 一覧の 1 件 */
public data class Pokemon(
    val id: Int,
    val name: String,
    val imageUrl: String,
)

/** 詳細 */
public data class PokemonDetail(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val heightCm: Int,
    val weightKg: Double,
    val types: List<String>,
)
