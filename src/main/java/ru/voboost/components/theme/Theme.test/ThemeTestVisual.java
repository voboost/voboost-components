package ru.voboost.components.theme;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * Theme has no rendering of its own — it is an enum consumed by other components.
 *
 * <p>This class is an EXPLICIT non-rendering exemption: it intentionally does not call
 * {@code captureRoboImage} because {@link Theme} produces no pixels. The enum values,
 * count, and non-empty string representations are asserted here so the visual components
 * that depend on them have a stable contract. Each themable component owns its own
 * Roborazzi capture suite under its own {@code *TestVisual} class.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33})
public class ThemeTestVisual {

    @Test
    public void testThemeEnumExists() {
        assertNotNull("Theme enum should exist", Theme.values());
    }

    @Test
    public void testAllThemeValuesAvailable() {
        assertEquals("Should have 4 theme values", 4, Theme.values().length);
    }

    @Test
    public void testAllThemeValuesHaveNonNullStringRepresentation() {
        for (Theme theme : Theme.values()) {
            assertNotNull("Theme " + theme + " should have non-null value",
                    theme.getValue());
            assertFalse("Theme " + theme + " should have non-empty value",
                    theme.getValue().isEmpty());
        }
    }
}
