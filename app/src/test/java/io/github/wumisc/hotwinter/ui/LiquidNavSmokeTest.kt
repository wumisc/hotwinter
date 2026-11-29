package io.github.wumisc.hotwinter.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.FileOutputStream
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiquidNavSmokeTest {

    @Test
    fun composeNavCreatesAndDraws() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val root = FrameLayout(activity).apply { setBackgroundColor(Color.WHITE) }
        val nav = LiquidGlassNavView(activity)
        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            activity.resources.displayMetrics.density.toInt() * 72,
        ).apply {
            gravity = Gravity.BOTTOM
            marginStart = activity.resources.displayMetrics.density.toInt() * 18
            marginEnd = marginStart
            bottomMargin = activity.resources.displayMetrics.density.toInt() * 24
        }
        root.addView(nav, lp)
        activity.setContentView(root)
        assertNotNull(nav)
        assertTrue(nav.childCount == 1)
        ShadowLooper.idleMainLooper()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1080, 2400)
        ShadowLooper.idleMainLooper()
        nav.selectTab(3)
        ShadowLooper.idleMainLooper()

        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        FileOutputStream("/tmp/liquid_nav.png").use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
