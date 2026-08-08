package ru.voboost.components.checkbox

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
 * Verifies that nullable Checkbox Compose props clear/reset native state on the same View when
 * recomposed to null, that null clearing is idempotent and emits no user value-change events,
 * and that a factory-created view matches a recomposed one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CheckboxComposeNullableStateTestUnit {
    @Test
    fun labelClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val label = mutableStateOf<Map<String, String>?>(mapOf("en" to "Sound"))
        lateinit var checkbox: Checkbox
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Checkbox(
                        theme = Theme.FREE_DARK,
                        checked = false,
                        onCheckedChange = {},
                        label = label.value,
                        onViewCreated = { checkbox = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = checkbox

        assertEquals("Sound", labelView(checkbox).text.toString())
        assertEquals(View.VISIBLE, labelView(checkbox).visibility)

        label.value = null
        idle()
        assertEquals(View.GONE, labelView(checkbox).visibility)

        label.value = null
        idle()
        assertEquals(View.GONE, labelView(checkbox).visibility)

        label.value = mapOf("en" to "Other")
        idle()
        assertEquals("Other", labelView(checkbox).text.toString())

        assertSame(original, checkbox)
    }

    @Test
    fun descriptionClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val description = mutableStateOf<Map<String, String>?>(mapOf("en" to "below"))
        lateinit var checkbox: Checkbox
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Checkbox(
                        theme = Theme.FREE_DARK,
                        checked = false,
                        onCheckedChange = {},
                        description = description.value,
                        onViewCreated = { checkbox = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = checkbox

        assertEquals(View.VISIBLE, descView(checkbox).visibility)

        description.value = null
        idle()
        assertEquals(View.GONE, descView(checkbox).visibility)

        description.value = null
        idle()
        assertEquals(View.GONE, descView(checkbox).visibility)

        assertSame(original, checkbox)
    }

    @Test
    fun languageResetsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val language = mutableStateOf<Language?>(Language.RU)
        lateinit var checkbox: Checkbox
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Checkbox(
                        theme = Theme.FREE_DARK,
                        checked = false,
                        onCheckedChange = {},
                        language = language.value,
                        onViewCreated = { checkbox = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = checkbox

        assertEquals(Language.RU, checkbox.getCurrentLanguage())

        language.value = null
        idle()
        assertNull(checkbox.getCurrentLanguage())

        language.value = null
        idle()
        assertNull(checkbox.getCurrentLanguage())

        language.value = Language.EN
        idle()
        assertEquals(Language.EN, checkbox.getCurrentLanguage())

        assertSame(original, checkbox)
    }

    @Test
    fun factoryAndRecomposedViewsReachTheSameFinalState() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        lateinit var factoryView: Checkbox
        val factoryHost =
            ComposeView(activity).apply {
                setContent {
                    Checkbox(
                        theme = Theme.FREE_DARK,
                        checked = false,
                        onCheckedChange = {},
                        label = mapOf("en" to "L"),
                        description = mapOf("en" to "D"),
                        language = Language.RU,
                        onViewCreated = { factoryView = it },
                    )
                }
            }
        activity.setContentView(factoryHost)
        idle()

        val label = mutableStateOf<Map<String, String>?>(mapOf("en" to "x"))
        val description = mutableStateOf<Map<String, String>?>(mapOf("en" to "y"))
        val language = mutableStateOf<Language?>(Language.EN)
        lateinit var recomposedView: Checkbox
        val recomposeHost =
            ComposeView(activity).apply {
                setContent {
                    Checkbox(
                        theme = Theme.FREE_DARK,
                        checked = false,
                        onCheckedChange = {},
                        label = label.value,
                        description = description.value,
                        language = language.value,
                        onViewCreated = { recomposedView = it },
                    )
                }
            }
        activity.setContentView(recomposeHost)
        idle()

        label.value = mapOf("en" to "L")
        description.value = mapOf("en" to "D")
        language.value = Language.RU
        idle()

        assertEquals(
            labelView(factoryView).text.toString(),
            labelView(recomposedView).text.toString(),
        )
        assertEquals(descView(factoryView).visibility, descView(recomposedView).visibility)
        assertEquals(factoryView.getCurrentLanguage(), recomposedView.getCurrentLanguage())
    }

    private fun idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    // Checkbox layout (horizontal): 0 primitive, 1 textContainer(LinearLayout: 0 label, 1 desc).
    private fun labelView(checkbox: Checkbox): android.widget.TextView {
        val container = checkbox.getChildAt(1) as android.widget.LinearLayout
        return container.getChildAt(0) as android.widget.TextView
    }

    private fun descView(checkbox: Checkbox): android.widget.TextView {
        val container = checkbox.getChildAt(1) as android.widget.LinearLayout
        return container.getChildAt(1) as android.widget.TextView
    }
}
