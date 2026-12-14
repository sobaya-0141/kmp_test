package com.example.kmptest.feature.pokemondetail

import com.example.kmptest.core.model.PokemonDetail
import com.example.kmptest.core.model.PokemonError
import com.example.kmptest.domain.pokemon.GetPokemonDetailUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 詳細画面の ViewModel (Android / iOS 共通)。表示するポケモンの ID ごとに 1 つ作る。
 *
 * - 作られた時点でキャッシュ優先で読み込む
 * - refresh() でキャッシュを無視して PokeAPI から取り直す
 * - 画面を閉じるときに close() を呼ぶ
 *
 * [Swift export] コンストラクタが internal な理由は PokemonListViewModel と同じ。
 */
public class PokemonDetailViewModel internal constructor(
    private val pokemonId: Int,
    private val getPokemonDetail: GetPokemonDetailUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loadJob: Job? = null

    private val _state = MutableStateFlow<PokemonDetailUiState>(PokemonDetailUiState.Loading)
    public val state: StateFlow<PokemonDetailUiState> = _state.asStateFlow()

    init {
        load(forceRefresh = false)
    }

    public fun refresh() {
        load(forceRefresh = true)
    }

    public fun close() {
        scope.cancel()
    }

    private fun load(forceRefresh: Boolean) {
        loadJob?.cancel()
        val shown: PokemonDetail? = (_state.value as? PokemonDetailUiState.Content)?.detail
        _state.value = if (shown != null) {
            PokemonDetailUiState.Content(shown, isRefreshing = true, errorMessage = null)
        } else {
            PokemonDetailUiState.Loading
        }

        loadJob = scope.launch {
            _state.value = try {
                val detail = getPokemonDetail(id = pokemonId, forceRefresh = forceRefresh)
                PokemonDetailUiState.Content(detail, isRefreshing = false, errorMessage = null)
            } catch (e: PokemonError) {
                val message = e.message ?: "不明なエラー"
                if (shown != null) {
                    // 表示中の内容は残して、失敗だけ知らせる
                    PokemonDetailUiState.Content(shown, isRefreshing = false, errorMessage = message)
                } else {
                    PokemonDetailUiState.Failure(message)
                }
            }
        }
    }
}

/**
 * PokemonDetailViewModel を作るファクトリ。表示する ID は実行時に決まるので、
 * DI グラフから注入されるもの (UseCase) と画面から渡すもの (ID) をここで合わせる。
 */
@Inject
public class PokemonDetailViewModelFactory(
    private val getPokemonDetail: GetPokemonDetailUseCase,
) {
    public fun create(pokemonId: Int): PokemonDetailViewModel =
        PokemonDetailViewModel(pokemonId, getPokemonDetail)
}
