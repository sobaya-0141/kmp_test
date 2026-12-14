package com.example.kmptest.android

/**
 * PR に貼る動作動画用のシナリオに付けるアノテーション。
 *
 * 録画用のテストは人が見て分かるように待ち時間を入れているので遅い。普段の UI テストからは外し、
 * 録画のときだけ実行する:
 * - 録画: am instrument -e annotation com.example.kmptest.android.DemoScenario
 * - 通常: am instrument -e notAnnotation com.example.kmptest.android.DemoScenario
 *
 * 同じ仕組みで、システム UI や他アプリとの連携が必要で apksim では動かないテストに
 * `@RequiresEmulator` のようなアノテーションを付けて、エミュレータ側だけで実行することもできる。
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
annotation class DemoScenario
