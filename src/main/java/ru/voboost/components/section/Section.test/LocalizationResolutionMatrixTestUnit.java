package ru.voboost.components.section;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import ru.voboost.components.hint.Hint;
import ru.voboost.components.i18n.Language;
import ru.voboost.components.tabs.TabItem;
import ru.voboost.components.text.Text;

@RunWith(RobolectricTestRunner.class)
public class LocalizationResolutionMatrixTestUnit {

    @Test
    public void exactLanguageWinsAcrossLocalizedComponents() throws Exception {
        LinkedHashMap<String, String> strings = new LinkedHashMap<>();
        strings.put("ru", "Первый");
        strings.put("en", "Exact");
        LinkedHashMap<Language, String> textLabels = new LinkedHashMap<>();
        textLabels.put(Language.RU, "Первый");
        textLabels.put(Language.EN, "Exact");

        assertMatrix("Exact", Language.EN, strings, textLabels);
    }

    @Test
    public void missingLanguageUsesFirstStableValueAcrossLocalizedComponents() throws Exception {
        LinkedHashMap<String, String> strings = new LinkedHashMap<>();
        strings.put("ru", "Первый");
        strings.put("de", "Second");
        LinkedHashMap<Language, String> textLabels = new LinkedHashMap<>();
        textLabels.put(Language.RU, "Первый");

        assertMatrix("Первый", Language.EN, strings, textLabels);
    }

    @Test
    public void nullExactFallsBackToFirstNonNullAcrossLocalizedComponents() throws Exception {
        LinkedHashMap<String, String> strings = new LinkedHashMap<>();
        strings.put("ru", null);
        strings.put("en", "English");
        LinkedHashMap<Language, String> textLabels = new LinkedHashMap<>();
        textLabels.put(Language.RU, null);
        textLabels.put(Language.EN, "English");

        assertMatrix("English", Language.RU, strings, textLabels);
    }

    @Test
    public void exactEmptyStringRemainsExactAcrossLocalizedComponents() throws Exception {
        LinkedHashMap<String, String> strings = new LinkedHashMap<>();
        strings.put("ru", "Первый");
        strings.put("en", "");
        LinkedHashMap<Language, String> textLabels = new LinkedHashMap<>();
        textLabels.put(Language.RU, "Первый");
        textLabels.put(Language.EN, "");

        assertMatrix("", Language.EN, strings, textLabels);
    }

    @Test
    public void unsetLanguageUsesFirstStableValueWhereSupported() throws Exception {
        LinkedHashMap<String, String> strings = new LinkedHashMap<>();
        strings.put("ru", "Первый");
        strings.put("en", "English");
        LinkedHashMap<Language, String> textLabels = new LinkedHashMap<>();
        textLabels.put(Language.RU, "Первый");
        textLabels.put(Language.EN, "English");

        assertMatrix("Первый", null, strings, textLabels);
    }

    @Test
    public void languageSwitchReplacesPriorExactResultAcrossLocalizedComponents() throws Exception {
        LinkedHashMap<String, String> strings = new LinkedHashMap<>();
        strings.put("en", "English");
        strings.put("ru", "Русский");
        LinkedHashMap<Language, String> textLabels = new LinkedHashMap<>();
        textLabels.put(Language.EN, "English");
        textLabels.put(Language.RU, "Русский");
        Context context = RuntimeEnvironment.getApplication();

        Text text = new Text(context);
        text.setText(textLabels);
        text.setLanguage(Language.EN);
        assertEquals("English", text.getText().toString());
        text.setLanguage(Language.RU);
        assertEquals("Русский", text.getText().toString());

        Hint hint = new Hint(context);
        hint.setText(strings);
        hint.setLanguage(Language.EN);
        assertEquals("English", hintText(hint));
        hint.setLanguage(Language.RU);
        assertEquals("Русский", hintText(hint));

        Section section = new Section(context);
        section.setTitle(strings);
        section.setLanguage(Language.EN);
        assertEquals("English", section.getTitleText());
        section.setLanguage(Language.RU);
        assertEquals("Русский", section.getTitleText());

        TabItem tab = new TabItem("internal-id", strings);
        assertEquals("English", tab.getText("en"));
        assertEquals("Русский", tab.getText("ru"));

        SectionPopup popup = new SectionPopup(context);
        popup.setLanguage(Language.EN);
        assertEquals("English", popupText(popup, strings));
        popup.setLanguage(Language.RU);
        assertEquals("Русский", popupText(popup, strings));
    }

    @Test
    public void emptyContentClearsOrUsesNamedRequiredInputException() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        Text text = new Text(context);
        text.setText("Old");
        text.setText(java.util.Collections.emptyMap());
        assertEquals("", text.getText().toString());

        Hint hint = new Hint(context);
        hint.setText(Map.of("en", "Old"));
        hint.setText(null);
        assertEquals("", hintText(hint));

        Section section = new Section(context);
        try {
            section.setTitle(java.util.Collections.emptyMap());
            fail("Section title is required");
        } catch (IllegalArgumentException expected) {
            // Named required-title exception.
        }
        try {
            new TabItem("id", java.util.Collections.emptyMap());
            fail("TabItem labels are required");
        } catch (IllegalArgumentException expected) {
            // Named required-label exception.
        }
        try {
            new ru.voboost.components.text.TextData(
                    "id", java.util.Collections.emptyMap());
            fail("TextData labels are required");
        } catch (IllegalArgumentException expected) {
            // Named required-label exception.
        }

        SectionPopup popup = new SectionPopup(context);
        assertEquals("", popupText(popup, java.util.Collections.emptyMap()));
    }

    private static void assertMatrix(
            String expected,
            Language language,
            Map<String, String> strings,
            Map<Language, String> textLabels) throws Exception {
        Context context = RuntimeEnvironment.getApplication();

        Text text = new Text(context);
        if (language != null) {
            text.setLanguage(language);
        }
        text.setText(textLabels);
        assertEquals(expected, text.getText().toString());

        Hint hint = new Hint(context);
        if (language != null) {
            hint.setLanguage(language);
        }
        hint.setText(strings);
        assertEquals(expected, hintText(hint));

        Section section = new Section(context);
        section.setTitle(strings);
        if (language != null) {
            section.setLanguage(language);
        }
        assertEquals(expected, section.getTitleText());

        TabItem tab = new TabItem("internal-id", strings);
        assertEquals(expected, tab.getText(language != null ? language.getCode() : null));

        SectionPopup popup = new SectionPopup(context);
        if (language != null) {
            popup.setLanguage(language);
        }
        assertEquals(expected, popupText(popup, strings));
    }

    private static String hintText(Hint hint) throws Exception {
        Method method = Hint.class.getDeclaredMethod("getDisplayTextForTest");
        method.setAccessible(true);
        return (String) method.invoke(hint);
    }

    private static String popupText(SectionPopup popup, Map<String, String> strings)
            throws Exception {
        Method method = SectionPopup.class.getDeclaredMethod("localized", Map.class);
        method.setAccessible(true);
        return (String) method.invoke(popup, strings);
    }
}
