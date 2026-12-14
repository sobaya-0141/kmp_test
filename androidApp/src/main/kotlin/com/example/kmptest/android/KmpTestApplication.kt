package com.example.kmptest.android

import android.app.Application
import com.example.kmptest.AppGraph
import com.example.kmptest.createAppGraph

/**
 * DI グラフ (AppGraph) はアプリ全体で 1 つにする。
 * HttpClient や Room の DB はグラフ内でシングルトンなので、グラフを作り直すと二重に作られてしまう。
 */
class KmpTestApplication : Application() {
    val appGraph: AppGraph by lazy { createAppGraph(this) }
}
