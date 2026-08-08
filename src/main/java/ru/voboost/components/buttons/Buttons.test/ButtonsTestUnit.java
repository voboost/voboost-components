package ru.voboost.components.buttons;

import static org.junit.Assert.*;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import ru.voboost.components.button.ButtonStyle;
import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for Buttons component.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33})
public class ButtonsTestUnit {

    private Context context;
    private Buttons buttons;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        buttons = new Buttons(context);
        buttons.setTheme(Theme.FREE_DARK);
    }

    @Test
    public void testInitialization() {
        assertNotNull("Buttons should be initialized", buttons);
        assertNull("Initial selectedValue should be null", buttons.getSelectedValue());
    }

    @Test
    public void testSetButtons() {
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2")
        );
        buttons.setButtons(configs);
        buttons.setSelectedValue("value2");
        assertEquals("Selected value should be set", "value2", buttons.getSelectedValue());
    }

    @Test
    public void testSetButtonsNull() {
        buttons.setButtons(null);
        assertEquals("Selected value should be null after setButtons(null)", null, buttons.getSelectedValue());
    }

    @Test
    public void testSetButtonsEmpty() {
        buttons.setButtons(Collections.emptyList());
        assertEquals("Selected value should be null after setButtons(empty)", null, buttons.getSelectedValue());
    }

    @Test
    public void testSetSelectedValue() {
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2")
        );
        buttons.setButtons(configs);
        buttons.setSelectedValue("value1");
        assertEquals("Selected value should be value1", "value1", buttons.getSelectedValue());
    }

    @Test
    public void testSetSelectedValueNotInList() {
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2")
        );
        buttons.setButtons(configs);
        buttons.setSelectedValue("value3");
        assertEquals("Selected value should be value3 even if not in list", "value3", buttons.getSelectedValue());
    }

    @Test
    public void testOnValueChangeListener() {
        // Programmatic setSelectedValue MUST NOT fire the listener — only a user tap does.
        final int[] calls = {0};
        final String[] received = {null};
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2")
        );
        buttons.setButtons(configs);
        buttons.setOnValueChangeListener(newValue -> {
            received[0] = newValue;
            calls[0]++;
        });

        buttons.setSelectedValue("value1");

        assertEquals("value1", buttons.getSelectedValue());
        assertEquals("Programmatic setSelectedValue must not fire the listener",
                0, calls[0]);
        assertNull(received[0]);
    }

    @Test
    public void testUserTapFiresListenerOncePerButton() {
        // A DOWN/UP tap on each enabled child Button updates selectedValue and fires the
        // listener exactly once with that button's value.
        final int[] calls = {0};
        final String[] received = {null};
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2"),
                new ButtonConfig("value3", "Text 3")
        );
        buttons.setButtons(configs);
        buttons.setOnValueChangeListener(newValue -> {
            received[0] = newValue;
            calls[0]++;
        });

        layoutButtons(buttons, configs.size());

        for (int i = 0; i < configs.size(); i++) {
            int before = calls[0];
            tap(buttons.buttonViews.get(i));
            assertEquals("Listener fires exactly once per tap", before + 1, calls[0]);
            assertEquals("value" + (i + 1), received[0]);
            assertEquals(configs.get(i).getValue(), buttons.getSelectedValue());
        }
    }

    @Test
    public void testTapOnDisabledButtonDoesNotFireListener() {
        final int[] calls = {0};
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2")
        );
        buttons.setButtons(configs);
        buttons.setOnValueChangeListener(newValue -> calls[0]++);
        buttons.setSelectedValue("value1");

        layoutButtons(buttons, configs.size());

        // Disable the second button, then tap it: no callback, selection unchanged.
        buttons.buttonViews.get(1).setEnabled(false);
        tap(buttons.buttonViews.get(1));

        assertEquals("Disabled button tap must not fire the listener", 0, calls[0]);
        assertEquals("value1", buttons.getSelectedValue());
    }

    private static void layoutButtons(Buttons buttons, int buttonCount) {
        int width = 1000;
        int height = 200;
        buttons.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        buttons.layout(0, 0, width, height);
        // Force each child Button (and its primitive) to lay out so touch hit-testing resolves.
        for (int i = 0; i < buttonCount; i++) {
            View child = buttons.buttonViews.get(i);
            child.layout(child.getLeft(), child.getTop(),
                    child.getLeft() + child.getMeasuredWidth(),
                    child.getTop() + child.getMeasuredHeight());
        }
    }

    private static void tap(View view) {
        float x = view.getWidth() / 2f;
        float y = view.getHeight() / 2f;
        MotionEvent down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, x, y, 0);
        view.dispatchTouchEvent(down);
        view.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
    }

    @Test
    public void testRightText() {
        Map<String, String> rightText = Map.of("en", "Right Text", "ru", "Правый текст");
        buttons.setRightText(rightText);
        buttons.setLanguage(Language.EN);
        assertEquals("Language should be EN after set", Language.EN, buttons.getCurrentLanguage());
        assertNotNull("Buttons should accept rightText without error", buttons);
    }

    @Test
    public void testDescription() {
        Map<String, String> description = Map.of("en", "Description", "ru", "Описание");
        buttons.setDescription(description);
        buttons.setLanguage(Language.EN);
        assertEquals("Language should be EN after set", Language.EN, buttons.getCurrentLanguage());
        assertNotNull("Buttons should accept description without error", buttons);
    }

    @Test
    public void testSetTheme() {
        buttons.setTheme(Theme.FREE_LIGHT);
        assertEquals("Theme should be FREE_LIGHT", Theme.FREE_LIGHT, buttons.getCurrentTheme());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullTheme() {
        buttons.setTheme(null);
    }

    @Test
    public void testAllThemes() {
        for (Theme theme : Theme.values()) {
            buttons.setTheme(theme);
            assertNotNull("Buttons should accept theme: " + theme, buttons);
        }
    }

    @Test
    public void testSetLanguage() {
        buttons.setLanguage(Language.RU);
        assertEquals("Language should be RU", Language.RU, buttons.getCurrentLanguage());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullLanguage() {
        buttons.setLanguage(null);
    }

    @Test
    public void testAllLanguages() {
        for (Language lang : Language.values()) {
            buttons.setLanguage(lang);
            assertNotNull("Buttons should accept language: " + lang, buttons);
        }
    }

    @Test
    public void testNullSafety() {
        // Test that null values don't cause crashes
        buttons.setButtons(null);
        buttons.setRightText(null);
        buttons.setDescription(null);
        buttons.setSelectedValue(null);
        assertNotNull("Buttons should handle null values", buttons);
    }

    @Test
    public void testButtonConfigStyle() {
        ButtonConfig config = new ButtonConfig("value", "Text", ButtonStyle.PRIMARY);
        assertEquals("Style should be PRIMARY", ButtonStyle.PRIMARY, config.getStyle());
    }

    @Test
    public void testButtonConfigDefaultStyle() {
        ButtonConfig config = new ButtonConfig("value", "Text");
        assertEquals("Default style should be SECONDARY", ButtonStyle.SECONDARY, config.getStyle());
    }

    @Test
    public void testLocalization() {
        Map<String, String> rightText = Map.of(
                "en", "English Text",
                "ru", "Русский текст",
                "de", "German Text"
        );
        Map<String, String> description = Map.of(
                "en", "English Description",
                "ru", "Русское описание"
        );

        buttons.setRightText(rightText);
        buttons.setDescription(description);

        buttons.setLanguage(Language.EN);
        buttons.setLanguage(Language.RU);
        buttons.setLanguage(Language.fromCode("de"));

        assertNotNull("Should handle missing language gracefully", buttons);
    }

    @Test
    public void testPerformance_rebuildButtons_reusesViews() {
        // Initial setup with 3 buttons
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2"),
                new ButtonConfig("value3", "Text 3")
        );
        buttons.setButtons(configs);

        // Get reference to first button
        ru.voboost.components.button.Button firstButton = buttons.buttonViews.get(0);

        // Update with same number of buttons - should reuse views
        List<ButtonConfig> newConfigs = Arrays.asList(
                new ButtonConfig("value1", "Updated 1"),
                new ButtonConfig("value2", "Updated 2"),
                new ButtonConfig("value3", "Updated 3")
        );
        buttons.setButtons(newConfigs);

        // Verify that the same button instance is reused
        assertSame("First button should be reused", firstButton, buttons.buttonViews.get(0));
        assertEquals("Button text should be updated", "Updated 1", firstButton.getText());
    }

    @Test
    public void testPerformance_rebuildButtons_handlesSizeIncrease() {
        // Initial setup with 2 buttons
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2")
        );
        buttons.setButtons(configs);

        // Get reference to first button
        ru.voboost.components.button.Button firstButton = buttons.buttonViews.get(0);

        // Update with 4 buttons - should reuse first 2, create 2 new
        List<ButtonConfig> newConfigs = Arrays.asList(
                new ButtonConfig("value1", "Updated 1"),
                new ButtonConfig("value2", "Updated 2"),
                new ButtonConfig("value3", "Text 3"),
                new ButtonConfig("value4", "Text 4")
        );
        buttons.setButtons(newConfigs);

        // Verify that the first button is reused
        assertSame("First button should be reused", firstButton, buttons.buttonViews.get(0));
        assertEquals("Should have 4 buttons", 4, buttons.buttonViews.size());
    }

    @Test
    public void testPerformance_rebuildButtons_handlesSizeDecrease() {
        // Initial setup with 4 buttons
        List<ButtonConfig> configs = Arrays.asList(
                new ButtonConfig("value1", "Text 1"),
                new ButtonConfig("value2", "Text 2"),
                new ButtonConfig("value3", "Text 3"),
                new ButtonConfig("value4", "Text 4")
        );
        buttons.setButtons(configs);

        // Get reference to first button
        ru.voboost.components.button.Button firstButton = buttons.buttonViews.get(0);

        // Update with 2 buttons - should reuse first 2, remove last 2
        List<ButtonConfig> newConfigs = Arrays.asList(
                new ButtonConfig("value1", "Updated 1"),
                new ButtonConfig("value2", "Updated 2")
        );
        buttons.setButtons(newConfigs);

        // Verify that the first button is reused
        assertSame("First button should be reused", firstButton, buttons.buttonViews.get(0));
        assertEquals("Should have 2 buttons", 2, buttons.buttonViews.size());
    }
}
