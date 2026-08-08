package ru.voboost.components.tabs

import android.view.View
import android.view.ViewGroup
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

/** Verifies that Tabs dispatches selection to the latest Compose callback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TabsComposeCallbackLifecycleTestUnit {
    @Test
    fun callbackReplacementKeepsViewAndDeliversOnce() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<(String) -> Unit>({ firstCalls++ })
        lateinit var tabs: Tabs
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Tabs(
                        listOf(
                            TabItem("one", mapOf("en" to "One")),
                            TabItem("two", mapOf("en" to "Two")),
                        ),
                        Language.EN,
                        Theme.FREE_DARK,
                        "one",
                        callback.value,
                    )
                }
            }
        activity.setContentView(composeView)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        tabs = requireNotNull(findTabsOrNull(composeView)) { "Tabs AndroidView was not composed" }
        val originalTabs = tabs

        callback.value = { secondCalls++ }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        tabs.setSelectedValue("two", true)

        assertSame(originalTabs, tabs)
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    private fun findTabsOrNull(view: View): Tabs? {
        if (view is Tabs) {
            return view
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                val tabs = findTabsOrNull(view.getChildAt(index))
                if (tabs != null) {
                    return tabs
                }
            }
        }
        return null
    }
}
