package ru.voboost.components.buttons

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

/** Verifies replacement and removal of Buttons' nullable Compose callback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ButtonsComposeCallbackLifecycleTestUnit {
    @Test
    fun callbackReplacementAndRemovalKeepViewAndDeliverOnce() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<((String) -> Unit)?>({ firstCalls++ })
        lateinit var buttonsView: Buttons
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("apply", "Apply")),
                        theme = Theme.FREE_DARK,
                        onValueChange = callback.value,
                        onViewCreated = { buttonsView = it },
                    )
                }
            }
        activity.setContentView(composeView)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val originalView = buttonsView

        callback.value = { secondCalls++ }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val button = buttonsView.buttonViews.single()
        button.measure(
            View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
        )
        button.layout(0, 0, 500, 100)
        click(button)

        callback.value = null
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        click(button)

        assertSame(originalView, buttonsView)
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    private fun click(button: ru.voboost.components.button.Button) {
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 40f, 50f, 0)
        val up = MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 40f, 50f, 0)
        button.dispatchTouchEvent(down)
        button.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }
}
