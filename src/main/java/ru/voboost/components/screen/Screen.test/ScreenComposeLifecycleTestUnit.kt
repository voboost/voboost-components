package ru.voboost.components.screen

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import ru.voboost.components.i18n.Language
import ru.voboost.components.panel.Panel
import ru.voboost.components.tabs.TabItem
import ru.voboost.components.tabs.Tabs
import ru.voboost.components.theme.Theme

/** Deterministic Compose-to-native Screen lifecycle coverage. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ScreenComposeLifecycleTestUnit {
    @Test
    fun firstCompositionAppliesThemeAndLanguageOnceToTabsAndPanel() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val panel = CountingPanel(activity)
        lateinit var nativeTabs: CountingTabs
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    ScreenContent(
                        tabs = testTabs(),
                        panels = arrayOf(panel),
                        selectedTab = "one",
                        onTabSelected = {},
                        theme = Theme.FREE_LIGHT,
                        language = Language.EN,
                        offsetX = 175,
                        offsetY = 50,
                        gapX = 0,
                        screenLiftState = 2,
                        onScreenLift = null,
                        onScreenReady = null,
                        screenFactory = { Screen(it) },
                        tabsFactory = { CountingTabs(it).also { tabs -> nativeTabs = tabs } },
                    )
                }
            }

        activity.setContentView(composeView)
        idleMainLooper()

        assertEquals(1, nativeTabs.themeCalls)
        assertEquals(1, nativeTabs.languageCalls)
        assertEquals(1, nativeTabs.itemsCalls)
        assertEquals(1, nativeTabs.selectionCalls)
        assertEquals(1, nativeTabs.listenerCalls)
        assertEquals(1, panel.themeCalls)
        assertEquals(1, panel.languageCalls)
    }

    @Test
    fun initialRenderAndPanelReplacementKeepSelectionAndHierarchyAligned() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val first = Panel(activity)
        val second = Panel(activity)
        val replacementFirst = Panel(activity)
        val replacementSecond = Panel(activity)
        val panels = mutableStateOf(arrayOf(first, second))
        lateinit var screen: ru.voboost.components.screen.Screen
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Screen(
                        tabs = testTabs(),
                        panels = panels.value,
                        selectedTab = "two",
                        onTabSelected = {},
                        theme = Theme.FREE_LIGHT,
                        language = Language.EN,
                        onScreenReady = { screen = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()

        assertSame(second, screen.activePanel)
        assertEquals(1, screen.tabs.selectedIndex)
        assertSame(screen, screen.getPanelWrapper(1).parent)

        val staleWrapper = screen.getPanelWrapper(1)
        panels.value = arrayOf(replacementFirst, replacementSecond)
        idleMainLooper()

        assertSame(replacementSecond, screen.activePanel)
        assertNull(staleWrapper.parent)
        assertNull(second.parent)
        assertSame(screen, screen.getPanelWrapper(1).parent)
    }

    @Test
    fun recompositionUsesLatestCallbacksAndClearsNullableLiftListener() {
        firstTabCalls = 0
        secondTabCalls = 0
        firstLiftCalls = 0
        secondLiftCalls = 0
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val tabCallback = mutableStateOf<(String) -> Unit>({ firstTabCalls++ })
        val liftCallback = mutableStateOf<((Int) -> Unit)?>({ firstLiftCalls++ })
        val panels = arrayOf(Panel(activity), Panel(activity))
        lateinit var screen: ru.voboost.components.screen.Screen
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Screen(
                        tabs = testTabs(),
                        panels = panels,
                        selectedTab = "one",
                        onTabSelected = tabCallback.value,
                        theme = Theme.FREE_LIGHT,
                        language = Language.EN,
                        onScreenLift = liftCallback.value,
                        onScreenReady = { screen = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()

        tabCallback.value = { secondTabCalls++ }
        liftCallback.value = { secondLiftCalls++ }
        idleMainLooper()
        screen.tabs.setSelectedValue("two", true)
        screen.onScreenLift(Screen.SCREEN_LOWERED)

        assertEquals(0, firstTabCalls)
        assertEquals(1, secondTabCalls)
        assertEquals(0, firstLiftCalls)
        assertEquals(1, secondLiftCalls)

        liftCallback.value = null
        idleMainLooper()
        screen.onScreenLift(Screen.SCREEN_RAISED)
        assertEquals(1, secondLiftCalls)
    }

    @Test
    fun disposalDetachesListenersTabsAndPanels() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val visible = mutableStateOf(true)
        val panel = Panel(activity)
        var tabCallbackCalls = 0
        lateinit var screen: ru.voboost.components.screen.Screen
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    if (visible.value) {
                        Screen(
                            tabs = testTabs(),
                            panels = arrayOf(panel),
                            selectedTab = "one",
                            onTabSelected = { tabCallbackCalls++ },
                            theme = Theme.FREE_LIGHT,
                            language = Language.EN,
                            onScreenReady = { screen = it },
                        )
                    }
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        assertTrue(findScreenOrNull(composeView) != null)
        val detachedTabs = screen.tabs

        visible.value = false
        idleMainLooper()

        assertNull(screen.tabs)
        assertNull(screen.panels)
        assertNull(panel.parent)
        assertFalse(screen.hasOnClickListeners())

        detachedTabs.setSelectedValue("two", true)
        assertEquals(0, tabCallbackCalls)
        assertNull(screen.activePanel)
    }

    private fun testTabs() =
        listOf(
            TabItem("one", mapOf("en" to "One")),
            TabItem("two", mapOf("en" to "Two")),
        )

    private fun idleMainLooper() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun findScreenOrNull(view: View): ru.voboost.components.screen.Screen? {
        if (view is ru.voboost.components.screen.Screen) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findScreenOrNull(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private class CountingPanel(context: android.content.Context) : Panel(context) {
        var themeCalls = 0
        var languageCalls = 0

        override fun setTheme(theme: Theme) {
            themeCalls++
            super.setTheme(theme)
        }

        override fun setLanguage(language: Language) {
            languageCalls++
            super.setLanguage(language)
        }
    }

    private class CountingTabs(context: android.content.Context) : Tabs(context) {
        var themeCalls = 0
        var languageCalls = 0
        var itemsCalls = 0
        var selectionCalls = 0
        var listenerCalls = 0

        override fun setTheme(theme: Theme) {
            themeCalls++
            super.setTheme(theme)
        }

        override fun setLanguage(language: Language) {
            languageCalls++
            super.setLanguage(language)
        }

        override fun setItems(items: List<TabItem>) {
            itemsCalls++
            super.setItems(items)
        }

        override fun setSelectedValue(
            value: String,
            triggerCallback: Boolean,
        ) {
            selectionCalls++
            super.setSelectedValue(value, triggerCallback)
        }

        override fun setOnValueChangeListener(listener: OnValueChangeListener?) {
            listenerCalls++
            super.setOnValueChangeListener(listener)
        }
    }

    companion object {
        private var firstTabCalls = 0
        private var secondTabCalls = 0
        private var firstLiftCalls = 0
        private var secondLiftCalls = 0
    }
}
