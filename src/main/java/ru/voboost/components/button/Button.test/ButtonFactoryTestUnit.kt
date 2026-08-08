package ru.voboost.components.button

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

@RunWith(RobolectricTestRunner::class)
class ButtonFactoryTestUnit {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun factoryBuildsConfiguredButton() {
        val btn =
            button(context, Theme.FREE_DARK, Language.EN, "OK", ButtonStyle.PRIMARY) {
                boldText(true)
            }
        assertNotNull(btn)
        assertTrue(btn.text == "OK")
    }

    @Test
    fun factoryDefaultsToSecondary() {
        val btn = button(context, Theme.FREE_DARK, Language.EN, "Cancel")
        assertNotNull(btn)
    }
}
