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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.kmptest.Pokemon
import com.example.kmptest.PokemonDetail
import com.example.kmptest.PokemonError
import com.example.kmptest.PokemonListState
import com.example.kmptest.PokemonListViewModel
import com.example.kmptest.PokemonSdk

/*
 * Pokédex 画面 (一覧 → 詳細)。
 * iOS 版 (iosApp/KmpTestApp/PokedexView.swift) と同じ PokemonSdk / PokemonListViewModel を使っている。
 * Android は Kotlin から直接呼ぶので、Swift export の制約 (デフォルト引数など) は関係ない。
 */
@Composable
fun PokedexScreen(sdk: PokemonSdk) {
    // 一覧の ViewModel は詳細から戻ってきても使い回す (作り直すと毎回 refresh が走るため)
    val viewModel = remember(sdk) { sdk.pokemonListViewModel() }
    DisposableEffect(viewModel) { onDispose { viewModel.close() } }

    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
    val id = selectedId
    if (id == null) {
        PokemonListScreen(viewModel = viewModel, onClick = { selectedId = it.id })
    } else {
        BackHandler { selectedId = null }
        PokemonDetailScreen(sdk = sdk, id = id, onBack = { selectedId = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PokemonListScreen(viewModel: PokemonListViewModel, onClick: (Pokemon) -> Unit) {
    // iOS では SKIE の Observing が無いので自作の FlowObserver を使うが、Android は collectAsState() だけ
    val state by viewModel.state.collectAsState()

    when (val s = state) {
        PokemonListState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is PokemonListState.Failure -> Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s.message, color = MaterialTheme.colorScheme.error)
            Button(onClick = viewModel::refresh, modifier = Modifier.padding(top = 16.dp)) { Text("再試行") }
        }

        is PokemonListState.Content -> PullToRefreshBox(
            isRefreshing = s.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                // キャッシュは出せているが最新化に失敗したとき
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
private fun PokemonDetailScreen(sdk: PokemonSdk, id: Int, onBack: () -> Unit) {
    var detail by remember(id) { mutableStateOf<PokemonDetail?>(null) }
    var error by remember(id) { mutableStateOf<String?>(null) }

    LaunchedEffect(id) {
        try {
            // Android (Kotlin) からは forceRefresh を省略できる。Swift からはオーバーロードで対応
            detail = sdk.pokemonDetail(id)
        } catch (e: PokemonError) {
            error = e.message
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onBack) { Text("← 一覧に戻る") }

        val d = detail
        when {
            d != null -> PokemonDetailContent(d)
            error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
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
