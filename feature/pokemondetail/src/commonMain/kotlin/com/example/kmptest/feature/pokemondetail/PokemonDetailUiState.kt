package com.example.kmptest.feature.pokemondetail

import com.example.kmptest.core.model.PokemonDetail

/** 詳細画面の状態。UI (Compose / SwiftUI) はこれを描画するだけ */
public sealed interface PokemonDetailUiState {
    public data object Loading : PokemonDetailUiState

    public data class Content(
        val detail: PokemonDetail,
        // 「再取得」中 (表示中の内容はそのまま)
        val isRefreshing: Boolean,
        // 表示中の内容はあるが、再取得に失敗したときのメッセージ
        val errorMessage: String?,
    ) : PokemonDetailUiState

    public data class Failure(val message: String) : PokemonDetailUiState
}
