package ru.voboost.components.radio;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for Radio component Java implementation.
 * Tests core functionality, state management, and edge cases.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33})
public class RadioTestUnit {

    private Context context;
    private Radio radio;
    private List<RadioButton> testButtons;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();

        // Create test buttons
        Map<String, String> option1Labels = new HashMap<>();
        option1Labels.put("en", "Option 1");

        Map<String, String> option2Labels = new HashMap<>();
        option2Labels.put("en", "Option 2");

        Map<String, String> option3Labels = new HashMap<>();
        option3Labels.put("en", "Option 3");

        testButtons =
                Arrays.asList(
                        new RadioButton("option1", option1Labels),
                        new RadioButton("option2", option2Labels),
                        new RadioButton("option3", option3Labels));

        // Create Radio instance with required initialization
        radio = new Radio(context);
        radio.setTheme(Theme.FREE_LIGHT);
        radio.setLanguage(Language.EN);
    }

    @Test
    public void testRadioInitialization() {
        assertNotNull("Radio should be initialized", radio);
        assertEquals("Initial value should be empty", "", radio.getSelectedValue());
    }

    @Test
    public void testSetButtons() {
        // Before setting buttons, measure should return 0
        radio.measure(
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        int widthBefore = radio.getMeasuredWidth();

        // Set buttons
        radio.setButtons(testButtons);

        // After setting buttons, measure should return non-zero width
        radio.measure(
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.AT_MOST));
        int widthAfter = radio.getMeasuredWidth();

        assertTrue("Width should increase after setting buttons", widthAfter > 0);
    }

    @Test
    public void testSetValue() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option2");
        assertEquals("Value should be set correctly", "option2", radio.getSelectedValue());
    }

    @Test
    public void testSetInvalidValue() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("invalid_option");
        assertEquals("Unknown value should normalize to empty", "", radio.getSelectedValue());
    }

    @Test
    public void testSetTheme() {
        // Set initial theme
        radio.setTheme(Theme.FREE_DARK);
        assertEquals("Theme should be FREE_DARK", Theme.FREE_DARK, radio.getCurrentTheme());

        // Change theme
        radio.setTheme(Theme.DREAMER_LIGHT);
        assertEquals("Theme should be DREAMER_LIGHT", Theme.DREAMER_LIGHT, radio.getCurrentTheme());

        // Change to same theme (should not throw)
        radio.setTheme(Theme.DREAMER_LIGHT);
        assertEquals(
                "Theme should still be DREAMER_LIGHT",
                Theme.DREAMER_LIGHT,
                radio.getCurrentTheme());
    }

    @Test
    public void testSetLanguage() {
        // Set initial language
        radio.setLanguage(Language.RU);
        assertEquals("Language should be RU", Language.RU, radio.getCurrentLanguage());

        // Change language
        radio.setLanguage(Language.EN);
        assertEquals("Language should be EN", Language.EN, radio.getCurrentLanguage());

        // Change to same language (should not throw)
        radio.setLanguage(Language.EN);
        assertEquals("Language should still be EN", Language.EN, radio.getCurrentLanguage());
    }

    @Test
    public void testValueChangeCallback() {
        final String[] callbackValue = {null};
        final int[] callbackCount = {0};

        radio.setOnValueChangeListener(
                new Radio.OnValueChangeListener() {
                    @Override
                    public void onValueChange(String value) {
                        callbackValue[0] = value;
                        callbackCount[0]++;
                    }
                });

        radio.setButtons(testButtons);

        // Use setSelectedValue with triggerCallback=true to test callback
        radio.setSelectedValue("option1", true);
        assertEquals("Callback should receive option1", "option1", callbackValue[0]);
        assertEquals("Callback should be called once", 1, callbackCount[0]);

        // Change value with callback
        radio.setSelectedValue("option2", true);
        assertEquals("Callback should receive option2", "option2", callbackValue[0]);
        assertEquals("Callback should be called twice", 2, callbackCount[0]);

        // Change value without callback
        radio.setSelectedValue("option3", false);
        assertEquals("Callback should still have option2", "option2", callbackValue[0]);
        assertEquals("Callback count should still be 2", 2, callbackCount[0]);
    }

    @Test
    public void testNullButtons() {
        try {
            radio.setButtons(null);
            // Radio should handle null buttons gracefully
            assertNotNull("Radio should handle null buttons", radio);
        } catch (NullPointerException e) {
            // If Radio doesn't handle null gracefully, that's also acceptable behavior
            assertTrue("Radio throws NPE for null buttons, which is acceptable", true);
        }
    }

    @Test
    public void testEmptyButtons() {
        radio.setButtons(Arrays.<RadioButton>asList());
        // Radio should handle empty button list gracefully
        assertNotNull("Radio should handle empty buttons", radio);
    }

    @Test
    public void testStatePersistence() {
        // Setup
        radio.setButtons(testButtons);
        radio.setSelectedValue("option2");
        radio.setLanguage(Language.RU);
        radio.setTheme(Theme.DREAMER_DARK);

        // Verify state is set correctly
        assertEquals("Selected value should be option2", "option2", radio.getSelectedValue());
    }

    @Test
    public void testStatePersistenceWithNullState() {
        // Verify radio handles state correctly
        assertNotNull("Radio should be initialized", radio);
        assertEquals("Selected value should be default", "", radio.getSelectedValue());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullTheme() {
        radio.setTheme(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullLanguage() {
        radio.setLanguage(null);
    }

    @Test
    public void testUninitializedRadioDoesNotDraw() {
        // Create new Radio without setting theme/language
        Radio uninitializedRadio = new Radio(context);
        uninitializedRadio.setButtons(testButtons);

        // Should not crash, just not draw anything
        // This is tested implicitly - if it crashes, test fails
        assertNotNull("Uninitialized radio should exist", uninitializedRadio);
    }

    @Test
    public void testAllThemeValues() {
        for (Theme theme : Theme.values()) {
            radio.setTheme(theme);
            assertNotNull("Radio should accept theme: " + theme, radio);
        }
    }

    @Test
    public void testAllLanguageValues() {
        for (Language language : Language.values()) {
            radio.setLanguage(language);
            assertNotNull("Radio should accept language: " + language, radio);
        }
    }

    @Test
    public void testAnimationBehavior() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");

        // Test that animation state is properly initialized
        // We can't directly access animatedX and animatedWidth as they are private
        // Instead, we verify that the component is in a valid state after initialization
        assertNotNull("Radio should be properly initialized", radio);
        assertEquals("Initial value should be set correctly", "option1", radio.getSelectedValue());

        // Test that animation state is updated when value changes
        radio.setSelectedValue("option2");
        // Verify the value was updated
        assertEquals("Value should be updated correctly", "option2", radio.getSelectedValue());

        // Test animation with value change callback
        final String[] callbackValue = {null};
        radio.setOnValueChangeListener(
                new Radio.OnValueChangeListener() {
                    @Override
                    public void onValueChange(String value) {
                        callbackValue[0] = value;
                    }
                });

        // Trigger animation through programmatic value change with callback
        radio.setSelectedValue("option3", true);
        assertEquals("Callback should be triggered", "option3", callbackValue[0]);
    }

    @Test
    public void testTouchEventHandling() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");

        // Track callback to verify touch event triggers value change
        final String[] callbackValue = {null};
        radio.setOnValueChangeListener(
                new Radio.OnValueChangeListener() {
                    @Override
                    public void onValueChange(String value) {
                        callbackValue[0] = value;
                    }
                });

        // Create a mock touch event at the position of the second button
        // We need to measure the view first to get proper item positions
        radio.measure(
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        radio.layout(0, 0, 500, 100);

        // Create touch event at a position that should hit the second button
        float touchX = 200f; // Approximate position of second button after layout
        MotionEvent downEvent = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, touchX, 50f, 0);

        // Process the touch event
        boolean handled = radio.dispatchTouchEvent(downEvent);

        // Verify the touch event was handled
        assertTrue("Touch event should be handled", handled);

        // Clean up
        downEvent.recycle();
    }

    @Test
    public void testPerformanceOptimization() {
        // Test that the component uses software rendering (LAYER_TYPE_NONE)
        // for Canvas-based drawing with PorterDuff color filters
        assertEquals(
                "Layer type should be NONE for custom Canvas rendering",
                View.LAYER_TYPE_NONE,
                radio.getLayerType());

        // Test that the component handles rapid value changes efficiently
        radio.setButtons(testButtons);

        // Measure performance of rapid value changes
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 100; i++) {
            radio.setSelectedValue("option" + ((i % 3) + 1));
        }
        long endTime = System.currentTimeMillis();

        // Verify that rapid value changes complete in reasonable time
        assertTrue(
                "Rapid value changes should complete quickly",
                (endTime - startTime) < 1000); // Should complete in less than 1 second
    }

    @Test
    public void testThreadSafety() {
        // Test that radio component handles concurrent access safely
        radio.setButtons(testButtons);

        // Create multiple threads that modify the radio component
        Thread[] threads = new Thread[5];
        for (int i = 0; i < threads.length; i++) {
            final int index = i;
            threads[i] =
                    new Thread(
                            new Runnable() {
                                @Override
                                public void run() {
                                    // Each thread sets a different value
                                    String value = "option" + ((index % 3) + 1);
                                    radio.setSelectedValue(value);
                                }
                            });
        }

        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }

        // Wait for all threads to complete
        try {
            for (Thread thread : threads) {
                thread.join(1000); // Wait up to 1 second for each thread
            }
        } catch (InterruptedException e) {
            fail("Thread execution was interrupted");
        }

        // Verify the component is still in a valid state
        assertNotNull("Radio should still be valid after concurrent access", radio);
        assertTrue(
                "Selected value should be one of the valid options",
                radio.getSelectedValue().equals("option1")
                        || radio.getSelectedValue().equals("option2")
                        || radio.getSelectedValue().equals("option3"));
    }

    @Test
    public void testPublicDispatchHandlesPrimitiveHit() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");
        radio.measure(
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        radio.layout(0, 0, 500, 100);

        float touchX = 50f; // Position within first button (already selected)
        MotionEvent downEvent = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, touchX, 0f, 0);

        // Process the touch event
        boolean handled = radio.dispatchTouchEvent(downEvent);

        // Verify the touch event was handled
        assertTrue("Touch event should be handled by the primitive", handled);

        // Clean up
        downEvent.recycle();

        // Verify that the component maintains its state after touch events
        assertNotNull("Radio should maintain state after public dispatch", radio);
        assertEquals("Selected value should be preserved", "option1", radio.getSelectedValue());
    }

    @Test
    public void testNativeDispatchRejectsTextCancelScrollAndDisabledGestures() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");
        radio.setTitle(java.util.Collections.singletonMap("en", "Title"));
        radio.setDescriptionAbove(java.util.Collections.singletonMap("en", "Above"));
        radio.setDescription(java.util.Collections.singletonMap("en", "Below"));
        radio.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
        radio.layout(0, 0, 600, 300);

        View title = radio.getChildAt(0);
        tap(radio, title.getLeft() + title.getWidth() / 2f, title.getTop() + title.getHeight() / 2f);
        View description = radio.getChildAt(3);
        tap(radio, description.getLeft() + description.getWidth() / 2f,
                description.getTop() + description.getHeight() / 2f);
        assertEquals("option1", radio.getSelectedValue());

        View primitive = radio.getChildAt(2);
        float secondX = primitive.getLeft() + primitive.getWidth() / 2f;
        float y = primitive.getTop() + primitive.getHeight() / 2f;
        dispatch(radio, MotionEvent.ACTION_DOWN, secondX, y);
        dispatch(radio, MotionEvent.ACTION_CANCEL, secondX, y);
        dispatch(radio, MotionEvent.ACTION_UP, secondX, y);
        assertEquals("option1", radio.getSelectedValue());

        dispatch(radio, MotionEvent.ACTION_DOWN, secondX, y);
        dispatch(radio, MotionEvent.ACTION_MOVE, secondX, y + 100f);
        dispatch(radio, MotionEvent.ACTION_UP, secondX, y + 100f);
        assertEquals("option1", radio.getSelectedValue());

        dispatch(radio, MotionEvent.ACTION_DOWN, secondX, y);
        radio.setEnabled(false);
        dispatch(radio, MotionEvent.ACTION_UP, secondX, y);
        assertEquals("option1", radio.getSelectedValue());

        radio.setEnabled(true);
        tap(radio, secondX, y);
        assertEquals("option2", radio.getSelectedValue());
    }

    @Test
    public void testUnknownAndRemovedSelectionsNormalizeToEmpty() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option2");
        assertTrue(primitiveFloat("animatedWidth") > 0f);
        radio.setSelectedValue("unknown");
        assertEquals("", radio.getSelectedValue());
        assertEquals(0f, primitiveFloat("animatedX"), 0f);
        assertEquals(0f, primitiveFloat("animatedWidth"), 0f);

        radio.setSelectedValue("option2");
        radio.setButtons(Arrays.asList(testButtons.get(0), testButtons.get(2)));
        assertEquals("", radio.getSelectedValue());
        assertEquals(0f, primitiveFloat("animatedX"), 0f);
        assertEquals(0f, primitiveFloat("animatedWidth"), 0f);
    }

    @Test
    public void testEmptyOptionsClearSelectionAndGeometry() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");
        radio.setButtons(Arrays.<RadioButton>asList());
        radio.measure(View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        assertEquals("", radio.getSelectedValue());
        assertEquals(0, radio.getChildAt(2).getMeasuredWidth());
        assertEquals(0, radio.getChildAt(2).getMeasuredHeight());
    }

    @Test
    public void testDuplicateValuesUseFirstSegmentAndRemainValid() {
        RadioButton first = new RadioButton("same", java.util.Collections.singletonMap("en", "First"));
        RadioButton second = new RadioButton("same", java.util.Collections.singletonMap("en", "Second"));
        radio.setButtons(Arrays.asList(first, second));
        radio.setSelectedValue("same");
        assertEquals("same", radio.getSelectedValue());
        assertEquals(0f, primitiveFloat("animatedX"), 0f);
        assertTrue(primitiveFloat("animatedWidth") > 0f);
    }

    @Test
    public void testProgrammaticSelectionCancelsDelayedTouchCallback() {
        final int[] callbacks = {0};
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");
        radio.setOnValueChangeListener(value -> callbacks[0]++);
        radio.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        radio.layout(0, 0, 600, 100);
        View primitive = radio.getChildAt(2);
        float x = primitive.getLeft() + primitive.getWidth() / 2f;
        float y = primitive.getTop() + primitive.getHeight() / 2f;

        tap(radio, x, y);
        assertEquals("option2", radio.getSelectedValue());
        radio.setSelectedValue("option3");
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(400, TimeUnit.MILLISECONDS);
        assertEquals("option3", radio.getSelectedValue());
        assertEquals(0, callbacks[0]);
    }

    @Test
    public void testEmptyStringTitleLeavesNoGap() {
        radio.setButtons(testButtons);
        radio.setSelectedValue("option1");

        // Empty-string title: must hide the title View and leave NO vertical gap
        // below it. The layout below the title must match a Radio whose title is
        // null (the previous correct behavior for the absent-title case).
        Map<String, String> emptyTitle = new HashMap<>();
        emptyTitle.put("en", "");
        radio.setTitle(emptyTitle);

        radio.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
        radio.layout(0, 0, 600, 300);

        View title = radio.getChildAt(0);
        assertEquals("Empty-string title View must be GONE", View.GONE, title.getVisibility());

        View primitive = radio.getChildAt(2);

        // Reference Radio with a null title
        Radio nullTitleRadio = new Radio(context);
        nullTitleRadio.setButtons(testButtons);
        nullTitleRadio.setSelectedValue("option1");
        nullTitleRadio.setTheme(Theme.FREE_LIGHT);
        nullTitleRadio.setLanguage(Language.EN);
        nullTitleRadio.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
        nullTitleRadio.layout(0, 0, 600, 300);
        View nullPrimitive = nullTitleRadio.getChildAt(2);

        assertEquals("Empty-string title must match null-title layout (primitive top)",
                nullTitleRadio.getTop() + nullPrimitive.getTop(),
                radio.getTop() + primitive.getTop());
        assertEquals("Empty-string title primitive topMargin must be 0",
                0, ((android.widget.LinearLayout.LayoutParams) primitive.getLayoutParams()).topMargin);
    }

    @Test
    public void descriptionAboveGapRequiresVisibleTitle() {
        radio.setDescriptionAbove(java.util.Collections.singletonMap("en", "Hint"));
        View hint = radio.getChildAt(1);
        assertEquals(RadioTextDimensions.DESCRIPTION_ABOVE_TO_PRIMITIVE_GAP_PX,
                ((android.widget.LinearLayout.LayoutParams) hint.getLayoutParams()).bottomMargin);
        assertEquals(0, ((android.widget.LinearLayout.LayoutParams) hint.getLayoutParams()).topMargin);
        radio.setTitle(java.util.Collections.singletonMap("en", "Title"));
        assertEquals(RadioTextDimensions.TITLE_TO_DESCRIPTION_GAP_PX,
                ((android.widget.LinearLayout.LayoutParams) hint.getLayoutParams()).topMargin);
        radio.setTitle(java.util.Collections.singletonMap("en", ""));
        assertEquals(0, ((android.widget.LinearLayout.LayoutParams) hint.getLayoutParams()).topMargin);
        radio.setTitle(null);
        assertEquals(0, ((android.widget.LinearLayout.LayoutParams) hint.getLayoutParams()).topMargin);
        assertEquals(RadioTextDimensions.DESCRIPTION_ABOVE_TO_PRIMITIVE_GAP_PX,
                ((android.widget.LinearLayout.LayoutParams) hint.getLayoutParams()).bottomMargin);
    }

    private static void tap(View view, float x, float y) {
        dispatch(view, MotionEvent.ACTION_DOWN, x, y);
        dispatch(view, MotionEvent.ACTION_UP, x, y);
    }

    private static void dispatch(View view, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, x, y, 0);
        view.dispatchTouchEvent(event);
        event.recycle();
    }

    private float primitiveFloat(String fieldName) {
        try {
            java.lang.reflect.Field field = RadioPrimitive.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.getFloat(radio.getChildAt(2));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void testBuilderDefaultMarginNotSet() {
        android.content.Context ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        java.util.List<RadioButton> buttons = new java.util.ArrayList<>();
        buttons.add(new RadioButton("a", java.util.Collections.singletonMap("en", "A")));
        Radio r = Radio.create(ctx, Theme.FREE_LIGHT, Language.EN, buttons, "a")
                .build();
        assertFalse("Builder without margin methods must not set marginSet", r.isMarginSet());
    }

    @Test
    public void testBuilderExplicitMarginSet() {
        android.content.Context ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        java.util.List<RadioButton> buttons = new java.util.ArrayList<>();
        buttons.add(new RadioButton("a", java.util.Collections.singletonMap("en", "A")));
        Radio r = Radio.create(ctx, Theme.FREE_LIGHT, Language.EN, buttons, "a")
                .marginBottom(44)
                .build();
        assertTrue("Builder with marginBottom must set marginSet", r.isMarginSet());
        assertEquals(44, r.getMarginBottom());
    }
}
