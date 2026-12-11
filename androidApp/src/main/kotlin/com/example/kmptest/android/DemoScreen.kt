package com.example.kmptest.android

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.kmptest.Color
import com.example.kmptest.Config
import com.example.kmptest.CounterViewModel
import com.example.kmptest.LoadResult
import com.example.kmptest.UiState
import com.example.kmptest.boxedText
import com.example.kmptest.favoriteColor
import com.example.kmptest.fetchUser
import com.example.kmptest.greet
import com.example.kmptest.loadNumber
import com.example.kmptest.makeGreeting
import com.example.kmptest.sampleStates
import com.example.kmptest.words

/*
 * 「Swift export デモ」タブ。
 * Android 側は「Kotlin から Kotlin を呼ぶ」だけなので、
 * Swift export の制限も SKIE の有無も一切関係ありません。
 * iOS (iosApp/ContentView.swift) と見比べると、Swift 側で何が失われているかが分かります。
 */
@Composable
fun DemoScreen(modifier: Modifier = Modifier) {
    val vm = remember { CounterViewModel() }
    DisposableEffect(Unit) { onDispose { vm.clear() } }

    // iOS: SKIE があれば Observing(vm.count)、Swift export では自作の FlowObserver が必要
    // Android: collectAsState() 1行
    val count by vm.count.collectAsState()

    var fetched by remember { mutableStateOf("-") }
    val wordList = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        // suspend / Flow はそのまま (iOS では async / AsyncSequence に変換される)
        fetched = fetchUser(42).name
        words().collect { wordList += it }
    }

    LazyColumn(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Header("Basics") }
        item { Text(greet("Android")) }

        // デフォルト引数: Android では省略できる。
        // iOS (Swift export) では効かないので Kotlin 側にオーバーロードを用意した (SKIE ならオプトインで可)
        item { Text(makeGreeting(name = "Android", times = 2)) }
        item { Text("timeout = ${Config("https://example.com", debug = true).timeoutSeconds}") }

        item { Header("enum / sealed") }
        item {
            // iOS: ケース名は .BLUE のまま (SKIE なら .blue)
            val label = when (favoriteColor()) {
                Color.RED -> "red"
                Color.GREEN -> "green"
                Color.BLUE -> "blue"
            }
            Text("favorite: $label")
        }
        sampleStates().forEach { state ->
            item {
                // iOS: state.sealedType() で switch (SKIE なら onEnum(of:))
                Text(
                    when (state) {
                        UiState.Loading -> "Loading…"
                        is UiState.Success -> "Success: ${state.items.joinToString()}"
                        is UiState.Failure -> "Failure: ${state.message}"
                    }
                )
            }
        }
        item {
            // ジェネリックな sealed も網羅 when でそのまま書け、value も Int のまま
            // iOS (Swift export) でも sealedType() はあるが、value は型消去されてキャストが必要
            val r = when (val result = loadNumber(fail = false)) {
                is LoadResult.Ok -> "Ok: ${result.value + 1}"   // Int のまま使える
                is LoadResult.Err -> "Err: ${result.reason}"
            }
            Text(r)
        }

        item { Header("Generics") }
        // iOS: box.value as! String が必要 (型消去)。Android は String のまま
        item { Text(boxedText().value.uppercase()) }

        item { Header("StateFlow") }
        item { Text("count = $count", style = MaterialTheme.typography.titleLarge) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.increment() }) { Text("+1") }
                Button(onClick = { vm.startAutoIncrement() }) { Text("自動 Start") }
                Button(onClick = { vm.stopAutoIncrement() }) { Text("Stop") }
            }
        }

        item { Header("suspend / Flow") }
        item { Text("fetchUser: $fetched") }
        item { Text("words: ${wordList.joinToString(" ")}") }
    }
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Preview
@Composable
private fun DemoPreview() {
    MaterialTheme { DemoScreen() }
}
