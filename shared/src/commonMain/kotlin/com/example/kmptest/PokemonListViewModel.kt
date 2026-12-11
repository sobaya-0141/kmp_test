package com.example.kmptest

import com.example.kmptest.pokemon.domain.usecase.ObservePokemonListUseCase
import com.example.kmptest.pokemon.domain.usecase.RefreshPokemonListUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 一覧画面の状態を持つ共通 ViewModel。
 *
 * - 表示するデータは Room (キャッシュ) から流す (オフラインファースト)
 * - refresh() で PokeAPI から取り直して Room に保存 → Room の Flow 経由で画面に反映される
 *
 * androidx の ViewModel は継承せず素のクラスにしている (Swift export でそのまま扱えるように)。
 * 画面を閉じるときに close() を呼ぶこと。
 *
 * [⚠️ SE] コンストラクタは internal。インスタンスは PokemonSdk.pokemonListViewModel() から作る。
 *   理由は PokemonSdk.kt のコメント参照 (Metro の生成コードを Swift export に見せないため)。
 */
class PokemonListViewModel internal constructor(
    observePokemonList: ObservePokemonListUseCase,
    private val refreshPokemonList: RefreshPokemonListUseCase,
) {
    // [⚠️ SE] Kotlin 側は Dispatchers.Default で動かす。Swift 側では MainActor に戻して UI を更新する
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    // [✅ SE / 旧SKIE] StateFlow<PokemonListState> -> Swift では型付きの state.value と state.asAsyncSequence()
    // [❌ SE → SKIE] SwiftUI から直接観測する Observing { } は無いので、iOS 側は FlowObserver を自作している
    val state: StateFlow<PokemonListState> =
        combine(observePokemonList(), isRefreshing, errorMessage) { pokemons, refreshing, error ->
            when {
                pokemons.isNotEmpty() -> PokemonListState.Content(pokemons, refreshing, error)
                error != null -> PokemonListState.Failure(error)
                else -> PokemonListState.Loading
            }
        }.stateIn(scope, SharingStarted.Eagerly, PokemonListState.Loading)

    init {
        refresh()
    }

    fun refresh() {
        // 二重実行を防ぐ
        if (!isRefreshing.compareAndSet(expect = false, update = true)) return
        scope.launch {
            errorMessage.value = null
            try {
                refreshPokemonList(limit = PAGE_SIZE)
            } catch (e: PokemonError) {
                errorMessage.value = e.message ?: "不明なエラー"
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun close() {
        scope.cancel()
    }

    private companion object {
        // 第1世代 (No.1〜151)
        const val PAGE_SIZE = 151
    }
}
