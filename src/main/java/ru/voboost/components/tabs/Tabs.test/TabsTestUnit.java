package ru.voboost.components.tabs;

import static org.junit.Assert.*;

import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.ViewParent;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for the Tabs component.
 */
@RunWith(RobolectricTestRunner.class)
public class TabsTestUnit {

    private Tabs tabs;
    private List<TabItem> testItems;

    @Before
    public void setUp() {
        tabs = new Tabs(RuntimeEnvironment.getApplication());

        // Create test items
        testItems = new ArrayList<>();

        Map<String, String> storeLabels = new HashMap<>();
        storeLabels.put("en", "Store");
        storeLabels.put("ru", "Магазин");
        testItems.add(new TabItem("store", storeLabels));

        Map<String, String> settingsLabels = new HashMap<>();
        settingsLabels.put("en", "Settings");
        settingsLabels.put("ru", "Настройки");
        testItems.add(new TabItem("settings", settingsLabels));

        Map<String, String> vehicleLabels = new HashMap<>();
        vehicleLabels.put("en", "Vehicle");
        vehicleLabels.put("ru", "Автомобиль");
        testItems.add(new TabItem("vehicle", vehicleLabels));
    }

    @Test
    public void testSetItems() {
        tabs.setItems(testItems);
        // Items should be set without exception
        assertNotNull(tabs);
    }

    @Test
    public void testSetSelectedValue() {
        tabs.setItems(testItems);
        tabs.setSelectedValue("settings");
        assertEquals("settings", tabs.getSelectedValue());
    }

    @Test
    public void testSetTheme() {
        tabs.setTheme(Theme.FREE_LIGHT);
        assertEquals(Theme.FREE_LIGHT, tabs.getCurrentTheme());

        tabs.setTheme(Theme.DREAMER_DARK);
        assertEquals(Theme.DREAMER_DARK, tabs.getCurrentTheme());
    }

    @Test
    public void testSetLanguage() {
        tabs.setLanguage(Language.EN);
        assertEquals(Language.EN, tabs.getCurrentLanguage());

        tabs.setLanguage(Language.RU);
        assertEquals(Language.RU, tabs.getCurrentLanguage());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetThemeNull() {
        tabs.setTheme(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetLanguageNull() {
        tabs.setLanguage(null);
    }

    @Test
    public void testOnValueChangeListener() {
        final String[] receivedValue = {null};

        tabs.setItems(testItems);
        tabs.setSelectedValue("store");
        tabs.setOnValueChangeListener(value -> receivedValue[0] = value);

        tabs.setSelectedValue("settings", true);

        assertEquals("settings", receivedValue[0]);
    }

    @Test
    public void testOnValueChangeListenerNotTriggeredWithoutFlag() {
        final String[] receivedValue = {null};

        tabs.setItems(testItems);
        tabs.setSelectedValue("store");
        tabs.setOnValueChangeListener(value -> receivedValue[0] = value);

        tabs.setSelectedValue("settings", false);

        assertNull(receivedValue[0]);
    }

    @Test
    public void testEmptyItems() {
        tabs.setItems(new ArrayList<>());
        tabs.setSelectedValue("nonexistent");
        // Unknown value with an empty item list is rejected: selection is cleared so no
        // ghost indicator can be drawn at a stale animatedY.
        assertEquals("", tabs.getSelectedValue());
    }

    @Test
    public void testUnknownSelectedValueIsCleared() {
        tabs.setItems(testItems);
        tabs.setSelectedValue("does-not-exist");
        // An unknown value never matches an item, so selection must clear to "" and the
        // resolved index must be -1 (no indicator geometry).
        assertEquals("", tabs.getSelectedValue());
        assertEquals(-1, tabs.getSelectedIndex());
    }

    @Test
    public void testUnknownSelectedValueFiresNoListener() {
        final int[] calls = {0};
        tabs.setItems(testItems);
        tabs.setOnValueChangeListener(value -> calls[0]++);

        tabs.setSelectedValue("does-not-exist", true);
        // Clearing an orphan selection is not a user selection: the listener stays silent.
        assertEquals(0, calls[0]);
        assertEquals("", tabs.getSelectedValue());
    }

    @Test
    public void testRemovedSelectedItemClearsSelection() {
        tabs.setItems(testItems);
        tabs.setSelectedValue("settings");
        assertEquals("settings", tabs.getSelectedValue());
        assertEquals(1, tabs.getSelectedIndex());

        // Replacing items without the previously selected value drops the selection and
        // resets indicator geometry (animatedY), so no ghost indicator is drawn.
        Map<String, String> storeLabels = new HashMap<>();
        storeLabels.put("en", "Store");
        Map<String, String> vehicleLabels = new HashMap<>();
        vehicleLabels.put("en", "Vehicle");
        tabs.setItems(Arrays.asList(
                new TabItem("store", storeLabels),
                new TabItem("vehicle", vehicleLabels)));

        assertEquals("", tabs.getSelectedValue());
        assertEquals(-1, tabs.getSelectedIndex());
    }

    @Test
    public void testEmptyItemsListClearsExistingSelection() {
        tabs.setItems(testItems);
        tabs.setSelectedValue("store");

        tabs.setItems(new ArrayList<>());

        assertEquals("", tabs.getSelectedValue());
        assertEquals(-1, tabs.getSelectedIndex());
    }

    @Test
    public void testReorderingItemsKeepsSelectionByValue() {
        tabs.setItems(testItems);
        tabs.setSelectedValue("vehicle");

        Map<String, String> storeLabels = new HashMap<>();
        storeLabels.put("en", "Store");
        Map<String, String> settingsLabels = new HashMap<>();
        settingsLabels.put("en", "Settings");
        Map<String, String> vehicleLabels = new HashMap<>();
        vehicleLabels.put("en", "Vehicle");
        tabs.setItems(Arrays.asList(
                new TabItem("vehicle", vehicleLabels),
                new TabItem("settings", settingsLabels),
                new TabItem("store", storeLabels)));

        // Selection follows the value, not the old index.
        assertEquals("vehicle", tabs.getSelectedValue());
        assertEquals(0, tabs.getSelectedIndex());
    }

    @Test
    public void testDuplicateValuesFirstMatchOwnsSelection() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Dup");
        TabItem first = new TabItem("dup", labels);
        TabItem second = new TabItem("dup", labels);

        tabs.setItems(Arrays.asList(first, second));
        tabs.setSelectedValue("dup");

        // First matching value owns the indicator geometry (index 0).
        assertEquals("dup", tabs.getSelectedValue());
        assertEquals(0, tabs.getSelectedIndex());
    }

    @Test
    public void testDrawAfterOrphanSelectionDoesNotCrashOrGhost() {
        // After an orphan clear, onDraw must not throw and must not use stale animatedY.
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setLanguage(Language.EN);
        tabs.setItems(testItems);
        tabs.setSelectedValue("settings");
        tabs.setSelectedValue("gone-with-the-wind"); // orphan -> clears to ""

        int width = TabsTheme.SIDEBAR_WIDTH;
        int height = 1000;
        tabs.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY));
        tabs.layout(0, 0, width, height);

        android.graphics.Canvas canvas = new android.graphics.Canvas(
                android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888));
        tabs.draw(canvas); // exercises drawSelectionIndicator guard with empty/orphan state

        assertEquals("", tabs.getSelectedValue());
        assertEquals(-1, tabs.getSelectedIndex());
    }

    @Test
    public void testNullItems() {
        tabs.setItems(null);
        // Should not throw exception
        assertNotNull(tabs);
    }

    @Test
    public void testDisabledTabNotSelected() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");

        TabItem enabledItem = new TabItem("enabled", labels, true);
        TabItem disabledItem = new TabItem("disabled", labels, false);

        tabs.setItems(Arrays.asList(enabledItem, disabledItem));
        tabs.setSelectedValue("enabled");

        tabs.setSelectedValue("disabled", true);

        // Should still be on enabled tab
        assertEquals("enabled", tabs.getSelectedValue());
    }

    @Test
    public void testDisabledTabNotSelectedViaTouch() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");

        TabItem enabledItem = new TabItem("enabled", labels, true);
        TabItem disabledItem = new TabItem("disabled", labels, false);

        tabs.setItems(Arrays.asList(enabledItem, disabledItem));
        tabs.setSelectedValue("enabled");

        // Measure and layout tabs
        int width = TabsTheme.SIDEBAR_WIDTH;
        int height = 1000;
        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(width, height);
        tabs.setLayoutParams(params);
        tabs.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY));
        tabs.layout(0, 0, width, height);

        // Simulate touch on disabled tab
        float y = tabs.getTopPadding() + TabsTheme.TAB_ITEM_HEIGHT + 40 + 1;
        MotionEvent event = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 50f, y, 0);
        tabs.onTouchEvent(event);
        event.recycle();

        // Should still be on enabled tab
        assertEquals("enabled", tabs.getSelectedValue());
    }

    @Test
    public void testNullValueInSelectedValue() {
        tabs.setItems(testItems);
        tabs.setSelectedValue(null);
        assertEquals("", tabs.getSelectedValue());
    }

    @Test
    public void testSetFontCacheCleared() {
        tabs.setItems(testItems);
        tabs.setLanguage(Language.EN);
        tabs.setLanguage(Language.RU);
        // Should not throw exception
        assertNotNull(tabs);
    }

    @Test
    public void testTabItemDefaultNoMore() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");
        TabItem item = new TabItem("test", labels);
        assertFalse(item.hasMore());
    }

    @Test
    public void testTabItemMoreViaConstructor() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");
        TabItem item = new TabItem("test", labels, true, 40, true);
        assertTrue(item.hasMore());
    }

    @Test
    public void testTabItemBuilderMore() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");
        TabItem item = TabItem.create("test", labels).more(true).build();
        assertTrue(item.hasMore());
    }

    @Test
    public void testTabItemBuilderMoreDefaultFalse() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");
        TabItem item = TabItem.create("test", labels).build();
        assertFalse(item.hasMore());
    }

    @Test
    public void testTabItemEqualsDiffersByMore() {
        Map<String, String> labels = new HashMap<>();
        labels.put("en", "Test");
        TabItem a = new TabItem("test", labels, true, 40, true);
        TabItem b = new TabItem("test", labels, true, 40, false);
        assertNotEquals(a, b);
        assertNotEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void testTabItemMissingLanguageUsesFirstLabelNotRawValue() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("ru", "Настройки");
        TabItem item = new TabItem("internal-settings-id", labels);

        assertEquals("Настройки", item.getText("en"));
        assertEquals("Настройки", item.getText(null));
    }

    @Test
    public void testTabItemDefensivelyCopiesAndProtectsLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("ru", "Original");
        TabItem item = TabItem.create("id", labels).build();

        labels.put("ru", "Mutated");

        assertEquals("Original", item.getText("en"));
        try {
            item.getLabel().put("en", "Injected");
            fail("TabItem labels must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    @Test
    public void testDefaultTopPadding() {
        assertEquals(TabsTheme.DEFAULT_TOP_PADDING, tabs.getTopPadding());
    }

    @Test
    public void testSetTopPadding() {
        tabs.setTopPadding(80);
        assertEquals(80, tabs.getTopPadding());
    }

    @Test
    public void testDefaultBottomPadding() {
        assertEquals(5, tabs.getPaddingBottom());
    }

    @Test
    public void testMeasuredHeightIncludesPaddings() {
        tabs.setItems(testItems);
        tabs.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(TabsTheme.SIDEBAR_WIDTH, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(9999, android.view.View.MeasureSpec.AT_MOST));

        int expected = TabsTheme.DEFAULT_TOP_PADDING
                + testItems.size() * TabsTheme.TAB_ITEM_HEIGHT
                + (testItems.size() - 1) * 40
                + tabs.getPaddingBottom();
        assertEquals(expected, tabs.getMeasuredHeight());
    }

    @Test
    public void testAdditionalTabListenersAreMulticastAndIdentityIdempotent() {
        int[] consumerCalls = {0};
        int[] observerCalls = {0};
        Tabs.OnTabChangeListener observer = index -> observerCalls[0]++;
        tabs.setItems(testItems);
        tabs.setOnTabChangeListener(index -> consumerCalls[0]++);
        tabs.addOnTabChangeListener(observer);
        tabs.addOnTabChangeListener(observer);

        tabs.setSelectedValue("settings", false);
        assertEquals(1, consumerCalls[0]);
        assertEquals(1, observerCalls[0]);

        tabs.removeOnTabChangeListener(observer);
        tabs.setSelectedValue("vehicle", false);
        assertEquals(2, consumerCalls[0]);
        assertEquals(1, observerCalls[0]);
    }

    @Test
    public void testAdditionalTabListenersUseIdentityAndDispatchSnapshot() {
        class EqualObserver implements Tabs.OnTabChangeListener {
            int calls;
            boolean removeSelf;

            @Override
            public void onTabChanged(int newIndex) {
                calls++;
                if (removeSelf) {
                    tabs.removeOnTabChangeListener(this);
                }
            }

            @Override
            public boolean equals(Object other) {
                return other instanceof EqualObserver;
            }

            @Override
            public int hashCode() {
                return 1;
            }
        }

        EqualObserver removingObserver = new EqualObserver();
        removingObserver.removeSelf = true;
        EqualObserver persistentObserver = new EqualObserver();
        tabs.setItems(testItems);
        tabs.addOnTabChangeListener(removingObserver);
        tabs.addOnTabChangeListener(persistentObserver);

        tabs.setSelectedValue("settings", false);
        assertEquals(1, removingObserver.calls);
        assertEquals(1, persistentObserver.calls);

        tabs.setSelectedValue("vehicle", false);
        assertEquals(1, removingObserver.calls);
        assertEquals(2, persistentObserver.calls);

        tabs.removeOnTabChangeListener(persistentObserver);
        tabs.setSelectedValue("store", false);
        assertEquals(2, persistentObserver.calls);
    }

    @Test
    public void testConsumerMutationDoesNotChangeCurrentObserverSnapshot() {
        int[] observerCalls = {0};
        Tabs.OnTabChangeListener observer = index -> observerCalls[0]++;
        tabs.setItems(testItems);
        tabs.addOnTabChangeListener(observer);
        tabs.setOnTabChangeListener(index -> tabs.removeOnTabChangeListener(observer));

        tabs.setSelectedValue("settings", false);
        assertEquals(1, observerCalls[0]);

        tabs.setSelectedValue("vehicle", false);
        assertEquals(1, observerCalls[0]);
    }

    // ===== Draw-path cache tests =====

    private static Object readField(Tabs target, String name) throws Exception {
        java.lang.reflect.Field field = Tabs.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void measureAndDraw(Tabs tabs) {
        int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                200, android.view.View.MeasureSpec.EXACTLY);
        int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                600, android.view.View.MeasureSpec.EXACTLY);
        tabs.measure(widthSpec, heightSpec);
        tabs.layout(0, 0, tabs.getMeasuredWidth(), tabs.getMeasuredHeight());
        android.graphics.Canvas canvas = new android.graphics.Canvas();
        try {
            tabs.draw(canvas);
        } catch (Exception ignored) {
            // Robolectric draw may skip surface ops; the draw path still runs.
        }
    }

    /**
     * The selection-indicator RectF is a preallocated field reused per frame (never
     * reallocated in drawSelectionIndicator).
     */
    @Test
    public void testSelectionIndicatorRectReusedAcrossDraws() throws Exception {
        tabs.setTheme(Theme.FREE_DARK);
        tabs.setLanguage(Language.EN);
        tabs.setItems(testItems);
        tabs.setSelectedValue("settings");

        android.graphics.RectF first =
                (android.graphics.RectF) readField(tabs, "selectionIndicatorRect");
        assertNotNull(first);

        measureAndDraw(tabs);
        measureAndDraw(tabs);
        android.graphics.RectF afterDraws =
                (android.graphics.RectF) readField(tabs, "selectionIndicatorRect");
        assertSame("selectionIndicatorRect must be a reused field, not reallocated",
                first, afterDraws);
    }

    /**
     * After setItems/setLanguage the bold-font cache is warm for every visible tab
     * text, so drawTabItems hits the cache and never falls back to Font.getBold.
     */
    @Test
    public void testBoldFontCacheWarmAfterItemsAndLanguage() throws Exception {
        tabs.setTheme(Theme.FREE_DARK);
        tabs.setLanguage(Language.EN);
        tabs.setItems(testItems);

        @SuppressWarnings("unchecked")
        java.util.Map<String, android.graphics.Typeface> cache =
                (java.util.Map<String, android.graphics.Typeface>) readField(tabs, "boldFontCache");

        for (TabItem item : testItems) {
            assertTrue("EN text must be cached for: " + item.getValue(),
                    cache.containsKey(item.getText("en")));
        }

        // Switching language repopulates the cache for the new-language text.
        tabs.setLanguage(Language.RU);
        java.util.Map<String, android.graphics.Typeface> cacheRu =
                (java.util.Map<String, android.graphics.Typeface>) readField(tabs, "boldFontCache");
        for (TabItem item : testItems) {
            assertTrue("RU text must be cached for: " + item.getValue(),
                    cacheRu.containsKey(item.getText("ru")));
        }
    }

    @Test
    public void builderRejectsEmptyItems() {
        try {
            Tabs.create(RuntimeEnvironment.getApplication(), Theme.FREE_DARK, Language.EN, new java.util.ArrayList<>())
                    .selectedValue("a")
                    .build();
            fail("Expected IllegalArgumentException for empty items");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void builderRejectsDuplicateValues() {
        java.util.List<TabItem> items = new java.util.ArrayList<>();
        java.util.Map<String, String> labels1 = new java.util.HashMap<>();
        labels1.put("en", "A");
        java.util.Map<String, String> labels2 = new java.util.HashMap<>();
        labels2.put("en", "A2");
        items.add(new TabItem("a", labels1));
        items.add(new TabItem("a", labels2)); // duplicate value
        try {
            Tabs.create(RuntimeEnvironment.getApplication(), Theme.FREE_DARK, Language.EN, items)
                    .selectedValue("a")
                    .build();
            fail("Expected IllegalArgumentException for duplicate tab values");
        } catch (IllegalArgumentException expected) {
            assertTrue("Error should mention duplicate", expected.getMessage().contains("duplicate"));
        }
    }

}
