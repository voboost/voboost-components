package ru.voboost.components.screen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.List;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.panel.Panel;
import ru.voboost.components.tabs.TabItem;
import ru.voboost.components.tabs.Tabs;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for the Screen/Tabs Java Builder parity surface required by the Kotlin DSL
 * (handoff 5.2): {@code Screen.create(ctx, theme, language).offsets(...).animationsEnabled(...)}
 * and {@code Tabs.create(...).selectedValue(...).topPadding(...).animationsEnabled(...)}.
 */
@RunWith(RobolectricTestRunner.class)
public class ScreenBuilderParityTestUnit {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    private List<TabItem> items(String... values) {
        List<TabItem> list = new ArrayList<>();
        for (String value : values) {
            java.util.Map<String, String> labels = new java.util.HashMap<>();
            labels.put("en", value);
            list.add(new TabItem(value, labels));
        }
        return list;
    }

    @Test
    public void screenCreateThemeLanguageRemainsCompatible() {
        // The original two-arg overload must still work.
        Screen.Builder builder = Screen.create(context, Theme.FREE_DARK);
        assertNotNull(builder);
        Screen screen = builder.build();
        assertEquals(Theme.FREE_DARK, screen.getCurrentTheme());
    }

    @Test
    public void screenCreateRejectsNullLanguage() {
        try {
            Screen.create(context, Theme.FREE_DARK, null);
            fail("Expected IllegalArgumentException for null language");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void offsetsApplyBeforeTabsAndPanels() {
        Tabs tabs = Tabs.create(context, Theme.FREE_DARK, Language.EN, items("a", "b"))
                .selectedValue("a")
                .build();
        Panel[] panels = new Panel[] {
                Panel.create(context, Theme.FREE_DARK, Language.EN).build(),
                Panel.create(context, Theme.FREE_DARK, Language.EN).build(),
        };
        Screen screen = Screen.create(context, Theme.FREE_DARK, Language.EN)
                .offsets(200, 60, 5)
                .animationsEnabled(false)
                .panels(panels)
                .tabs(tabs)
                .build();

        assertEquals(200, screen.getOffsetX());
        assertEquals(60, screen.getOffsetY());
        assertEquals(5, screen.getGapX());
        assertEquals(false, screen.isAnimationsEnabled());
        assertEquals(Language.EN, screen.getCurrentLanguage());
        assertEquals(2, screen.getPanels().length);
        assertNotNull(screen.getTabs());
    }

    @Test
    public void offsetsRejectsNegativeBeforeAnyApplied() {
        Screen.Builder builder = Screen.create(context, Theme.FREE_DARK, Language.EN);
        try {
            builder.offsets(-1, 0, 0);
            fail("Expected IllegalArgumentException for negative offsetX");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        // A subsequent valid offsets() call must still apply cleanly (no partial state).
        Screen screen = builder.offsets(10, 20, 30).build();
        assertEquals(10, screen.getOffsetX());
        assertEquals(20, screen.getOffsetY());
        assertEquals(30, screen.getGapX());
    }

    @Test
    public void tabsBuilderSelectedValueTopPaddingAnimations() {
        Tabs tabs = Tabs.create(context, Theme.FREE_DARK, Language.EN, items("a", "b"))
                .selectedValue("b")
                .topPadding(42)
                .animationsEnabled(false)
                .build();

        assertEquals("b", tabs.getSelectedValue());
        assertEquals(42, tabs.getTopPadding());
        assertEquals(false, tabs.isAnimationsEnabled());
        assertNull("Built Tabs must not be attached to an external parent", tabs.getParent());
    }

    @Test
    public void tabsBuilderRejectsUnknownSelectedValueBeforeMutation() {
        try {
            Tabs.create(context, Theme.FREE_DARK, Language.EN, items("a", "b"))
                    .selectedValue("missing")
                    .build();
            fail("Expected IllegalArgumentException for unknown selected value");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("missing"));
        }
    }

    @Test
    public void tabsBuilderDefensivelyCopiesItemsList() {
        List<TabItem> mutable = items("a", "b");
        Tabs tabs = Tabs.create(context, Theme.FREE_DARK, Language.EN, mutable)
                .selectedValue("a")
                .build();
        mutable.clear();
        // The built Tabs snapshotted two items; clearing the source must not change that.
        tabs.setSelectedValue("b");
        assertEquals("b", tabs.getSelectedValue());
    }

    @Test
    public void tabsBuilderRejectsNullItemsElement() {
        List<TabItem> withNull = items("a");
        withNull.add(null);
        try {
            Tabs.create(context, Theme.FREE_DARK, Language.EN, withNull);
            fail("Expected IllegalArgumentException for null TabItem element");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    private static void assertTrue(boolean condition) {
        org.junit.Assert.assertTrue(condition);
    }

    @Test
    public void builderRejectsPanelCountMismatch() {
        Tabs tabs = Tabs.create(context, Theme.FREE_DARK, Language.EN, items("a", "b"))
                .selectedValue("a").build();
        Panel[] panels = new Panel[]{new Panel(context)}; // 1 panel, 2 tabs
        try {
            Screen.create(context, Theme.FREE_DARK, Language.EN)
                    .tabs(tabs)
                    .panels(panels)
                    .build();
            fail("Expected IllegalArgumentException for panel/tab count mismatch");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Panel count"));
        }
    }

    @Test
    public void builderAcceptsMatchingPanelAndTabCount() {
        Tabs tabs = Tabs.create(context, Theme.FREE_DARK, Language.EN, items("a"))
                .selectedValue("a").build();
        Panel[] panels = new Panel[]{new Panel(context)}; // 1 panel, 1 tab
        Screen screen = Screen.create(context, Theme.FREE_DARK, Language.EN)
                .tabs(tabs)
                .panels(panels)
                .build();
        assertNotNull(screen);
    }
}
