package ru.voboost.components.buttons

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Verifies that nullable Buttons Compose props clear/reset native state on the same View when
 * recomposed to null, that the optional callback is physically cleared/reinstalled, that null
 * clearing is idempotent and emits no user value-change events, and that a factory-created view
 * matches a recomposed one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ButtonsComposeNullableStateTestUnit {
    @Test
    fun selectedValueClearsOnNullAndEmitsNoCallback() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val selected = mutableStateOf<String?>("a")
        var callbackCalls = 0
        lateinit var buttons: Buttons
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A"), ButtonConfig("b", "B")),
                        theme = Theme.FREE_DARK,
                        selectedValue = selected.value,
                        onValueChange = { callbackCalls++ },
                        onViewCreated = { buttons = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = buttons

        assertEquals("a", buttons.getSelectedValue())

        selected.value = null
        idle()
        assertNull(buttons.getSelectedValue())

        selected.value = null
        idle()
        assertNull(buttons.getSelectedValue())

        assertEquals(0, callbackCalls)

        selected.value = "b"
        idle()
        assertEquals("b", buttons.getSelectedValue())

        assertSame(original, buttons)
    }

    @Test
    fun rightTextClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val rightText = mutableStateOf<Map<String, String>?>(mapOf("en" to "units"))
        lateinit var buttons: Buttons
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A")),
                        theme = Theme.FREE_DARK,
                        rightText = rightText.value,
                        onViewCreated = { buttons = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = buttons

        assertEquals("units", rightTextView(buttons).text.toString())
        assertEquals(View.VISIBLE, rightTextView(buttons).visibility)

        rightText.value = null
        idle()
        assertEquals(View.GONE, rightTextView(buttons).visibility)

        rightText.value = null
        idle()
        assertEquals(View.GONE, rightTextView(buttons).visibility)

        rightText.value = mapOf("en" to "other")
        idle()
        assertEquals("other", rightTextView(buttons).text.toString())

        assertSame(original, buttons)
    }

    @Test
    fun descriptionClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val description = mutableStateOf<Map<String, String>?>(mapOf("en" to "below"))
        lateinit var buttons: Buttons
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A")),
                        theme = Theme.FREE_DARK,
                        description = description.value,
                        onViewCreated = { buttons = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = buttons

        assertEquals(View.VISIBLE, descView(buttons).visibility)
        assertEquals("below", descView(buttons).text.toString())

        description.value = null
        idle()
        assertEquals(View.GONE, descView(buttons).visibility)

        description.value = null
        idle()
        assertEquals(View.GONE, descView(buttons).visibility)

        assertSame(original, buttons)
    }

    @Test
    fun languageResetsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val language = mutableStateOf<Language?>(Language.RU)
        lateinit var buttons: Buttons
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A")),
                        theme = Theme.FREE_DARK,
                        language = language.value,
                        onViewCreated = { buttons = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = buttons

        assertEquals(Language.RU, buttons.getCurrentLanguage())

        language.value = null
        idle()
        assertNull(buttons.getCurrentLanguage())

        language.value = null
        idle()
        assertNull(buttons.getCurrentLanguage())

        language.value = Language.EN
        idle()
        assertEquals(Language.EN, buttons.getCurrentLanguage())

        assertSame(original, buttons)
    }

    @Test
    fun optionalCallbackIsClearedOnNullAndReinstalledOnNonNull() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<((String) -> Unit)?>({ firstCalls++ })
        lateinit var buttons: Buttons
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A")),
                        theme = Theme.FREE_DARK,
                        onValueChange = callback.value,
                        onViewCreated = { buttons = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = buttons

        // Listener installed while callback non-null.
        val firstListener = readListener(buttons)
        assert(firstListener != null) { "listener should be installed while callback is non-null" }

        callback.value = null
        idle()
        // Physically cleared: no native listener remains.
        assertNull(readListener(buttons))

        callback.value = { secondCalls++ }
        idle()
        // Reinstalled on the same View; the latest lambda is reached.
        val reinstalled = readListener(buttons)
        assert(reinstalled != null) { "listener should be reinstalled when callback is non-null" }
        reinstalled!!.onValueChange("a")
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)

        assertSame(original, buttons)
    }

    @Test
    fun factoryAndRecomposedViewsReachTheSameFinalState() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        lateinit var factoryView: Buttons
        val factoryHost =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A")),
                        theme = Theme.FREE_DARK,
                        selectedValue = "a",
                        rightText = mapOf("en" to "u"),
                        description = mapOf("en" to "d"),
                        language = Language.RU,
                        onViewCreated = { factoryView = it },
                    )
                }
            }
        activity.setContentView(factoryHost)
        idle()

        val selected = mutableStateOf<String?>("b")
        val rightText = mutableStateOf<Map<String, String>?>(mapOf("en" to "x"))
        val description = mutableStateOf<Map<String, String>?>(mapOf("en" to "y"))
        val language = mutableStateOf<Language?>(Language.EN)
        lateinit var recomposedView: Buttons
        val recomposeHost =
            ComposeView(activity).apply {
                setContent {
                    Buttons(
                        buttons = listOf(ButtonConfig("a", "A")),
                        theme = Theme.FREE_DARK,
                        selectedValue = selected.value,
                        rightText = rightText.value,
                        description = description.value,
                        language = language.value,
                        onViewCreated = { recomposedView = it },
                    )
                }
            }
        activity.setContentView(recomposeHost)
        idle()

        selected.value = "a"
        rightText.value = mapOf("en" to "u")
        description.value = mapOf("en" to "d")
        language.value = Language.RU
        idle()

        assertEquals(factoryView.getSelectedValue(), recomposedView.getSelectedValue())
        assertEquals(
            rightTextView(factoryView).text.toString(),
            rightTextView(recomposedView).text.toString(),
        )
        assertEquals(
            descView(factoryView).text.toString(),
            descView(recomposedView).text.toString(),
        )
        assertEquals(factoryView.getCurrentLanguage(), recomposedView.getCurrentLanguage())
    }

    private fun idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun readListener(buttons: Buttons): Buttons.OnValueChangeListener? {
        val field = Buttons::class.java.getDeclaredField("valueChangeListener")
        field.isAccessible = true
        return field.get(buttons) as Buttons.OnValueChangeListener?
    }

    // Buttons layout: 0 title, 1 descAbove, 2 topRow(LinearLayout), 3 descView.
    private fun rightTextView(buttons: Buttons): android.widget.TextView {
        val topRow = buttons.getChildAt(2) as android.widget.LinearLayout
        return topRow.getChildAt(1) as android.widget.TextView
    }

    private fun descView(buttons: Buttons): android.widget.TextView =
        buttons.getChildAt(3) as android.widget.TextView
}
