package ru.voboost.components.checkbox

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

/** Verifies that Checkbox dispatches a toggle to the latest Compose callback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CheckboxComposeCallbackLifecycleTestUnit {
    @Test
    fun callbackReplacementKeepsViewAndDeliversOnce() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<(Boolean) -> Unit>({ firstCalls++ })
        lateinit var checkbox: Checkbox
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Checkbox(
                        theme = Theme.FREE_DARK,
                        checked = false,
                        onCheckedChange = callback.value,
                        onViewCreated = { checkbox = it },
                    )
                }
            }
        activity.setContentView(composeView)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val originalCheckbox = checkbox

        callback.value = { secondCalls++ }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        checkbox.measure(
            View.MeasureSpec.makeMeasureSpec(85, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(48, View.MeasureSpec.EXACTLY),
        )
        checkbox.layout(0, 0, 85, 48)
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 20f, 20f, 0)
        val up = MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 20f, 20f, 0)
        checkbox.dispatchTouchEvent(down)
        checkbox.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()

        assertSame(originalCheckbox, checkbox)
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }
}
