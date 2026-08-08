package ru.voboost.components.section

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

@RunWith(RobolectricTestRunner::class)
class SectionFactoryTestUnit {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun factoryBuildsConfiguredSection() {
        val section =
            section(context, Theme.FREE_DARK, Language.EN, mapOf("en" to "Settings")) {
                titleCheckbox(true)
            }
        assertNotNull(section)
    }

    @Test
    fun factoryBuildsSectionWithoutConfig() {
        val section = section(context, Theme.FREE_DARK, Language.EN, mapOf("en" to "Settings"))
        assertNotNull(section)
    }
}
