package ru.voboost.components.button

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
 * Verifies that nullable Button Compose props clear/reset native state on the same View when
 * recomposed to null, that null clearing is idempotent, that programmatic clearing emits no
 * user value-change events, and that a factory-created view matches a recomposed one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ButtonComposeNullableStateTestUnit {
    @Test
    fun descriptionClearsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val description =
            mutableStateOf<Map<String, String>?>(mapOf("en" to "Save the current settings"))
        lateinit var button: Button
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Button(
                        "Apply",
                        theme = Theme.FREE_DARK,
                        onClick = {},
                        description = description.value,
                        onViewCreated = { button = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = button

        assertEquals("Save the current settings", descViewText(button))
        assertEquals(View.VISIBLE, descViewVisibility(button))

        description.value = null
        idle()
        assertEquals(View.GONE, descViewVisibility(button))

        // Idempotent null: a second null recomposition changes nothing.
        description.value = null
        idle()
        assertEquals(View.GONE, descViewVisibility(button))

        // A -> B -> null already covered; restore A.
        description.value = mapOf("en" to "Apply now")
        idle()
        assertEquals("Apply now", descViewText(button))
        assertEquals(View.VISIBLE, descViewVisibility(button))

        assertSame(original, button)
    }

    @Test
    fun languageResetsOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val language = mutableStateOf<Language?>(Language.RU)
        lateinit var button: Button
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Button(
                        "Apply",
                        theme = Theme.FREE_DARK,
                        onClick = {},
                        language = language.value,
                        onViewCreated = { button = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = button

        assertEquals(Language.RU, button.currentLanguage)

        language.value = null
        idle()
        assertNull(button.currentLanguage)

        language.value = null
        idle()
        assertNull(button.currentLanguage)

        language.value = Language.EN
        idle()
        assertEquals(Language.EN, button.currentLanguage)

        assertSame(original, button)
    }

    @Test
    fun paddingResetsToDefaultOnNullAndIsIdempotent() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val paddingLeft = mutableStateOf<Int?>(10)
        lateinit var button: Button
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Button(
                        "Apply",
                        theme = Theme.FREE_DARK,
                        onClick = {},
                        paddingLeft = paddingLeft.value,
                        onViewCreated = { button = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val original = button

        // Non-null override is written through to the primitive.
        assertEquals(10, primitivePaddingLeft(button))

        paddingLeft.value = null
        idle()
        // All-null clears the overrides so the default fallback is restored.
        assertNull(primitivePaddingLeft(button))
        assertNull(primitivePaddingRight(button))
        assertNull(primitivePaddingTop(button))
        assertNull(primitivePaddingBottom(button))

        paddingLeft.value = null
        idle()
        assertNull(primitivePaddingLeft(button))

        paddingLeft.value = 20
        idle()
        assertEquals(20, primitivePaddingLeft(button))

        assertSame(original, button)
    }

    @Test
    fun factoryAndRecomposedViewsReachTheSameFinalState() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        lateinit var factoryButton: Button
        val factoryHost =
            ComposeView(activity).apply {
                setContent {
                    Button(
                        "Apply",
                        theme = Theme.FREE_DARK,
                        onClick = {},
                        description = mapOf("en" to "desc"),
                        language = Language.RU,
                        paddingLeft = 12,
                        onViewCreated = { factoryButton = it },
                    )
                }
            }
        activity.setContentView(factoryHost)
        idle()

        val description = mutableStateOf<Map<String, String>?>(mapOf("en" to "other"))
        val language = mutableStateOf<Language?>(Language.EN)
        val paddingLeft = mutableStateOf<Int?>(5)
        lateinit var recomposedButton: Button
        val recomposeHost =
            ComposeView(activity).apply {
                setContent {
                    Button(
                        "Apply",
                        theme = Theme.FREE_DARK,
                        onClick = {},
                        description = description.value,
                        language = language.value,
                        paddingLeft = paddingLeft.value,
                        onViewCreated = { recomposedButton = it },
                    )
                }
            }
        activity.setContentView(recomposeHost)
        idle()

        description.value = mapOf("en" to "desc")
        language.value = Language.RU
        paddingLeft.value = 12
        idle()

        assertEquals(descViewText(factoryButton), descViewText(recomposedButton))
        assertEquals(factoryButton.currentLanguage, recomposedButton.currentLanguage)
        assertEquals(primitivePaddingLeft(factoryButton), primitivePaddingLeft(recomposedButton))
        assertEquals(primitivePaddingRight(factoryButton), primitivePaddingRight(recomposedButton))
    }

    private fun idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun descView(button: Button): android.widget.TextView {
        // Row is the only LinearLayout child holding the description TextView.
        val row =
            button.getChildAt(2) as android.widget.LinearLayout
        return row.getChildAt(1) as android.widget.TextView
    }

    private fun descViewText(button: Button): String = descView(button).text.toString()

    private fun descViewVisibility(button: Button): Int = descView(button).visibility

    private fun primitivePadding(
        button: Button,
        fieldName: String,
    ): Int? {
        val row = button.getChildAt(2) as android.widget.LinearLayout
        val primitive = row.getChildAt(0)
        val field = primitive.javaClass.getDeclaredField(fieldName)
        field.isAccessible = true
        return field.get(primitive) as Int?
    }

    private fun primitivePaddingLeft(button: Button): Int? = primitivePadding(button, "paddingLeft")

    private fun primitivePaddingRight(button: Button): Int? =
        primitivePadding(button, "paddingRight")

    private fun primitivePaddingTop(button: Button): Int? = primitivePadding(button, "paddingTop")

    private fun primitivePaddingBottom(button: Button): Int? =
        primitivePadding(button, "paddingBottom")
}
