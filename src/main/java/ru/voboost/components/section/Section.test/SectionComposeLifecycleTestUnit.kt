package ru.voboost.components.section

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/** Deterministic Compose-to-native Section lifecycle coverage. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SectionComposeLifecycleTestUnit {
    @Test
    fun infoTextHasPriorityThenBlocksAreRevealedAndFinallyCleared() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val singleText = mapOf("en" to "Single")
        val blockText = mapOf("en" to "Block")
        val infoText = mutableStateOf<Map<String, String>?>(singleText)
        val infoBlocks =
            mutableStateOf<List<SectionPopupBlock>?>(
                listOf(SectionPopupBlock(mapOf("en" to "Heading"), blockText)),
            )
        var contentCalls = 0
        lateinit var section: ru.voboost.components.section.Section
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Section(
                        title = mapOf("en" to "Title"),
                        language = Language.EN,
                        theme = Theme.FREE_LIGHT,
                        infoText = infoText.value,
                        infoBlocks = infoBlocks.value,
                        content = { createdSection ->
                            contentCalls++
                            section = createdSection
                        },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()

        assertSame(section, findSection(composeView))
        assertEquals(1, contentCalls)
        assertEquals(singleText, section.popupBlocks!!.single().text)

        infoText.value = null
        idleMainLooper()
        assertEquals(1, contentCalls)
        assertEquals(blockText, section.popupBlocks!!.single().text)
        assertEquals(mapOf("en" to "Heading"), section.popupBlocks!!.single().title)

        infoBlocks.value = null
        idleMainLooper()
        assertEquals(1, contentCalls)
        assertFalse(section.hasPopupText())
        assertTrue(section.popupBlocks == null)
    }

    @Test
    fun titleCheckboxUsesLatestCallbackAndClearsItOnNullAndRelease() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val visible = mutableStateOf(true)
        var firstCalls = 0
        var secondCalls = 0
        val callback = mutableStateOf<((Boolean) -> Unit)?>({ firstCalls++ })
        lateinit var section: ru.voboost.components.section.Section
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    if (visible.value) {
                        Section(
                            title = mapOf("en" to "Title"),
                            language = Language.EN,
                            theme = Theme.FREE_LIGHT,
                            titleChecked = true,
                            onTitleCheckedChange = callback.value,
                            content = { section = it },
                        )
                    }
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val checkbox = findTitleCheckbox(section)

        checkbox.performClick()
        assertEquals(1, firstCalls)
        assertEquals(0, secondCalls)

        callback.value = { secondCalls++ }
        idleMainLooper()
        checkbox.performClick()
        assertEquals(1, firstCalls)
        assertEquals(1, secondCalls)

        callback.value = null
        idleMainLooper()
        checkbox.performClick()
        assertEquals(1, firstCalls)
        assertEquals(1, secondCalls)

        visible.value = false
        idleMainLooper()
        checkbox.performClick()
        assertEquals(1, firstCalls)
        assertEquals(1, secondCalls)
    }

    private fun idleMainLooper() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun findSection(view: View): ru.voboost.components.section.Section? {
        if (view is ru.voboost.components.section.Section) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findSection(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun findTitleCheckbox(
        section: ru.voboost.components.section.Section,
    ): ru.voboost.components.checkbox.Checkbox {
        for (index in 0 until section.childCount) {
            val child = section.getChildAt(index)
            if (
                child is ru.voboost.components.checkbox.Checkbox &&
                !section.children.contains(child)
            ) {
                return child
            }
        }
        error("title-checkbox child not found")
    }
}
