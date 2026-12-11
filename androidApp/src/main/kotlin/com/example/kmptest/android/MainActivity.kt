package com.example.kmptest.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pokemonSdk = (application as KmpTestApplication).pokemonSdk

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                    Column(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                        PrimaryTabRow(selectedTabIndex = selectedTab) {
                            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pokédex") })
                            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Swift export デモ") })
                        }
                        when (selectedTab) {
                            0 -> PokedexScreen(sdk = pokemonSdk)
                            else -> DemoScreen()
                        }
                    }
                }
            }
        }
    }
}
