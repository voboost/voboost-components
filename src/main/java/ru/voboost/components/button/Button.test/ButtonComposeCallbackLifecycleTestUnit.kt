package ru.voboost.components.button

import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import ru.voboost.components.theme.Theme

/** Verifies that Button dispatches clicks to the latest Compose callback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ButtonComposeCallbackLifecycleTestUnit {
    @Test
    fun callbackReplacementKeepsViewAndDeliversOnce() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<() -> Unit>({ firstCalls++ })
        lateinit var button: Button
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Button("Apply", theme = Theme.FREE_DARK, onClick = callback.value) {
                        button = it
                    }
                }
            }
        activity.setContentView(composeView)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val originalButton = button

        callback.value = { secondCalls++ }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        button.measure(
            View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
        )
        button.layout(0, 0, 500, 100)
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 40f, 50f, 0)
        val up = MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 40f, 50f, 0)
        button.dispatchTouchEvent(down)
        button.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()

        assertSame(originalButton, button)
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }
}
