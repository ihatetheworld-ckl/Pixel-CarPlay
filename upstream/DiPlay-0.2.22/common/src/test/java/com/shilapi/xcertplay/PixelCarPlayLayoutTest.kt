package com.shilapi.xcertplay

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Handler
import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.WindowInsetsCompat
import com.shilapi.xcertplay.airplay.AirPlayIdentity
import java.io.File
import java.util.concurrent.ExecutorService
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PixelCarPlayLayoutTest {
    @Test fun cameraMarginsKeepVideoAndTouchesAlignedAtLargeFontInBothWindowSizes() {
        ShadowBuild.setDevice("caiman")
        for ((width, height, cutout) in listOf(Triple(2856, 1280, 204), Triple(1600, 720, 114))) {
            val activity = Robolectric.buildActivity(CarPlayHostActivity::class.java).get()
            fun field(name: String) = CarPlayHostActivity::class.java.getDeclaredField(name).apply { isAccessible = true }
            try {
                val config = Configuration(activity.resources.configuration).apply { fontScale = 1.3f }
                @Suppress("DEPRECATION")
                activity.resources.updateConfiguration(config, activity.resources.displayMetrics)
                field("airPlayIdentity").set(activity, AirPlayIdentity.generate())
                val method = CarPlayHostActivity::class.java.getDeclaredMethod("buildContentView").apply { isAccessible = true }
                val root = method.invoke(activity) as View
                fun layout() {
                    root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
                    root.layout(0, 0, width, height)
                }
                layout()
                ViewCompat.dispatchApplyWindowInsets(root, WindowInsetsCompat.Builder()
                    .setDisplayCutout(DisplayCutoutCompat(Rect(cutout, 0, 0, 0),
                        listOf(Rect(0, height / 2 - 55, cutout, height / 2 + 55))))
                    .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cutout, 0, 0, 0)).build())
                layout()
                val video = field("videoView").get(activity) as View
                val touch = field("gestureOverlay").get(activity) as View
                assertEquals(cutout, video.left)
                assertEquals(width - 2 * cutout, video.width)
                assertEquals(video.left, touch.left)
                assertEquals(video.width, touch.width)
                assertEquals(video.height, touch.height)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(bitmap))
                val output = File("build/reports/pixel-layout/large-font-${width}x${height}.png")
                output.parentFile.mkdirs()
                output.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                bitmap.recycle()
            } finally {
                (field("mainHandler").get(activity) as Handler).removeCallbacksAndMessages(null)
                (field("teardownExecutor").get(activity) as ExecutorService).shutdownNow()
                (field("airPlayCommandExecutor").get(activity) as ExecutorService).shutdownNow()
            }
        }
    }
}
