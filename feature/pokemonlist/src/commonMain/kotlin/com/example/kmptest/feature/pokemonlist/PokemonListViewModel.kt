package com.example.kmptest.feature.pokemonlist

import com.example.kmptest.core.model.PokemonError
import com.example.kmptest.domain.pokemon.ObservePokemonListUseCase
import com.example.kmptest.domain.pokemon.RefreshPokemonListUseCase
import dev.zacsweers.metro.Inject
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
 * 一覧画面の ViewModel (Android / iOS 共通)。
 *
 * - 表示するデータは Room のキャッシュから流す (ObservePokemonListUseCase)
 * - refresh() で PokeAPI から取り直す (RefreshPokemonListUseCase) → キャッシュ経由で画面に反映
 * - 画面を閉じるときに close() を呼ぶ
 *
 * [Swift export] コンストラクタを internal にしているのは、UseCase の型を Swift に見せないため。
 *   (public にするとコンストラクタ引数の UseCase → Repository … と芋づる式に Swift に公開されてしまう)
 *   インスタンスは PokemonListViewModelFactory 経由で DI グラフが作る。
 */
public class PokemonListViewModel internal constructor(
    observePokemonList: ObservePokemonListUseCase,
    private val refreshPokemonList: RefreshPokemonListUseCase,
) {
    // Kotlin 側は Dispatchers.Default で動かす。UI の更新は各 UI 側でメインスレッドに戻す
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    public val state: StateFlow<PokemonListUiState> =
        combine(observePokemonList(), isRefreshing, errorMessage) { pokemons, refreshing, error ->
            when {
                pokemons.isNotEmpty() -> PokemonListUiState.Content(pokemons, refreshing, error)
                error != null -> PokemonListUiState.Failure(error)
                else -> PokemonListUiState.Loading
            }
        }.stateIn(scope, SharingStarted.Eagerly, PokemonListUiState.Loading)

    init {
        refresh()
    }

    public fun refresh() {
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

    public fun close() {
        scope.cancel()
    }

    private companion object {
        // 第1世代 (No.1〜151)
        const val PAGE_SIZE = 151
    }
}

/**
 * PokemonListViewModel を作るファクトリ。DI グラフ (:shared) が UseCase を注入して持っている。
 * UI はこのクラスを直接触らない (:shared の AppGraph.pokemonListViewModel() から ViewModel だけ受け取る)。
 */
@Inject
public class PokemonListViewModelFactory(
    private val observePokemonList: ObservePokemonListUseCase,
    private val refreshPokemonList: RefreshPokemonListUseCase,
) {
    public fun create(): PokemonListViewModel =
        PokemonListViewModel(observePokemonList, refreshPokemonList)
}
