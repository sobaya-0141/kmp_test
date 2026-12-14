package com.example.kmptest.android

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.kmptest.AppGraph
import com.example.kmptest.core.model.Pokemon
import com.example.kmptest.core.model.PokemonDetail
import com.example.kmptest.feature.pokemondetail.PokemonDetailUiState
import com.example.kmptest.feature.pokemondetail.PokemonDetailViewModel
import com.example.kmptest.feature.pokemonlist.PokemonListUiState
import com.example.kmptest.feature.pokemonlist.PokemonListViewModel

/*
 * Pokédex 画面 (一覧 → 詳細)。
 * 画面が触るのは ViewModel (state を描画する / 操作を伝える) だけ。
 * iOS 版 (iosApp/KmpTestApp/PokedexView.swift) も同じ ViewModel を使っている。
 */
@Composable
fun PokedexScreen(appGraph: AppGraph) {
    // 一覧の ViewModel は詳細から戻ってきても使い回す
    val listViewModel = rememberViewModel(appGraph, create = { appGraph.pokemonListViewModel() }, close = { it.close() })

    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
    val id = selectedId
    if (id == null) {
        PokemonListScreen(viewModel = listViewModel, onClick = { selectedId = it.id })
    } else {
        BackHandler { selectedId = null }
        // 詳細の ViewModel は表示する ID ごとに作り、画面を離れたら close() される
        val detailViewModel = rememberViewModel(id, create = { appGraph.pokemonDetailViewModel(id) }, close = { it.close() })
        PokemonDetailScreen(viewModel = detailViewModel, onBack = { selectedId = null })
    }
}

/**
 * 共通 ViewModel を Compose の画面に結び付ける。key が変わるか画面から外れたら close() する。
 * (共通 ViewModel は androidx の ViewModel ではないので、画面回転では作り直される。
 *  データは Room のキャッシュから出るので、見た目はほぼ変わらない)
 */
@Composable
private fun <VM : Any> rememberViewModel(key: Any, create: () -> VM, close: (VM) -> Unit): VM {
    val viewModel = remember(key) { create() }
    DisposableEffect(viewModel) {
        onDispose { close(viewModel) }
    }
    return viewModel
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PokemonListScreen(viewModel: PokemonListViewModel, onClick: (Pokemon) -> Unit) {
    val state by viewModel.state.collectAsState()

    when (val s = state) {
        PokemonListUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is PokemonListUiState.Failure -> Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s.message, color = MaterialTheme.colorScheme.error)
            Button(onClick = viewModel::refresh, modifier = Modifier.padding(top = 16.dp)) { Text("再試行") }
        }

        is PokemonListUiState.Content -> PullToRefreshBox(
            isRefreshing = s.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                s.errorMessage?.let { message ->
                    item {
                        Text(
                            text = "キャッシュを表示しています: $message",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                items(s.pokemons, key = { it.id }) { pokemon ->
                    ListItem(
                        headlineContent = { Text(pokemon.name) },
                        supportingContent = { Text("No.%03d".format(pokemon.id)) },
                        leadingContent = {
                            AsyncImage(
                                model = pokemon.imageUrl,
                                contentDescription = pokemon.name,
                                modifier = Modifier.size(56.dp),
                            )
                        },
                        modifier = Modifier.clickable { onClick(pokemon) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PokemonDetailScreen(viewModel: PokemonDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("← 一覧に戻る") }
            TextButton(onClick = viewModel::refresh) { Text("再取得") }
        }

        when (val s = state) {
            PokemonDetailUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is PokemonDetailUiState.Failure -> Text(s.message, color = MaterialTheme.colorScheme.error)

            is PokemonDetailUiState.Content -> {
                if (s.isRefreshing) CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                s.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                PokemonDetailContent(s.detail)
            }
        }
    }
}

@Composable
private fun PokemonDetailContent(detail: PokemonDetail) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AsyncImage(model = detail.imageUrl, contentDescription = detail.name, modifier = Modifier.size(240.dp))
        Text("No.%03d %s".format(detail.id, detail.name), style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            detail.types.forEach { type -> AssistChip(onClick = {}, label = { Text(type) }) }
        }
        Text("高さ ${detail.heightCm} cm / 重さ ${detail.weightKg} kg")
    }
}
