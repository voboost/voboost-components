package ru.voboost.components.select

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
 * Verifies that Select installs a single remembered native value-change listener and always
 * reaches the latest Compose callback after recomposition, without recreating the native View
 * or its listener.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SelectComposeCallbackLifecycleTestUnit {
    @Test
    fun latestCallbackIsReachedWithoutRecreatingListener() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<(String) -> Unit>({ firstCalls++ })
        lateinit var select: Select
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Select(
                        options = listOf(SelectOption("a", mapOf("en" to "A"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = "a",
                        onValueChange = callback.value,
                        onViewCreated = { select = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val originalView = select
        val originalListener = readListener(select)

        callback.value = { secondCalls++ }
        idle()

        // Same View, same native listener instance.
        assertSame(originalView, select)
        assertSame(originalListener, readListener(select))

        // The single listener reaches the latest callback.
        readListener(select)!!.onValueChange("a")
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    @Test
    fun listenerIdentityIsStableAcrossMultipleRecompositions() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val value = mutableStateOf("a")
        lateinit var select: Select
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Select(
                        options = listOf(SelectOption("a", mapOf("en" to "A"))),
                        language = Language.EN,
                        theme = Theme.FREE_DARK,
                        value = value.value,
                        onValueChange = {},
                        onViewCreated = { select = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idle()
        val originalView = select
        val originalListener = readListener(select)

        // Several recompositions must not allocate a new native listener.
        value.value = "a"
        idle()
        assertSame(originalListener, readListener(select))
        value.value = "a"
        idle()
        assertSame(originalListener, readListener(select))

        assertSame(originalView, select)
    }

    private fun idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun readListener(select: Select): Select.OnValueChangeListener? {
        // Select delegates to its SelectPrimitive; the primitive holds the listener.
        val primitiveField = Select::class.java.getDeclaredField("primitive")
        primitiveField.isAccessible = true
        val primitive = primitiveField.get(select)
        val listenerField = primitive.javaClass.getDeclaredField("onValueChangeListener")
        listenerField.isAccessible = true
        return listenerField.get(primitive) as Select.OnValueChangeListener?
    }
}
