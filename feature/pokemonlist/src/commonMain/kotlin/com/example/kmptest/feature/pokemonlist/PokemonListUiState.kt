package com.example.kmptest.feature.pokemonlist

import com.example.kmptest.core.model.Pokemon

/**
 * 一覧画面の状態。UI (Compose / SwiftUI) はこれを描画するだけ。
 *
 * Swift (Swift export) では state.sealedType() で網羅 switch する:
 *   switch state.sealedType() {
 *   case .loading:        ...
 *   case let .content(c): c.value.pokemons
 *   case let .failure(f): f.value.message
 *   }
 */
public sealed interface PokemonListUiState {
    public data object Loading : PokemonListUiState

    public data class Content(
        val pokemons: List<Pokemon>,
        val isRefreshing: Boolean,
        // キャッシュは表示できているが、最新化に失敗したときのメッセージ
        val errorMessage: String?,
    ) : PokemonListUiState

    // `Error` だと Swift の Error プロトコルと紛らわしいので Failure
    public data class Failure(val message: String) : PokemonListUiState
}
