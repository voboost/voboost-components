package ru.voboost.components.radio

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
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme
import java.time.Duration

/** Verifies that Radio dispatches selection to the latest Compose callback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RadioComposeCallbackLifecycleTestUnit {
    @Test
    fun callbackReplacementKeepsViewAndDeliversOnce() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<(String) -> Unit>({ firstCalls++ })
        lateinit var radio: Radio
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Radio(
                        listOf(
                            RadioButton("one", mapOf("en" to "One")),
                            RadioButton("two", mapOf("en" to "Two")),
                        ),
                        Language.EN,
                        Theme.FREE_DARK,
                        "one",
                        callback.value,
                        onViewCreated = { radio = it },
                    )
                }
            }
        activity.setContentView(composeView)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val originalRadio = radio

        callback.value = { secondCalls++ }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        radio.setSelectedValue("two", true)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(300))

        assertSame(originalRadio, radio)
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }
}
