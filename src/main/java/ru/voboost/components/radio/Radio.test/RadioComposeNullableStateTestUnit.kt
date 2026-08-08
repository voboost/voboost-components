package ru.voboost.components.radio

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
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Verifies that nullable Radio Compose props clear native text on the same View when recomposed
 * to null, that null clearing is idempotent, and that a factory-created view matches a
 * recomposed one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RadioComposeNullableStateTestUnit {
    @Test
    fun titleClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val title = mutableStateOf<Map<String, String>?>(mapOf("en" to "Mode"))
        lateinit var radio: Radio
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Radio(
                        buttons = listOf(RadioButton("one", mapOf("en" to "One"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = "one",
                        onValueChange = {},
                        title = title.value,
                        onViewCreated = { radio = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = radio

        assertEquals("Mode", titleView(radio).text.toString())
        assertEquals(View.VISIBLE, titleView(radio).visibility)

        title.value = null
        idle()
        assertEquals(View.GONE, titleView(radio).visibility)

        title.value = null
        idle()
        assertEquals(View.GONE, titleView(radio).visibility)

        title.value = mapOf("en" to "Other")
        idle()
        assertEquals("Other", titleView(radio).text.toString())

        assertSame(original, radio)
    }

    @Test
    fun descriptionAboveClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val descriptionAbove = mutableStateOf<Map<String, String>?>(mapOf("en" to "above"))
        lateinit var radio: Radio
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Radio(
                        buttons = listOf(RadioButton("one", mapOf("en" to "One"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = "one",
                        onValueChange = {},
                        descriptionAbove = descriptionAbove.value,
                        onViewCreated = { radio = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = radio

        assertEquals("above", descAboveView(radio).text.toString())
        assertEquals(View.VISIBLE, descAboveView(radio).visibility)

        descriptionAbove.value = null
        idle()
        assertEquals(View.GONE, descAboveView(radio).visibility)

        descriptionAbove.value = null
        idle()
        assertEquals(View.GONE, descAboveView(radio).visibility)

        assertSame(original, radio)
    }

    @Test
    fun descriptionBelowClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val descriptionBelow = mutableStateOf<Map<String, String>?>(mapOf("en" to "below"))
        lateinit var radio: Radio
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Radio(
                        buttons = listOf(RadioButton("one", mapOf("en" to "One"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = "one",
                        onValueChange = {},
                        descriptionBelow = descriptionBelow.value,
                        onViewCreated = { radio = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = radio

        assertEquals("below", descBelowView(radio).text.toString())
        assertEquals(View.VISIBLE, descBelowView(radio).visibility)

        descriptionBelow.value = null
        idle()
        assertEquals(View.GONE, descBelowView(radio).visibility)

        descriptionBelow.value = null
        idle()
        assertEquals(View.GONE, descBelowView(radio).visibility)

        assertSame(original, radio)
    }

    @Test
    fun factoryAndRecomposedViewsReachTheSameFinalState() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        lateinit var factoryView: Radio
        val factoryHost =
            ComposeView(activity).apply {
                setContent {
                    Radio(
                        buttons = listOf(RadioButton("one", mapOf("en" to "One"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = "one",
                        onValueChange = {},
                        title = mapOf("en" to "T"),
                        descriptionAbove = mapOf("en" to "A"),
                        descriptionBelow = mapOf("en" to "B"),
                        onViewCreated = { factoryView = it },
                    )
                }
            }
        activity.setContentView(factoryHost)
        idle()

        val title = mutableStateOf<Map<String, String>?>(mapOf("en" to "x"))
        val descriptionAbove = mutableStateOf<Map<String, String>?>(mapOf("en" to "y"))
        val descriptionBelow = mutableStateOf<Map<String, String>?>(mapOf("en" to "z"))
        lateinit var recomposedView: Radio
        val recomposeHost =
            ComposeView(activity).apply {
                setContent {
                    Radio(
                        buttons = listOf(RadioButton("one", mapOf("en" to "One"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = "one",
                        onValueChange = {},
                        title = title.value,
                        descriptionAbove = descriptionAbove.value,
                        descriptionBelow = descriptionBelow.value,
                        onViewCreated = { recomposedView = it },
                    )
                }
            }
        activity.setContentView(recomposeHost)
        idle()

        title.value = mapOf("en" to "T")
        descriptionAbove.value = mapOf("en" to "A")
        descriptionBelow.value = mapOf("en" to "B")
        idle()

        assertEquals(
            titleView(factoryView).text.toString(),
            titleView(recomposedView).text.toString(),
        )
        assertEquals(
            descAboveView(factoryView).visibility,
            descAboveView(recomposedView).visibility,
        )
        assertEquals(
            descBelowView(factoryView).text.toString(),
            descBelowView(recomposedView).text.toString(),
        )
    }

    private fun idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    // Radio layout (vertical): 0 title, 1 descAbove, 2 row(LinearLayout), 3 descBelow.
    private fun titleView(radio: Radio): android.widget.TextView =
        radio.getChildAt(0) as android.widget.TextView

    private fun descAboveView(radio: Radio): android.widget.TextView =
        radio.getChildAt(1) as android.widget.TextView

    private fun descBelowView(radio: Radio): android.widget.TextView =
        radio.getChildAt(3) as android.widget.TextView
}
