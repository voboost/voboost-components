package ru.voboost.components.screen;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import android.app.Activity;
import android.widget.FrameLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.panel.Panel;
import ru.voboost.components.tabs.TabItem;
import ru.voboost.components.tabs.Tabs;
import ru.voboost.components.theme.Theme;
import ru.voboost.components.toast.Toast;
import ru.voboost.components.toast.ToastTheme;

/**
 * Unit tests for the Screen component.
 */
@RunWith(RobolectricTestRunner.class)
public class ScreenTestUnit {

    private Screen screen;

    @Before
    public void setUp() {
        screen = new Screen(androidx.test.core.app.ApplicationProvider.getApplicationContext());
    }

    @Test
    public void testSetTheme() {
        screen.setTheme(Theme.FREE_LIGHT);
        assertEquals(Theme.FREE_LIGHT, screen.getCurrentTheme());

        screen.setTheme(Theme.DREAMER_DARK);
        assertEquals(Theme.DREAMER_DARK, screen.getCurrentTheme());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetThemeNull() {
        screen.setTheme(null);
    }

    @Test
    public void testDefaultState() {
        // Screen should be created without exception
        assertNotNull(screen);
    }

    @Test
    public void testThemeChangeTriggersRedraw() {
        // Set initial theme
        screen.setTheme(Theme.FREE_LIGHT);

        // Change theme
        screen.setTheme(Theme.FREE_DARK);

        // Theme should be updated
        assertEquals(Theme.FREE_DARK, screen.getCurrentTheme());
    }

    @Test
    public void testDefaultGapX() {
        assertEquals("Default gapX should be 0", 0, screen.getGapX());
    }

    @Test
    public void testSetGapX() {
        screen.setGapX(100);
        assertEquals("GapX should be 100", 100, screen.getGapX());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetGapXNegative() {
        screen.setGapX(-1);
    }

    @Test
    public void testDefaultOffsetX() {
        assertEquals("Default offsetX should be DEFAULT_OFFSET_X",
                ScreenTheme.DEFAULT_OFFSET_X, screen.getOffsetX());
    }

    @Test
    public void testDefaultOffsetY() {
        assertEquals("Default offsetY should be DEFAULT_OFFSET_Y",
                ScreenTheme.DEFAULT_OFFSET_Y, screen.getOffsetY());
    }

    @Test
    public void testTabsScrollViewIsScreenView() {
        Tabs tabs = new Tabs(androidx.test.core.app.ApplicationProvider.getApplicationContext());
        tabs.setLanguage(Language.EN);
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setItems(createTestTabItems());

        screen.setTabs(tabs);
        assertNotNull(screen.getTabsScrollView());
        assertTrue(screen.getTabsScrollView() instanceof ScreenView);
    }

    @Test
    public void testSetTabsPropagatesOffsetYToTabsTopPadding() {
        Tabs tabs = new Tabs(androidx.test.core.app.ApplicationProvider.getApplicationContext());
        tabs.setLanguage(Language.EN);
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setItems(createTestTabItems());

        screen.setTabs(tabs);
        assertEquals(ScreenTheme.DEFAULT_OFFSET_Y, tabs.getTopPadding());
    }

    @Test
    public void testSetOffsetYUpdatesTabsTopPadding() {
        Tabs tabs = new Tabs(androidx.test.core.app.ApplicationProvider.getApplicationContext());
        tabs.setLanguage(Language.EN);
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setItems(createTestTabItems());

        screen.setTabs(tabs);
        screen.setOffsetY(80);
        assertEquals(80, tabs.getTopPadding());
    }

    @Test
    public void testPanelIsWrappedInScreenView() {
        android.content.Context ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        Tabs tabs = new Tabs(ctx);
        tabs.setLanguage(Language.EN);
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setItems(createTestTabItems());

        Panel p0 = new Panel(ctx);
        Panel p1 = new Panel(ctx);
        Panel p2 = new Panel(ctx);
        screen.setPanels(new Panel[]{p0, p1, p2});
        screen.setTabs(tabs);

        // Select a tab to activate its panel wrapper
        tabs.setSelectedValue("tab1", false);
        int selectedIndex = tabs.getSelectedIndex();
        ScreenView wrapper = screen.getPanelWrapper(selectedIndex);
        assertNotNull("Active panel wrapper must be created", wrapper);
        assertEquals(0, wrapper.getPaddingTop());
        assertEquals(0, wrapper.getPaddingBottom());
    }

    // ============================================================
    // SCREEN+TABS+PANEL INTEGRATION TESTS
    // ============================================================

    private List<TabItem> createTestTabItems() {
        List<TabItem> items = new ArrayList<>();

        Map<String, String> tab1Labels = new HashMap<>();
        tab1Labels.put("en", "Tab 1");
        items.add(new TabItem("tab1", tab1Labels));

        Map<String, String> tab2Labels = new HashMap<>();
        tab2Labels.put("en", "Tab 2");
        items.add(new TabItem("tab2", tab2Labels));

        return items;
    }

    @Test
    public void testTabChangeSwitchesPanel() {
        Tabs tabs = new Tabs(screen.getContext());
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setLanguage(Language.EN);
        tabs.setItems(createTestTabItems());

        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);
        Panel panel2 = new Panel(screen.getContext());
        panel2.setTheme(Theme.FREE_LIGHT);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setTabs(tabs);
        screen.setPanels(new Panel[] {panel1, panel2});

        // Select first tab
        tabs.setSelectedValue("tab1", true);
        assertEquals("Active panel should be panel1", panel1, screen.getActivePanel());

        // Switch to second tab
        tabs.setSelectedValue("tab2", true);
        assertEquals("Active panel should be panel2", panel2, screen.getActivePanel());
    }

    @Test
    public void testPanelAddedToScreenViewGroup() {
        Tabs tabs = new Tabs(screen.getContext());
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setLanguage(Language.EN);
        tabs.setItems(createTestTabItems());

        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);
        Panel panel2 = new Panel(screen.getContext());
        panel2.setTheme(Theme.FREE_LIGHT);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setTabs(tabs);
        screen.setPanels(new Panel[] {panel1, panel2});

        tabs.setSelectedValue("tab1", false);
        assertTrue("Panel1 parent should be ScreenView", panel1.getParent() instanceof ScreenView);
        ScreenView wrapper1 = (ScreenView) panel1.getParent();
        assertEquals("Wrapper1 parent should be screen", screen, wrapper1.getParent());

        // Switch to tab2
        tabs.setSelectedValue("tab2", true);
        assertTrue("Panel2 parent should be ScreenView", panel2.getParent() instanceof ScreenView);
        ScreenView wrapper2 = (ScreenView) panel2.getParent();
        assertEquals("Wrapper2 parent should be screen", screen, wrapper2.getParent());
    }

    @Test
    public void testSetActivePanelWithNoPanels() {
        screen.setTheme(Theme.FREE_LIGHT);
        screen.setActivePanel(0);
        assertNull("Active panel should be null when no panels set", screen.getActivePanel());
    }

    @Test
    public void testSetActivePanelOutOfBounds() {
        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);
        screen.setTheme(Theme.FREE_LIGHT);
        screen.setPanels(new Panel[] {panel1});

        screen.setActivePanel(5);
        assertNull("Active panel should be null for out-of-bounds index", screen.getActivePanel());
    }

    @Test
    public void testPanelTransitionAnimation() {
        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);
        Panel panel2 = new Panel(screen.getContext());
        panel2.setTheme(Theme.FREE_LIGHT);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setPanels(new Panel[] {panel1, panel2});
        screen.setActivePanel(0);

        int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY);
        int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(720, android.view.View.MeasureSpec.EXACTLY);
        screen.measure(widthSpec, heightSpec);
        screen.layout(0, 0, 1920, 720);

        screen.setActivePanel(1);

        assertEquals(panel2, screen.getActivePanel());
        assertNotNull(panel2.getParent());
    }

    @Test
    public void testRapidPanelSwitching() {
        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);
        Panel panel2 = new Panel(screen.getContext());
        panel2.setTheme(Theme.FREE_LIGHT);
        Panel panel3 = new Panel(screen.getContext());
        panel3.setTheme(Theme.FREE_LIGHT);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setPanels(new Panel[] {panel1, panel2, panel3});
        screen.setActivePanel(0);

        int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY);
        int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(720, android.view.View.MeasureSpec.EXACTLY);
        screen.measure(widthSpec, heightSpec);
        screen.layout(0, 0, 1920, 720);

        screen.setActivePanel(1);
        screen.setActivePanel(2);
        screen.setActivePanel(0);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(ScreenTheme.PANEL_TRANSITION_DURATION + 1, TimeUnit.MILLISECONDS);

        assertEquals(panel1, screen.getActivePanel());
        assertSame(screen, screen.getPanelWrapper(0).getParent());
        assertNull(screen.getPanelWrapper(1).getParent());
        assertNull(screen.getPanelWrapper(2).getParent());
        assertEquals(0f, screen.getPanelWrapper(0).getTranslationY(), 0f);
        assertEquals(0f, screen.getPanelWrapper(1).getTranslationY(), 0f);
        assertEquals(0f, screen.getPanelWrapper(2).getTranslationY(), 0f);
    }

    @Test
    public void testDetachCancelsTransitionWithoutStaleHierarchyMutation() {
        class DetachableScreen extends Screen {
            DetachableScreen(android.content.Context context) {
                super(context);
            }

            void detachForTest() {
                onDetachedFromWindow();
            }
        }

        DetachableScreen detachable = new DetachableScreen(screen.getContext());
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        detachable.setPanels(new Panel[] {first, second});
        detachable.setActivePanel(0);
        detachable.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(
                        1920, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(
                        720, android.view.View.MeasureSpec.EXACTLY));
        detachable.layout(0, 0, 1920, 720);

        detachable.setActivePanel(1);
        ScreenView outgoing = detachable.getPanelWrapper(0);
        ScreenView incoming = detachable.getPanelWrapper(1);
        detachable.detachForTest();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(ScreenTheme.PANEL_TRANSITION_DURATION + 1, TimeUnit.MILLISECONDS);

        assertSame(second, detachable.getActivePanel());
        assertNull(outgoing.getParent());
        assertSame(detachable, incoming.getParent());
        assertEquals(0f, outgoing.getTranslationY(), 0f);
        assertEquals(0f, incoming.getTranslationY(), 0f);
    }

    @Test
    public void testSetPanelBeforeLayout() {
        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setPanels(new Panel[] {panel1});
        screen.setActivePanel(0);

        int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY);
        int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(720, android.view.View.MeasureSpec.EXACTLY);
        screen.measure(widthSpec, heightSpec);
        screen.layout(0, 0, 1920, 720);

        assertEquals(panel1, screen.getActivePanel());
    }

    @Test
    public void testSetNullTabs() {
        screen.setTheme(Theme.FREE_LIGHT);

        Tabs tabs = new Tabs(screen.getContext());
        tabs.setTheme(Theme.FREE_LIGHT);
        screen.setTabs(tabs);

        assertNotNull(screen.getTabs());

        screen.setTabs(null);

        assertNull(screen.getTabs());
        assertNull(screen.getTabsScrollView());
    }

    @Test
    public void testThemePropagation() {
        Panel panel1 = new Panel(screen.getContext());
        panel1.setTheme(Theme.FREE_LIGHT);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setPanels(new Panel[] {panel1});
        screen.setActivePanel(0);

        screen.setTheme(Theme.FREE_DARK);

        assertEquals(Theme.FREE_DARK, panel1.getCurrentTheme());
    }

    // ============================================================
    // TOAST FUNCTIONALITY TESTS
    // ============================================================

    @Test
    public void testShowToast() {
        screen.setTheme(Theme.FREE_LIGHT);

        // Show toast
        screen.showToast("Test message", ru.voboost.components.toast.ToastTheme.DURATION_SHORT);

        // Verify toast is shown
        assertNotNull("Toast should be shown", screen.getCurrentToast());
        assertTrue("Toast should be showing", screen.getCurrentToast().isShowing());
    }

    @Test
    public void testDismissToast() {
        screen.setTheme(Theme.FREE_LIGHT);
        screen.showToast("Test message", ru.voboost.components.toast.ToastTheme.DURATION_SHORT);

        // Verify toast is shown
        ru.voboost.components.toast.Toast toast = screen.getCurrentToast();
        assertNotNull("Toast should be shown", toast);
        assertTrue("Toast should be showing", toast.isShowing());

        // Dismiss toast
        screen.dismissToast();

        // After dismiss, currentToast should be null (cleared by onDismissListener)
        // Note: dismiss() is async, but onDismissListener runs immediately in test context
    }

    @Test
    public void testToastReplacement() {
        screen.setTheme(Theme.FREE_LIGHT);

        // Show first toast
        screen.showToast("First message", ru.voboost.components.toast.ToastTheme.DURATION_LONG);
        ru.voboost.components.toast.Toast firstToast = screen.getCurrentToast();
        assertNotNull("First toast should be shown", firstToast);

        // Show second toast (should replace first)
        screen.showToast("Second message", ru.voboost.components.toast.ToastTheme.DURATION_SHORT);
        ru.voboost.components.toast.Toast secondToast = screen.getCurrentToast();

        assertNotNull("Second toast should be shown", secondToast);
        assertNotSame("Second toast should be different instance", firstToast, secondToast);
    }

    // ============================================================
    // SCREEN LIFT TESTS
    // ============================================================

    @Test
    public void testDefaultScreenLiftState() {
        assertEquals("Default screen lift state should be SCREEN_RAISED",
                Screen.SCREEN_RAISED, screen.getScreenLiftState());
    }

    @Test
    public void testSetScreenLiftState() {
        screen.onScreenLift(Screen.SCREEN_LOWERED);
        assertEquals("Screen lift state should be SCREEN_LOWERED",
                Screen.SCREEN_LOWERED, screen.getScreenLiftState());

        screen.onScreenLift(Screen.SCREEN_RAISED);
        assertEquals("Screen lift state should be SCREEN_RAISED",
                Screen.SCREEN_RAISED, screen.getScreenLiftState());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetInvalidScreenLiftState() {
        screen.onScreenLift(999);
    }

    @Test
    public void testScreenLiftListener() {
        final int[] capturedState = new int[1];
        screen.setOnScreenLiftListener(state -> capturedState[0] = state);

        screen.onScreenLift(Screen.SCREEN_LOWERED);
        assertEquals("Listener should capture SCREEN_LOWERED",
                Screen.SCREEN_LOWERED, capturedState[0]);

        screen.onScreenLift(Screen.SCREEN_RAISED);
        assertEquals("Listener should capture SCREEN_RAISED",
                Screen.SCREEN_RAISED, capturedState[0]);
    }

    @Test
    public void testSetNullScreenLiftListener() {
        screen.setOnScreenLiftListener(state -> fail("Listener should not be called"));
        screen.setOnScreenLiftListener(null);

        // This should not throw any exception
        screen.onScreenLift(Screen.SCREEN_LOWERED);
    }

    @Test
    public void testCompactIsPerPanel() {
        android.content.Context ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        Tabs tabs = new Tabs(ctx);
        tabs.setLanguage(Language.EN);
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setItems(createTestTabItems());

        Panel p0 = new Panel(ctx);
        Panel p1 = new Panel(ctx);
        p1.setCompact(true);
        screen.setPanels(new Panel[]{p0, p1});
        screen.setTabs(tabs);
        tabs.setSelectedValue("tab1", false);

        assertFalse(p0.isCompact());
        assertTrue(p1.isCompact());
    }

    @Test
    public void testSetAnimationsEnabledPropagatesToTabs() {
        android.content.Context ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        Tabs tabs = new Tabs(ctx);
        tabs.setLanguage(Language.EN);
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setItems(createTestTabItems());
        screen.setTabs(tabs);

        screen.setAnimationsEnabled(false);
        assertFalse(screen.isAnimationsEnabled());
        assertFalse(tabs.isAnimationsEnabled());

        screen.setAnimationsEnabled(true);
        assertTrue(screen.isAnimationsEnabled());
        assertTrue(tabs.isAnimationsEnabled());
    }

    @Test
    public void testTabsInstalledBeforePanelsActivatesSelectedPanel() {
        Tabs tabs = configuredTabs();
        tabs.setSelectedValue("tab2", false);
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());

        screen.setTabs(tabs);
        screen.setPanels(new Panel[] {first, second});

        assertSame(second, screen.getActivePanel());
        assertSame(screen, screen.getPanelWrapper(1).getParent());
    }

    @Test
    public void testSetPanelsSameInstancesIsIdempotent() {
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        Panel[] panels = {first, second};
        screen.setPanels(panels);
        screen.setActivePanel(1);
        ScreenView wrapper = screen.getPanelWrapper(1);

        screen.setPanels(panels);

        assertSame(second, screen.getActivePanel());
        assertSame(wrapper, screen.getPanelWrapper(1));
        assertSame(wrapper, second.getParent());
        assertSame(screen, wrapper.getParent());
    }

    @Test
    public void testPanelArraysAreDefensivelyCopied() {
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        Panel replacement = new Panel(screen.getContext());
        Panel[] supplied = {first, second};
        screen.setPanels(supplied);
        screen.setActivePanel(1);

        supplied[1] = replacement;
        Panel[] returned = screen.getPanels();
        returned[1] = replacement;

        assertSame(second, screen.getActivePanel());
        assertSame(second, screen.getPanels()[1]);
        assertSame(screen.getPanelWrapper(1), second.getParent());
        assertNull(replacement.getParent());
    }

    @Test
    public void testPanelOrderComparisonUsesIdentityInsteadOfEquals() {
        class EqualPanel extends Panel {
            EqualPanel(android.content.Context context) {
                super(context);
            }

            @Override
            public boolean equals(Object other) {
                return other instanceof EqualPanel;
            }

            @Override
            public int hashCode() {
                return 1;
            }
        }
        Panel first = new EqualPanel(screen.getContext());
        Panel second = new EqualPanel(screen.getContext());
        screen.setPanels(new Panel[] {first, second});
        screen.setActivePanel(0);

        screen.setPanels(new Panel[] {second, first});

        assertSame(first, screen.getActivePanel());
        assertSame(second, screen.getPanels()[0]);
        assertSame(first, screen.getPanels()[1]);
        assertSame(screen, screen.getPanelWrapper(1).getParent());
    }

    @Test
    public void testNewTabsAndPanelsInheritCurrentThemeAndLanguage() {
        screen.setTheme(Theme.DREAMER_DARK);
        screen.setLanguage(Language.RU);
        Panel panel = new Panel(screen.getContext());
        Tabs tabs = configuredTabs();

        screen.setPanels(new Panel[] {panel});
        screen.setTabs(tabs);

        assertEquals(Theme.DREAMER_DARK, panel.getCurrentTheme());
        assertEquals(Language.RU, panel.getCurrentLanguage());
        assertEquals(Theme.DREAMER_DARK, tabs.getCurrentTheme());
        assertEquals(Language.RU, tabs.getCurrentLanguage());
    }

    @Test
    public void testInvalidPanelEntriesFailBeforeMutatingCurrentState() {
        Panel current = new Panel(screen.getContext());
        Panel duplicate = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {current});
        screen.setActivePanel(0);
        ScreenView currentWrapper = screen.getPanelWrapper(0);

        try {
            screen.setPanels(new Panel[] {duplicate, null});
            fail("A null panel entry must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Panel array cannot contain null elements", expected.getMessage());
        }
        assertSame(current, screen.getActivePanel());
        assertSame(currentWrapper, current.getParent());
        assertSame(screen, currentWrapper.getParent());

        try {
            screen.setPanels(new Panel[] {duplicate, duplicate});
            fail("A duplicate panel identity must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals(
                    "Panel array cannot contain the same instance more than once",
                    expected.getMessage());
        }
        assertSame(current, screen.getActivePanel());
        assertSame(currentWrapper, current.getParent());
        assertSame(screen, currentWrapper.getParent());
    }

    @Test
    public void testForeignParentPanelIsRejectedBeforeMutatingCurrentState() {
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {first, second});
        screen.setActivePanel(0);
        ScreenView firstWrapper = screen.getPanelWrapper(0);
        screen.setActivePanel(1);
        ScreenView secondWrapper = screen.getPanelWrapper(1);
        Panel foreign = new Panel(screen.getContext());
        FrameLayout foreignParent = new FrameLayout(screen.getContext());
        foreignParent.addView(foreign);

        try {
            screen.setPanels(new Panel[] {second, foreign, first});
            fail("A foreign-parent Panel must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Panel already has a foreign parent", expected.getMessage());
        }

        assertArrayEquals(new Panel[] {first, second}, screen.getPanels());
        assertSame(second, screen.getActivePanel());
        assertSame(firstWrapper, screen.getPanelWrapper(0));
        assertSame(secondWrapper, screen.getPanelWrapper(1));
        assertSame(firstWrapper, first.getParent());
        assertSame(secondWrapper, second.getParent());
        assertNull(firstWrapper.getParent());
        assertSame(screen, secondWrapper.getParent());
        assertSame(foreignParent, foreign.getParent());
    }

    @Test
    public void testForeignParentTabsAreRejectedBeforeRemovingCurrentTabs() {
        Tabs current = configuredTabs();
        screen.setPanels(new Panel[] {
                new Panel(screen.getContext()), new Panel(screen.getContext())
        });
        screen.setTabs(current);
        ScreenView currentWrapper = screen.getTabsScrollView();
        Tabs foreign = configuredTabs();
        FrameLayout foreignParent = new FrameLayout(screen.getContext());
        foreignParent.addView(foreign);

        try {
            screen.setTabs(foreign);
            fail("Foreign-parent Tabs must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Tabs already has a foreign parent", expected.getMessage());
        }

        assertSame(current, screen.getTabs());
        assertSame(currentWrapper, screen.getTabsScrollView());
        assertSame(currentWrapper, current.getParent());
        assertSame(screen, currentWrapper.getParent());
        assertSame(foreignParent, foreign.getParent());
    }

    @Test
    public void testReorderPreservesActivePanelByIdentityAndShrinkClearsRemovedSelection() {
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        Panel third = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {first, second, third});
        screen.setActivePanel(1);
        ScreenView wrapper = screen.getPanelWrapper(1);

        screen.setPanels(new Panel[] {third, second, first});
        assertSame(second, screen.getActivePanel());
        assertSame(wrapper, screen.getPanelWrapper(1));

        screen.setPanels(new Panel[] {third, first});
        assertNull(screen.getActivePanel());
        assertNull(second.getParent());
        assertNull(wrapper.getParent());
    }

    @Test
    public void testShrinkDroppingActivePanelFallsBackToTabsSelection() {
        // When the active panel is removed by a shrink AND Tabs is installed with a
        // valid selection, the panel at the Tabs-selected index becomes active.
        Tabs tabs = configuredTabs();
        tabs.setSelectedValue("tab2", false);
        screen.setTabs(tabs);
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        Panel third = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {first, second, third});
        // tabs selected at index 1 -> second is active
        assertSame(second, screen.getActivePanel());
        // Activate index 2 (third), then shrink so third (the active) is dropped.
        screen.setActivePanel(2);
        screen.setPanels(new Panel[] {first, second});
        // Fallback: tabs still selected at index 1 -> second becomes active again.
        assertSame(second, screen.getActivePanel());
    }

    @Test
    public void testShrinkDroppingActivePanelClearsWhenTabsSelectionOutOfRange() {
        // When the active panel is removed by a shrink AND the Tabs selection points
        // beyond the new panel array, selection is cleared (no fallback target).
        Tabs tabs = configuredTabs();
        tabs.setSelectedValue("tab3", false);
        screen.setTabs(tabs);
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        Panel third = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {first, second, third});
        // Activate third (index 2), then shrink to drop it while Tabs still
        // selects index 2 (now out of range for the two-element array).
        screen.setActivePanel(2);
        screen.setPanels(new Panel[] {first, second});
        assertNull(screen.getActivePanel());
    }

    @Test
    public void testInvalidSelectionClearsLogicalAndVisiblePanel() {
        Panel panel = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {panel});
        screen.setActivePanel(0);
        ScreenView wrapper = screen.getPanelWrapper(0);
        assertSame(screen, wrapper.getParent());

        screen.setActivePanel(4);

        assertNull(screen.getActivePanel());
        assertNull(wrapper.getParent());
    }

    @Test
    public void testConsumerTabsListenerRemainsIndependentFromScreenListener() {
        Tabs tabs = configuredTabs();
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        int[] firstConsumerCalls = {0};
        int[] secondConsumerCalls = {0};
        tabs.setOnTabChangeListener(index -> firstConsumerCalls[0]++);
        screen.setPanels(new Panel[] {first, second});
        screen.setTabs(tabs);

        tabs.setSelectedValue("tab2", false);
        assertEquals(1, firstConsumerCalls[0]);
        assertSame(second, screen.getActivePanel());

        tabs.setOnTabChangeListener(index -> secondConsumerCalls[0]++);
        tabs.setSelectedValue("tab1", false);
        assertEquals(1, firstConsumerCalls[0]);
        assertEquals(1, secondConsumerCalls[0]);
        assertSame(first, screen.getActivePanel());

        tabs.setOnTabChangeListener(null);
        tabs.setSelectedValue("tab2", false);
        assertEquals(1, secondConsumerCalls[0]);
        assertSame(second, screen.getActivePanel());
    }

    @Test
    public void testReattachingSameTabsDoesNotDuplicateScreenObserver() {
        class CountingScreen extends Screen {
            int activePanelCalls;

            CountingScreen(android.content.Context context) {
                super(context);
            }

            @Override
            public void setActivePanel(int index) {
                activePanelCalls++;
                super.setActivePanel(index);
            }
        }
        CountingScreen countingScreen = new CountingScreen(screen.getContext());
        Tabs tabs = configuredTabs();
        countingScreen.setPanels(new Panel[] {
                new Panel(screen.getContext()), new Panel(screen.getContext())
        });
        countingScreen.setTabs(tabs);
        countingScreen.setTabs(tabs);
        countingScreen.activePanelCalls = 0;

        tabs.setSelectedValue("tab2", false);

        assertEquals(1, countingScreen.activePanelCalls);
    }

    @Test
    public void testReentrantConsumerSelectionWinsAndScreenUsesCurrentTabsState() {
        Tabs tabs = configuredTabs();
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        screen.setPanels(new Panel[] {first, second});
        screen.setTabs(tabs);
        tabs.setSelectedValue("tab1", false);
        tabs.setOnTabChangeListener(index -> {
            if (index == 1) {
                tabs.setSelectedValue("tab1", false);
            }
        });

        tabs.setSelectedValue("tab2", false);

        assertEquals("tab1", tabs.getSelectedValue());
        assertEquals(0, tabs.getSelectedIndex());
        assertSame(first, screen.getActivePanel());
        assertSame(screen, screen.getPanelWrapper(0).getParent());
        ScreenView staleWrapper = screen.getPanelWrapper(1);
        assertTrue(staleWrapper == null || staleWrapper.getParent() == null);
    }

    @Test
    public void testDetachReleasesTabsObserverAndAttachResynchronizesSelection() {
        class AttachableScreen extends Screen {
            AttachableScreen(android.content.Context context) {
                super(context);
            }

            void attachForTest() {
                onAttachedToWindow();
            }

            void detachForTest() {
                onDetachedFromWindow();
            }
        }
        AttachableScreen detachable = new AttachableScreen(screen.getContext());
        Tabs tabs = configuredTabs();
        Panel first = new Panel(screen.getContext());
        Panel second = new Panel(screen.getContext());
        detachable.setPanels(new Panel[] {first, second});
        detachable.setTabs(tabs);
        tabs.setSelectedValue("tab1", false);

        detachable.detachForTest();
        tabs.setSelectedValue("tab2", false);
        assertSame(first, detachable.getActivePanel());

        detachable.attachForTest();
        assertSame(second, detachable.getActivePanel());
        assertSame(detachable, detachable.getPanelWrapper(1).getParent());
    }

    @Test
    public void testLateOldToastDismissCannotRemoveReplacement() throws Exception {
        screen.setTheme(Theme.FREE_LIGHT);
        screen.showToast("old", ToastTheme.DURATION_LONG);
        Toast oldToast = screen.getCurrentToast();
        // Screen owns the toast through its internal host observer (separate from any consumer
        // callback). Capture that observer, then simulate the old toast no longer showing.
        Field observerField = Toast.class.getDeclaredField("hostDismissObserver");
        observerField.setAccessible(true);
        Toast.OnDismissListener oldCompletion = (Toast.OnDismissListener) observerField.get(oldToast);
        Field showingField = Toast.class.getDeclaredField("showing");
        showingField.setAccessible(true);
        showingField.setBoolean(oldToast, false);

        screen.showToast("new", ToastTheme.DURATION_LONG);
        Toast replacement = screen.getCurrentToast();
        // Replacement deterministically removes the old toast's View and clears its observer.
        assertNull(oldToast.getParent());
        assertNull(observerField.get(oldToast));
        assertSame(replacement, screen.getCurrentToast());
        assertSame(screen, replacement.getParent());
        // A late completion from the old toast cannot mutate Screen state.
        if (oldCompletion != null) {
            oldCompletion.onDismiss();
        }
        assertSame(replacement, screen.getCurrentToast());
        assertSame(screen, replacement.getParent());
    }

    @Test
    public void testDetachTerminallyClearsToastBeforeNewSession() throws Exception {
        class DetachableScreen extends Screen {
            DetachableScreen(android.content.Context context) {
                super(context);
            }

            void detachForTest() {
                onDetachedFromWindow();
            }

            void attachForTest() {
                onAttachedToWindow();
            }
        }
        DetachableScreen detachable = new DetachableScreen(screen.getContext());
        detachable.setTheme(Theme.FREE_LIGHT);
        detachable.showToast("old", ToastTheme.DURATION_LONG);
        Toast oldToast = detachable.getCurrentToast();
        Field autoDismissField = Toast.class.getDeclaredField("autoDismissRunnable");
        autoDismissField.setAccessible(true);
        assertNotNull(autoDismissField.get(oldToast));

        detachable.detachForTest();

        assertNull(detachable.getCurrentToast());
        assertNull(oldToast.getParent());
        assertFalse(oldToast.isShowing());
        assertNull(autoDismissField.get(oldToast));
        assertEquals(0, countToastChildren(detachable));
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(ToastTheme.DURATION_LONG + 1, TimeUnit.MILLISECONDS);
        assertFalse(oldToast.isShowing());
        assertNull(autoDismissField.get(oldToast));

        detachable.attachForTest();
        detachable.showToast("new", ToastTheme.DURATION_LONG);
        assertNotSame(oldToast, detachable.getCurrentToast());
        assertSame(detachable, detachable.getCurrentToast().getParent());
        assertEquals(1, countToastChildren(detachable));
    }

    @Test
    public void testTabsInitializationAndExplicitSettersAreExactlyOnce() {
        CountingTabs first = new CountingTabs(screen.getContext());
        CountingTabs replacement = new CountingTabs(screen.getContext());
        screen.setTheme(Theme.FREE_LIGHT);
        screen.setLanguage(Language.EN);

        screen.setTabs(first);
        screen.setTabs(first);

        assertEquals(1, first.themeCalls);
        assertEquals(1, first.languageCalls);

        screen.setTabs(replacement);
        assertEquals(1, replacement.themeCalls);
        assertEquals(1, replacement.languageCalls);

        screen.setTheme(Theme.FREE_LIGHT);
        screen.setLanguage(Language.EN);
        assertEquals(2, replacement.themeCalls);
        assertEquals(2, replacement.languageCalls);
        assertEquals(1, first.themeCalls);
        assertEquals(1, first.languageCalls);
    }

    @Test
    public void testPanelsInitializeOnlyNewLogicalIdentities() {
        CountingPanel first = new CountingPanel(screen.getContext());
        CountingPanel second = new CountingPanel(screen.getContext());
        CountingPanel replacement = new CountingPanel(screen.getContext());
        screen.setTheme(Theme.FREE_LIGHT);
        screen.setLanguage(Language.EN);

        screen.setPanels(new Panel[] {first, second});
        screen.setPanels(new Panel[] {second, first});

        assertEquals(1, first.themeCalls);
        assertEquals(1, first.languageCalls);
        assertEquals(1, second.themeCalls);
        assertEquals(1, second.languageCalls);

        screen.setPanels(new Panel[] {second, replacement});
        assertEquals(1, second.themeCalls);
        assertEquals(1, second.languageCalls);
        assertEquals(1, replacement.themeCalls);
        assertEquals(1, replacement.languageCalls);

        screen.setPanels(new Panel[] {second});
        screen.setPanels(new Panel[] {second, first});
        assertEquals(2, first.themeCalls);
        assertEquals(2, first.languageCalls);
    }

    @Test
    public void testThemeSnapshotSkipsPanelsRemovedByTabsCallback() {
        CountingPanel removed = new CountingPanel(screen.getContext());
        CountingPanel replacement = new CountingPanel(screen.getContext());
        CountingTabs tabs = new CountingTabs(screen.getContext()) {
            @Override
            public void setTheme(Theme theme) {
                super.setTheme(theme);
                screen.setPanels(new Panel[] {replacement});
            }
        };
        screen.setPanels(new Panel[] {removed});
        screen.setTabs(tabs);

        screen.setTheme(Theme.FREE_LIGHT);

        assertEquals(0, removed.themeCalls);
        assertEquals(1, replacement.themeCalls);
    }

    @Test
    public void testLanguageSnapshotSkipsPanelsRemovedByTabsCallback() {
        CountingPanel removed = new CountingPanel(screen.getContext());
        CountingPanel replacement = new CountingPanel(screen.getContext());
        CountingTabs tabs = new CountingTabs(screen.getContext()) {
            @Override
            public void setLanguage(Language language) {
                super.setLanguage(language);
                screen.setPanels(new Panel[] {replacement});
            }
        };
        screen.setPanels(new Panel[] {removed});
        screen.setTabs(tabs);

        screen.setLanguage(Language.EN);

        assertEquals(0, removed.languageCalls);
        assertEquals(1, replacement.languageCalls);
    }

    @Test
    public void testReentrantTabsReplacementDoesNotAttachStaleTabs() {
        CountingTabs replacement = new CountingTabs(screen.getContext());
        CountingTabs stale = new CountingTabs(screen.getContext()) {
            @Override
            public void setTheme(Theme theme) {
                super.setTheme(theme);
                screen.setTabs(replacement);
            }
        };
        screen.setTheme(Theme.FREE_LIGHT);
        screen.setLanguage(Language.EN);

        screen.setTabs(stale);

        assertSame(replacement, screen.getTabs());
        assertSame(screen.getTabsScrollView(), replacement.getParent());
        assertNull(stale.getParent());
        assertEquals(1, stale.themeCalls);
        assertEquals(0, stale.languageCalls);
        assertEquals(1, replacement.themeCalls);
        assertEquals(1, replacement.languageCalls);
    }

    @Test
    public void testSameIdentityTabsReentryDoesNotResumeStaleOperation() {
        CountingTabs replacement = new CountingTabs(screen.getContext());
        boolean[] armed = {false};
        CountingTabs stale = new CountingTabs(screen.getContext()) {
            @Override
            public void setTopPadding(int topPadding) {
                super.setTopPadding(topPadding);
                if (armed[0]) {
                    armed[0] = false;
                    screen.setTabs(replacement);
                }
            }
        };
        screen.setTabs(stale);
        armed[0] = true;

        screen.setTabs(stale);

        assertSame(replacement, screen.getTabs());
        assertSame(screen.getTabsScrollView(), replacement.getParent());
        assertNull(stale.getParent());
    }

    @Test
    public void testOldTabsListenerRemovalReentryWinsOuterReplacement() {
        CountingTabs requested = new CountingTabs(screen.getContext());
        CountingTabs winner = new CountingTabs(screen.getContext());
        boolean[] armed = {false};
        CountingTabs old = new CountingTabs(screen.getContext()) {
            @Override
            public void removeOnTabChangeListener(OnTabChangeListener listener) {
                super.removeOnTabChangeListener(listener);
                if (armed[0]) {
                    armed[0] = false;
                    screen.setTabs(winner);
                }
            }
        };
        screen.setTabs(old);
        armed[0] = true;

        screen.setTabs(requested);

        assertSame(winner, screen.getTabs());
        assertSame(screen.getTabsScrollView(), winner.getParent());
        assertNull(old.getParent());
        assertNull(requested.getParent());
    }

    @Test
    public void testAttachedOldTabsDetachReentryWinsOuterReplacement() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        CountingTabs requested = new CountingTabs(activity);
        CountingTabs winner = new CountingTabs(activity);
        boolean[] armed = {false};
        CountingTabs old = new CountingTabs(activity) {
            @Override
            protected void onDetachedFromWindow() {
                super.onDetachedFromWindow();
                if (armed[0]) {
                    armed[0] = false;
                    screen.setTabs(winner);
                }
            }
        };
        activity.setContentView(screen);
        screen.setTabs(old);
        armed[0] = true;

        screen.setTabs(requested);

        assertSame(winner, screen.getTabs());
        assertSame(screen.getTabsScrollView(), winner.getParent());
        assertNull(old.getParent());
        assertNull(requested.getParent());
    }

    @Test
    public void testCandidateTabsAttachReentryDoesNotInstallStaleObserver() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        CountingTabs winner = new CountingTabs(activity);
        CountingTabs candidate = new CountingTabs(activity) {
            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                screen.setTabs(winner);
            }
        };
        activity.setContentView(screen);

        screen.setTabs(candidate);

        assertSame(winner, screen.getTabs());
        assertSame(screen.getTabsScrollView(), winner.getParent());
        assertNull(candidate.getParent());
    }

    @Test
    public void testReentrantThemePanelReplacementWinsOuterTransaction() {
        CountingPanel replacement = new CountingPanel(screen.getContext());
        CountingPanel stale = new CountingPanel(screen.getContext()) {
            @Override
            public void setTheme(Theme theme) {
                super.setTheme(theme);
                screen.setPanels(new Panel[] {replacement});
            }
        };
        Tabs tabs = configuredTabs();
        tabs.setSelectedValue("tab1", false);
        screen.setTabs(tabs);
        screen.setTheme(Theme.FREE_LIGHT);

        screen.setPanels(new Panel[] {stale});

        assertArrayEquals(new Panel[] {replacement}, screen.getPanels());
        assertSame(replacement, screen.getActivePanel());
        assertSame(screen, screen.getPanelWrapper(0).getParent());
        assertNull(stale.getParent());
    }

    @Test
    public void testReentrantLanguagePanelReplacementWinsOuterTransaction() {
        CountingPanel replacement = new CountingPanel(screen.getContext());
        CountingPanel stale = new CountingPanel(screen.getContext()) {
            @Override
            public void setLanguage(Language language) {
                super.setLanguage(language);
                screen.setPanels(new Panel[] {replacement});
            }
        };
        Tabs tabs = configuredTabs();
        tabs.setSelectedValue("tab1", false);
        screen.setTabs(tabs);
        screen.setLanguage(Language.EN);

        screen.setPanels(new Panel[] {stale});

        assertArrayEquals(new Panel[] {replacement}, screen.getPanels());
        assertSame(replacement, screen.getActivePanel());
        assertSame(screen, screen.getPanelWrapper(0).getParent());
        assertNull(stale.getParent());
    }

    @Test
    public void testAttachedPanelDetachReentryWinsOuterTransaction() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        CountingPanel winner = new CountingPanel(activity);
        CountingPanel requested = new CountingPanel(activity);
        boolean[] armed = {false};
        CountingPanel old = new CountingPanel(activity) {
            @Override
            protected void onDetachedFromWindow() {
                super.onDetachedFromWindow();
                if (armed[0]) {
                    armed[0] = false;
                    screen.setPanels(new Panel[] {winner});
                }
            }
        };
        activity.setContentView(screen);
        Tabs tabs = configuredTabs();
        tabs.setSelectedValue("tab1", false);
        screen.setTabs(tabs);
        screen.setPanels(new Panel[] {old});
        armed[0] = true;

        screen.setPanels(new Panel[] {requested});

        assertArrayEquals(new Panel[] {winner}, screen.getPanels());
        assertSame(winner, screen.getActivePanel());
        assertSame(screen, screen.getPanelWrapper(0).getParent());
        assertNull(old.getParent());
        assertNull(requested.getParent());
    }

    private static int countToastChildren(Screen screen) {
        int count = 0;
        for (int index = 0; index < screen.getChildCount(); index++) {
            if (screen.getChildAt(index) instanceof Toast) {
                count++;
            }
        }
        return count;
    }

    private Tabs configuredTabs() {
        Tabs tabs = new Tabs(screen.getContext());
        tabs.setTheme(Theme.FREE_LIGHT);
        tabs.setLanguage(Language.EN);
        tabs.setItems(createTestTabItems());
        return tabs;
    }

    private static class CountingPanel extends Panel {
        int themeCalls;
        int languageCalls;

        CountingPanel(android.content.Context context) {
            super(context);
        }

        @Override
        public void setTheme(Theme theme) {
            themeCalls++;
            super.setTheme(theme);
        }

        @Override
        public void setLanguage(Language language) {
            languageCalls++;
            super.setLanguage(language);
        }
    }

    private static class CountingTabs extends Tabs {
        int themeCalls;
        int languageCalls;

        CountingTabs(android.content.Context context) {
            super(context);
        }

        @Override
        public void setTheme(Theme theme) {
            themeCalls++;
            super.setTheme(theme);
        }

        @Override
        public void setLanguage(Language language) {
            languageCalls++;
            super.setLanguage(language);
        }
    }
}
