package com.example.kmptest.android

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.allowHardware
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * テスト実行中の画面を一定間隔で PNG に保存する (PR に貼る動作動画用)。
 *
 * apksim の `am instrument` で動くプロセスには control socket が無く、外から `apksim screenshot` で撮れない。
 * そこでテストのプロセスの中で、表示中の Activity を Canvas に描いて保存する。
 * 保存先: /sdcard/Android/data/<アプリ>/files/demo-frames (f00000.png と、撮影時刻を書いた index.txt)。
 * scripts/apksim/run-android-test.sh が adb pull して make_video.py で動画にする。
 */
class ScreenRecorderRule(private val intervalMillis: Long = 150) : TestWatcher() {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "demo-frames")
    private val capture = Executors.newSingleThreadScheduledExecutor()
    private val encode = Executors.newSingleThreadExecutor()
    private var count = 0

    init {
        // ハードウェアビットマップはソフトウェアの Canvas に描けず落ちるので、Coil で使わないようにする。
        // テストクラスの生成時 (Activity の起動前) に差し替える
        SingletonImageLoader.setUnsafe { context -> ImageLoader.Builder(context).allowHardware(false).build() }
    }

    override fun starting(description: Description) {
        dir.deleteRecursively()
        dir.mkdirs()
        capture.scheduleWithFixedDelay(::captureFrame, 0, intervalMillis, TimeUnit.MILLISECONDS)
    }

    override fun finished(description: Description) {
        // 最後の画面も残るように少し撮ってから止める
        Thread.sleep(500)
        capture.shutdown()
        capture.awaitTermination(5, TimeUnit.SECONDS)
        encode.shutdown()
        encode.awaitTermination(30, TimeUnit.SECONDS)
    }

    private fun captureFrame() {
        var bitmap: Bitmap? = null
        instrumentation.runOnMainSync {
            val activity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).firstOrNull() ?: return@runOnMainSync
            val view = activity.window.decorView
            if (view.width == 0 || view.height == 0) return@runOnMainSync
            bitmap = runCatching {
                Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    .also { view.draw(Canvas(it)) }
            }.getOrNull()
        }
        val frame = bitmap ?: return
        val name = "f%05d.png".format(count++)
        val time = System.currentTimeMillis() / 1000.0
        encode.execute {
            File(dir, name).outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
            frame.recycle()
            File(dir, "index.txt").appendText("$name %.3f\n".format(time))
        }
    }
}
