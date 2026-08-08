package ru.voboost.components.radio

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

@RunWith(RobolectricTestRunner::class)
class RadioFactoryTestUnit {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val buttons =
        listOf(
            RadioButton("a", mapOf("en" to "A")),
            RadioButton("b", mapOf("en" to "B")),
        )

    @Test
    fun factoryBuildsConfiguredRadio() {
        val radio =
            radio(context, Theme.FREE_LIGHT, Language.EN, buttons, "a") {
                title(mapOf("en" to "Select"))
            }
        assertNotNull(radio)
        assertEquals("a", radio.selectedValue)
    }

    @Test
    fun factoryBuildsRadioWithoutTitle() {
        val radio = radio(context, Theme.FREE_LIGHT, Language.EN, buttons, "b")
        assertNotNull(radio)
        assertEquals("b", radio.selectedValue)
    }
}
