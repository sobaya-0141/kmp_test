package com.example.kmptest.android

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * PR の動作動画を撮るためのシナリオ。
 *
 * 座標で操作すると画面が変わるたびに壊れるので、Compose UI テストで「文字」を目印に操作する。
 * 撮影 (ScreenRecorderRule) は毎秒数枚程度なので、操作のあいだに pause() を入れて見えるようにしている。
 * 録画しない普段の UI テストでは pause() を入れないこと。
 */
@DemoScenario
@RunWith(AndroidJUnit4::class)
class PokedexDemoScenarioTest {

    @get:Rule(order = 0)
    val compose = createAndroidComposeRule<MainActivity>()

    // Activity の起動後に撮り始め、閉じる前に止める
    @get:Rule(order = 1)
    val recorder = ScreenRecorderRule()

    private fun pause(millis: Long = 1_200) {
        compose.waitForIdle()
        Thread.sleep(millis)
    }

    private fun exists(text: String, substring: Boolean = false) =
        compose.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun 一覧をスクロールして詳細を開き一覧に戻る() {
        // 起動直後 (読み込み中) の画面
        pause(800)

        // PokeAPI からの取得を待つ。失敗画面になったら、その画面を撮ってからテストを失敗にする
        compose.waitUntil(timeoutMillis = 30_000) { exists("No.001") || exists("再試行") }
        pause(1_500)
        check(!exists("再試行")) { "ポケモン一覧の取得に失敗しました (apksim から PokeAPI に接続できない可能性があります)" }

        // 一覧をスクロール
        val list = compose.onAllNodes(hasScrollAction()).onFirst()
        list.performTouchInput { swipeUp(durationMillis = 700) }
        pause()
        list.performTouchInput { swipeUp(durationMillis = 700) }
        pause()
        list.performTouchInput { swipeDown(durationMillis = 700) }
        pause()

        // ピカチュウ (No.025) までスクロールして開く
        list.performScrollToNode(hasText("No.025"))
        pause()
        compose.onNodeWithText("No.025").performClick()

        // 詳細の取得を待つ
        compose.waitUntil(timeoutMillis = 30_000) { exists("高さ", substring = true) }
        pause(2_500)

        // 一覧に戻る
        compose.onNodeWithText("← 一覧に戻る").performClick()
        pause(1_500)

        // Swift export デモのタブも見せてから戻る
        compose.onNodeWithText("Swift export デモ").performClick()
        pause(2_000)
        compose.onNodeWithText("Pokédex").performClick()
        pause(1_500)
    }
}
