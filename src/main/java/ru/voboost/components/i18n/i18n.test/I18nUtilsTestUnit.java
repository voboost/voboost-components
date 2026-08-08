package ru.voboost.components.i18n;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Map;

public class I18nUtilsTestUnit {

    @Test
    public void testGetLocalizedString_withValidLanguage_returnsCorrectString() {
        Map<String, String> strings = Map.of("en", "Hello", "ru", "Привет");
        assertEquals("Hello", I18nUtils.getLocalizedString(strings, Language.EN, ""));
        assertEquals("Привет", I18nUtils.getLocalizedString(strings, Language.RU, ""));
    }

    @Test
    public void testGetLocalizedString_withMissingLanguage_returnsFirstStableValue() {
        Map<String, String> strings = new java.util.LinkedHashMap<>();
        strings.put("en", "Hello");
        strings.put("de", "Hallo");
        assertEquals("Hello", I18nUtils.getLocalizedString(strings, Language.RU, "default"));
    }

    @Test
    public void testGetLocalizedString_withNullMap_returnsDefault() {
        assertEquals("default", I18nUtils.getLocalizedString(null, Language.EN, "default"));
    }

    @Test
    public void testGetLocalizedString_withNullLanguage_returnsDefault() {
        Map<String, String> strings = Map.of("en", "Hello");
        assertEquals("default", I18nUtils.getLocalizedString(strings, null, "default"));
    }

    @Test
    public void testGetLocalizedString_skipsNullFallbackButPreservesExactEmpty() {
        Map<String, String> fallbackStrings = new java.util.LinkedHashMap<>();
        fallbackStrings.put("de", null);
        fallbackStrings.put("ru", "Первый non-null");
        Map<String, String> exactEmpty = new java.util.LinkedHashMap<>();
        exactEmpty.put("ru", "Русский");
        exactEmpty.put("en", "");
        Map<String, String> allNull = new java.util.LinkedHashMap<>();
        allNull.put("de", null);

        assertEquals("Первый non-null",
                I18nUtils.getLocalizedString(fallbackStrings, Language.EN, "default"));
        assertEquals("", I18nUtils.getLocalizedString(exactEmpty, Language.EN, "default"));
        assertEquals("default",
                I18nUtils.getLocalizedString(allNull, Language.EN, "default"));
    }
}
