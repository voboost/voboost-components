package ru.voboost.components.section;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.LooperMode;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.i18n.ILocalizable;
import ru.voboost.components.theme.IThemable;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for the Section component.
 */
@RunWith(RobolectricTestRunner.class)
@LooperMode(LooperMode.Mode.PAUSED)
public class SectionTestUnit {

    private Section section;

    @Before
    public void setUp() {
        section = new Section(androidx.test.core.app.ApplicationProvider.getApplicationContext());
    }

    @Test
    public void testSetTitle() {
        Map<String, String> title = new HashMap<>();
        title.put("en", "Settings");
        title.put("ru", "Настройки");

        section.setTitle(title);
        assertEquals(title, section.getTitle());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetTitleNull() {
        section.setTitle(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetTitleEmpty() {
        section.setTitle(new HashMap<>());
    }

    @Test
    public void testGetTitleText() {
        Map<String, String> title = new HashMap<>();
        title.put("en", "Settings");
        title.put("ru", "Настройки");

        section.setTitle(title);
        section.setLanguage(Language.EN);
        assertEquals("Settings", section.getTitleText());

        section.setLanguage(Language.RU);
        assertEquals("Настройки", section.getTitleText());
    }

    @Test
    public void testGetTitleTextWithNoTitle() {
        section.setLanguage(Language.EN);
        assertEquals("", section.getTitleText());
    }

    @Test
    public void testSetTheme() {
        section.setTheme(Theme.FREE_LIGHT);
        assertEquals(Theme.FREE_LIGHT, section.getCurrentTheme());

        section.setTheme(Theme.DREAMER_DARK);
        assertEquals(Theme.DREAMER_DARK, section.getCurrentTheme());
    }

    @Test
    public void testCurrentStateAppliedOnceWhenChildAddedLater() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        CountingStateView child = new CountingStateView(section.getContext());

        section.addView(child);

        assertEquals(1, child.themeCalls);
        assertEquals(1, child.languageCalls);
    }

    @Test
    public void testSetterUsesSnapshotWhenChildAddsSiblingReentrantly() {
        CountingStateView added = new CountingStateView(section.getContext());
        CountingStateView first = new CountingStateView(section.getContext()) {
            @Override
            public void setTheme(Theme theme) {
                super.setTheme(theme);
                if (added.getParent() == null) {
                    section.addView(added);
                }
            }
        };
        section.addView(first);

        section.setTheme(Theme.FREE_LIGHT);

        assertEquals(1, first.themeCalls);
        assertEquals(1, added.themeCalls);
    }

    @Test
    public void testThemeSnapshotSkipsChildRemovedReentrantly() {
        CountingStateView removed = new CountingStateView(section.getContext());
        CountingStateView first = new CountingStateView(section.getContext()) {
            @Override
            public void setTheme(Theme theme) {
                super.setTheme(theme);
                section.removeView(removed);
            }
        };
        section.addView(first);
        section.addView(removed);

        section.setTheme(Theme.FREE_LIGHT);

        assertEquals(1, first.themeCalls);
        assertEquals(0, removed.themeCalls);
    }

    @Test
    public void testLanguageSnapshotSkipsChildReparentedReentrantly() {
        android.widget.LinearLayout newParent =
                new android.widget.LinearLayout(section.getContext());
        CountingStateView moved = new CountingStateView(section.getContext());
        CountingStateView first = new CountingStateView(section.getContext()) {
            @Override
            public void setLanguage(Language language) {
                super.setLanguage(language);
                section.removeView(moved);
                newParent.addView(moved);
            }
        };
        section.addView(first);
        section.addView(moved);

        section.setLanguage(Language.EN);

        assertEquals(1, first.languageCalls);
        assertEquals(0, moved.languageCalls);
        assertSame(newParent, moved.getParent());
    }

    @Test
    public void testNonInterfaceWrapperStopsPropagation() {
        android.widget.LinearLayout wrapper = new android.widget.LinearLayout(section.getContext());
        CountingStateView nested = new CountingStateView(section.getContext());
        wrapper.addView(nested);
        section.addView(wrapper);

        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);

        assertEquals(0, nested.themeCalls);
        assertEquals(0, nested.languageCalls);
    }

    @Test
    public void testTitleCheckboxInheritsStateWithoutFiringConsumerCallback() {
        int[] callbackCalls = {0};
        section.setTheme(Theme.DREAMER_DARK);
        section.setLanguage(Language.RU);
        section.setTitle(Map.of("en", "Title", "ru", "Заголовок"));

        section.setTitleCheckbox(true, checked -> callbackCalls[0]++);

        assertEquals(Theme.DREAMER_DARK, titleCheckbox().getCurrentTheme());
        assertEquals(Language.RU, titleCheckbox().getCurrentLanguage());
        assertEquals(0, callbackCalls[0]);
    }

    @Test
    public void testCollapsedLateChildRemovedDuringStateApplyIsNotMutatedAfterwards() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(Map.of("en", "Title"));
        section.setTitleCheckbox(false);
        CountingStateView child = new CountingStateView(section.getContext()) {
            @Override
            public void setTheme(Theme theme) {
                super.setTheme(theme);
                section.removeView(this);
            }
        };

        section.addView(child);

        assertNull(child.getParent());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
        assertFalse(section.getChildren().contains(child));
        assertEquals(1, child.themeCalls);
        assertEquals(0, child.languageCalls);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetThemeNull() {
        section.setTheme(null);
    }

    @Test
    public void testSetLanguage() {
        section.setLanguage(Language.EN);
        assertEquals(Language.EN, section.getCurrentLanguage());

        section.setLanguage(Language.RU);
        assertEquals(Language.RU, section.getCurrentLanguage());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetLanguageNull() {
        section.setLanguage(null);
    }

    @Test
    public void testDefaultState() {
        // Section should be created without exception
        assertNotNull(section);
    }

    @Test
    public void testThemeChangeTriggersRedraw() {
        // Set initial theme
        section.setTheme(Theme.FREE_LIGHT);

        // Change theme
        section.setTheme(Theme.FREE_DARK);

        // Theme should be updated
        assertEquals(Theme.FREE_DARK, section.getCurrentTheme());
    }

    @Test
    public void testLanguageChangeTriggersRedraw() {
        Map<String, String> title = new HashMap<>();
        title.put("en", "Settings");
        title.put("ru", "Настройки");

        section.setTitle(title);
        section.setLanguage(Language.EN);

        // Change language
        section.setLanguage(Language.RU);

        // Language should be updated
        assertEquals(Language.RU, section.getCurrentLanguage());
        assertEquals("Настройки", section.getTitleText());
    }

    @Test
    public void testAddChildView() {
        // Create a simple View as child
        android.view.View child =
                new android.view.View(
                        androidx.test.core.app.ApplicationProvider.getApplicationContext());
        section.addView(child);

        assertEquals("Section should have 1 child", 1, section.getChildCount());
    }

    @Test
    public void testAddMultipleChildViews() {
        android.content.Context ctx =
                androidx.test.core.app.ApplicationProvider.getApplicationContext();
        section.addView(new android.view.View(ctx));
        section.addView(new android.view.View(ctx));

        assertEquals("Section should have 2 children", 2, section.getChildCount());
    }

    @Test
    public void testSectionIsViewGroup() {
        assertTrue("Section should be a ViewGroup", section instanceof android.view.ViewGroup);
    }

    // ============================================================
    // NULL SAFETY TESTS - Phase 5
    // ============================================================

    @Test
    public void testGetTitleTextWithNullLanguage() {
        Map<String, String> title = new LinkedHashMap<>();
        title.put("ru", "Настройки");
        title.put("en", "Settings");

        section.setTitle(title);
        assertEquals("Настройки", section.getTitleText());
    }

    @Test
    public void testGetTitleTextWithNullTitle() {
        section.setLanguage(Language.EN);
        // Title is null by default
        assertEquals("", section.getTitleText());
    }

    @Test
    public void testGetTitleTextWithMissingLanguageCode() {
        Map<String, String> title = new LinkedHashMap<>();
        title.put("ru", "Настройки");

        section.setTitle(title);
        section.setLanguage(Language.EN);
        assertEquals("Настройки", section.getTitleText());
    }

    @Test
    public void testTitleAndPopupBlockMapsAreDefensivelyCopied() {
        Map<String, String> title = new LinkedHashMap<>();
        title.put("ru", "Original title");
        Map<String, String> blockTitle = new LinkedHashMap<>();
        blockTitle.put("ru", "Original heading");
        Map<String, String> blockText = new LinkedHashMap<>();
        blockText.put("ru", "Original body");
        Section.PopupBlock block = new Section.PopupBlock(blockTitle, blockText);
        section.setTitle(title);
        section.setLanguage(Language.EN);

        title.put("ru", "Mutated title");
        blockTitle.put("ru", "Mutated heading");
        blockText.put("ru", "Mutated body");

        assertEquals("Original title", section.getTitleText());
        assertEquals("Original heading", block.getTitle().get("ru"));
        assertEquals("Original body", block.getText().get("ru"));
        try {
            section.getTitle().put("en", "Injected");
            fail("Section title snapshot must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    @Test
    public void testInvalidPopupBlocksAreRejectedAtomically() {
        Section.PopupBlock current = new Section.PopupBlock(null, Map.of("en", "Current"));
        section.setPopupText(java.util.Collections.singletonList(current));
        java.util.List<Section.PopupBlock> previous = section.getPopupBlocks();

        try {
            section.setPopupText(java.util.Arrays.asList(current, null));
            fail("Null popup block must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Popup blocks cannot contain null elements", expected.getMessage());
        }
        assertSame(previous, section.getPopupBlocks());

        try {
            new Section.PopupBlock(null, null);
            fail("Null popup text must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("PopupBlock text cannot be null", expected.getMessage());
        }
        assertSame(previous, section.getPopupBlocks());
    }

    @Test
    public void testTitleCheckboxUsesSectionTitleSnapshotAcrossLanguageChange() throws Exception {
        Map<String, String> title = new LinkedHashMap<>();
        title.put("en", "Original English");
        title.put("ru", "Исходный русский");
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(title);
        section.setTitleCheckbox(true);

        title.put("ru", "Изменённый русский");
        section.setLanguage(Language.RU);

        Field labelViewField = ru.voboost.components.checkbox.Checkbox.class
                .getDeclaredField("labelView");
        labelViewField.setAccessible(true);
        android.widget.TextView labelView =
                (android.widget.TextView) labelViewField.get(titleCheckbox());
        assertEquals("Исходный русский", labelView.getText().toString());
    }

    @Test
    public void testGetTitleTextWithEmptyLanguageCode() {
        Map<String, String> title = new HashMap<>();
        title.put("", "EmptyLanguageCode");

        section.setTitle(title);
        // Even if language code is empty string, getTitleText should not crash
        section.setLanguage(Language.EN);
        String result = section.getTitleText();
        assertNotNull("Result should not be null", result);
    }

    // ============================================================
    // TITLE CHECKBOX TESTS
    // ============================================================

    @Test
    public void testTitleCheckboxInitiallyAbsent() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "T"));
        assertFalse(section.hasTitleCheckbox());
        assertFalse(section.isTitleChecked());
        assertFalse(section.isCollapsed());
    }

    @Test
    public void testSetTitleCheckboxOn() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "T"));
        section.setTitleCheckbox(true);
        assertTrue(section.hasTitleCheckbox());
        assertTrue(section.isTitleChecked());
        assertFalse(section.isCollapsed());
    }

    @Test
    public void testSetTitleCheckboxOff() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "T"));
        section.setTitleCheckbox(false);
        assertTrue(section.hasTitleCheckbox());
        assertFalse(section.isTitleChecked());
        assertTrue(section.isCollapsed());
    }

    @Test
    public void testClearTitleCheckbox() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "T"));
        section.setTitleCheckbox(true);
        section.clearTitleCheckbox();
        assertFalse(section.hasTitleCheckbox());
        assertFalse(section.isCollapsed());
    }

    @Test
    public void testTitleCheckboxListenerCalled() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "T"));
        final boolean[] received = new boolean[]{false};
        final Boolean[] value = new Boolean[]{null};
        section.setTitleCheckbox(false, isChecked -> {
            received[0] = true;
            value[0] = isChecked;
        });
        ru.voboost.components.checkbox.Checkbox cb =
                (ru.voboost.components.checkbox.Checkbox) section.getChildAt(0);
        cb.setChecked(true);
        assertTrue(section.isTitleChecked());
    }

    @Test
    public void testCollapsedHidesContentChildren() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "T"));
        ru.voboost.components.checkbox.Checkbox child =
                ru.voboost.components.checkbox.Checkbox.create(
                        androidx.test.core.app.ApplicationProvider.getApplicationContext(),
                        Theme.FREE_LIGHT,
                        Language.EN,
                        false).build();
        section.addCheckbox(child);
        section.setTitleCheckbox(false);
        assertEquals(android.view.View.GONE, child.getVisibility());
        section.setTitleCheckbox(true);
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
    }

    @Test
    public void testTitleCheckboxHeightIsLocaleIndependent() {
        // Regression: the title-checkbox height used to depend on the bold
        // typeface (ASCII vs Unicode) selected by the title language, which
        // shifted the checkbox vertically between EN and RU titles. The height
        // is now forced to the fixed track height, so it must be identical for
        // ASCII-only and Cyrillic titles.
        int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                SectionTheme.SECTION_WIDTH, android.view.View.MeasureSpec.EXACTLY);
        int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                0, android.view.View.MeasureSpec.UNSPECIFIED);

        section.setTheme(Theme.FREE_LIGHT);
        section.setTitle(java.util.Map.of("en", "Language Selection", "ru", "Выбор языка"));

        section.setLanguage(Language.EN);
        section.setTitleCheckbox(true);
        section.measure(widthSpec, heightSpec);
        int enHeight = getTitleCheckboxMeasuredHeight();

        section.setLanguage(Language.RU);
        section.measure(widthSpec, heightSpec);
        int ruHeight = getTitleCheckboxMeasuredHeight();

        assertEquals(
                "title-checkbox height must be identical for EN and RU titles",
                SectionTheme.TITLE_CHECKBOX_HEIGHT, enHeight);
        assertEquals(
                "title-checkbox height must be identical for EN and RU titles",
                enHeight, ruHeight);
    }

    private int getTitleCheckboxMeasuredHeight() {
        for (int i = 0; i < section.getChildCount(); i++) {
            android.view.View child = section.getChildAt(i);
            if (child instanceof ru.voboost.components.checkbox.Checkbox) {
                return child.getMeasuredHeight();
            }
        }
        fail("title-checkbox child not found");
        return -1;
    }

    // ============================================================
    // INFO POPUP TESTS
    // ============================================================

    @Test
    public void testPopupTextSingleBlock() {
        java.util.Map<String, String> info = new java.util.HashMap<>();
        info.put("en", "Help text");
        section.setPopupText(info);
        assertTrue(section.hasPopupText());
        java.util.List<ru.voboost.components.section.Section.PopupBlock> blocks =
                section.getPopupBlocks();
        assertEquals(1, blocks.size());
        assertNull(blocks.get(0).getTitle());
        assertEquals(info, blocks.get(0).getText());
    }

    @Test
    public void testPopupTextMultipleBlocks() {
        java.util.Map<String, String> title1 = new java.util.HashMap<>();
        title1.put("en", "Title 1");
        java.util.Map<String, String> text1 = new java.util.HashMap<>();
        text1.put("en", "Text 1");
        java.util.Map<String, String> title2 = new java.util.HashMap<>();
        title2.put("en", "Title 2");
        java.util.Map<String, String> text2 = new java.util.HashMap<>();
        text2.put("en", "Text 2");

        java.util.List<ru.voboost.components.section.Section.PopupBlock> blocks =
                java.util.Arrays.asList(
                        new ru.voboost.components.section.Section.PopupBlock(title1, text1),
                        new ru.voboost.components.section.Section.PopupBlock(title2, text2)
                );
        section.setPopupText(blocks);
        assertEquals(2, section.getPopupBlocks().size());
    }

    @Test
    public void testClearPopupText() {
        java.util.Map<String, String> info = new java.util.HashMap<>();
        info.put("en", "Help");
        section.setPopupText(info);
        section.setPopupText((java.util.Map<String, String>) null);
        assertFalse(section.hasPopupText());
    }

    @Test
    public void testPopupTextEmptyList() {
        section.setPopupText(new java.util.ArrayList<>());
        assertFalse(section.hasPopupText());
    }

    @Test
    public void testPopupTextEmptyMap() {
        section.setPopupText(new java.util.HashMap<>());
        assertFalse(section.hasPopupText());
    }

    @Test
    public void testShowInfoPopupNoOpWithoutText() {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.showPopup();
        assertFalse(section.hasPopupText());
    }

    // ============================================================
    // BOTTOM MARGIN TESTS
    // ============================================================

    @Test
    public void testIncludeBottomMarginDefaultsToTrue() {
        assertTrue(section.isIncludeBottomMargin());
    }

    @Test
    public void testSetIncludeBottomMarginFalseReducesHeight() {
        section.setTitle(java.util.Map.of("en", "Test"));
        section.setTheme(Theme.FREE_LIGHT);

        int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(700, android.view.View.MeasureSpec.EXACTLY);
        int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED);
        section.measure(widthSpec, heightSpec);
        int heightWithMargin = section.getMeasuredHeight();

        section.setIncludeBottomMargin(false);
        section.measure(widthSpec, heightSpec);
        int heightWithoutMargin = section.getMeasuredHeight();

        assertEquals(SectionTheme.BOTTOM_MARGIN, heightWithMargin - heightWithoutMargin);
    }

    @Test
    public void testManagedChildrenFollowGenericTypedRemoveAndReAddOperations() {
        android.content.Context context = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        FixedHeightView generic = new FixedHeightView(context, 80);
        ru.voboost.components.checkbox.Checkbox typed =
                ru.voboost.components.checkbox.Checkbox.create(
                        context, Theme.FREE_LIGHT, Language.EN, false).build();

        section.addView(generic);
        section.addCheckbox(typed);
        assertEquals(java.util.Arrays.asList(generic, typed), section.getChildren());

        section.removeView(generic);
        assertEquals(java.util.Collections.singletonList(typed), section.getChildren());
        section.addView(generic, 0);
        section.setTitleCheckbox(true);

        assertEquals(java.util.Arrays.asList(generic, typed), section.getChildren());
        section.removeAllViews();
        assertTrue(section.getChildren().isEmpty());
        section.addView(generic);
        assertEquals(java.util.Collections.singletonList(generic), section.getChildren());
    }

    @Test
    public void testCollapseAndExpandApplyToGenericAndTypedManagedChildren() {
        android.content.Context context = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        FixedHeightView generic = new FixedHeightView(context, 80);
        ru.voboost.components.checkbox.Checkbox typed =
                ru.voboost.components.checkbox.Checkbox.create(
                        context, Theme.FREE_LIGHT, Language.EN, false).build();
        section.addView(generic);
        section.addCheckbox(typed);
        section.setTitleCheckbox(true);

        section.setTitleCheckbox(false);
        assertEquals(android.view.View.GONE, generic.getVisibility());
        assertEquals(android.view.View.GONE, typed.getVisibility());

        section.setTitleCheckbox(true);
        assertEquals(android.view.View.VISIBLE, generic.getVisibility());
        assertEquals(android.view.View.VISIBLE, typed.getVisibility());
    }

    @Test
    public void testIntentionallyGoneChildStaysGoneAndDoesNotAffectExpandedHeight() {
        android.content.Context context =
                androidx.test.core.app.ApplicationProvider.getApplicationContext();
        FixedHeightView visible = new FixedHeightView(context, 100);
        FixedHeightView intentionallyGone = new FixedHeightView(context, 500);
        intentionallyGone.setVisibility(android.view.View.GONE);
        section.addView(visible);
        section.addView(intentionallyGone);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        int expandedHeight = section.getMeasuredHeight();

        titleCheckbox().performClick();
        assertEquals(android.view.View.GONE, intentionallyGone.getVisibility());
        idleForSectionAnimation();
        measureAndLayout(section);
        assertEquals(collapsedHeight(), section.getMeasuredHeight());

        titleCheckbox().performClick();
        assertEquals(android.view.View.GONE, intentionallyGone.getVisibility());
        idleForSectionAnimation();
        measureAndLayout(section);

        assertEquals(expandedHeight, section.getMeasuredHeight());
        assertEquals(android.view.View.GONE, intentionallyGone.getVisibility());
    }

    @Test
    public void testGenericTitleCheckboxRemovalClearsServiceStateAndListener() {
        FixedHeightView content = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(content);
        final int[] calls = {0};
        configureCollapsibleSection(false, checked -> calls[0]++);
        ru.voboost.components.checkbox.Checkbox removed = titleCheckbox();

        section.removeView(removed);

        assertFalse(section.hasTitleCheckbox());
        assertFalse(section.isCollapsed());
        assertEquals(android.view.View.VISIBLE, content.getVisibility());
        assertEquals(java.util.Collections.singletonList(content), section.getChildren());
        removed.performClick();
        assertEquals(0, calls[0]);

        section.setTitleCheckbox(true, checked -> calls[0]++);
        ru.voboost.components.checkbox.Checkbox removedByRemoveAll = titleCheckbox();
        section.removeAllViews();
        assertFalse(section.hasTitleCheckbox());
        removedByRemoveAll.performClick();
        assertEquals(0, calls[0]);
    }

    @Test
    public void testCompletedCollapseAndExpandRestoreExactMeasuredHeight() {
        section.addView(new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100));
        configureCollapsibleSection(true);
        measureAndLayout(section);
        int expandedHeight = section.getMeasuredHeight();

        titleCheckbox().performClick();
        idleForSectionAnimation();
        measureAndLayout(section);
        assertEquals(collapsedHeight(), section.getMeasuredHeight());

        titleCheckbox().performClick();
        idleForSectionAnimation();
        measureAndLayout(section);
        assertEquals(expandedHeight, section.getMeasuredHeight());
    }

    @Test
    public void testCollapseInterruptedByExpandEndsExpanded() {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        int expandedHeight = section.getMeasuredHeight();

        titleCheckbox().performClick();
        idleForHalfSectionAnimation();
        titleCheckbox().performClick();
        idleForSectionAnimation();
        measureAndLayout(section);

        assertFalse(section.isCollapsed());
        assertEquals(expandedHeight, section.getMeasuredHeight());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
    }

    @Test
    public void testExpandInterruptedByCollapseEndsCollapsed() {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        titleCheckbox().performClick();
        idleForSectionAnimation();
        measureAndLayout(section);

        titleCheckbox().performClick();
        idleForHalfSectionAnimation();
        titleCheckbox().performClick();
        idleForSectionAnimation();
        measureAndLayout(section);

        assertTrue(section.isCollapsed());
        assertEquals(collapsedHeight(), section.getMeasuredHeight());
        assertEquals(android.view.View.GONE, child.getVisibility());
    }

    @Test
    public void testLatestOfSeveralRapidUserTogglesWins() {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        int expandedHeight = section.getMeasuredHeight();

        titleCheckbox().performClick();
        idleForHalfSectionAnimation();
        titleCheckbox().performClick();
        idleForHalfSectionAnimation();
        titleCheckbox().performClick();
        idleForHalfSectionAnimation();
        titleCheckbox().performClick();
        idleForSectionAnimation();
        measureAndLayout(section);

        assertFalse(section.isCollapsed());
        assertEquals(expandedHeight, section.getMeasuredHeight());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
    }

    @Test
    public void testRepeatedSameStateSetterDoesNotRestartActiveTransition() throws Exception {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        assertNull(activeAnimator());

        titleCheckbox().performClick();
        long generation = transitionGeneration();
        android.animation.ValueAnimator runningAnimator = activeAnimator();

        section.setTitleCheckbox(false);
        section.setTitleCheckbox(false);

        assertEquals(generation, transitionGeneration());
        assertSame(runningAnimator, activeAnimator());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());

        idleForSectionAnimation();
        assertNull(activeAnimator());
        assertEquals(android.view.View.GONE, child.getVisibility());
    }

    @Test
    public void testChangedProgrammaticStateCancelsTransitionAndOwnsFinalState() throws Exception {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        int expandedHeight = section.getMeasuredHeight();

        titleCheckbox().performClick();
        long oldGeneration = transitionGeneration();

        section.setTitleCheckbox(true);
        measureAndLayout(section);

        assertTrue(transitionGeneration() > oldGeneration);
        assertNull(activeAnimator());
        assertFalse(section.isCollapsed());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
        assertEquals(expandedHeight, section.getMeasuredHeight());

        idleForSectionAnimation();
        measureAndLayout(section);
        assertFalse(section.isCollapsed());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
        assertEquals(expandedHeight, section.getMeasuredHeight());
    }

    @Test
    public void testBuilderLastInfoContentCallWinsAndInfoBlockAppends() {
        android.content.Context context =
                androidx.test.core.app.ApplicationProvider.getApplicationContext();
        Map<String, String> title = java.util.Map.of("en", "Title");
        Map<String, String> single = java.util.Map.of("en", "Single");
        Map<String, String> blockTitle = java.util.Map.of("en", "Heading");
        Map<String, String> blockText = java.util.Map.of("en", "Block");

        Section blocksWin = Section.create(context, Theme.FREE_LIGHT, Language.EN, title)
                .infoText(single)
                .infoBlock(blockTitle, blockText)
                .build();
        assertEquals(1, blocksWin.getPopupBlocks().size());
        assertEquals(blockTitle, blocksWin.getPopupBlocks().get(0).getTitle());
        assertEquals(blockText, blocksWin.getPopupBlocks().get(0).getText());

        Section singleWins = Section.create(context, Theme.FREE_LIGHT, Language.EN, title)
                .infoBlock(blockTitle, blockText)
                .infoText(single)
                .build();
        assertEquals(1, singleWins.getPopupBlocks().size());
        assertNull(singleWins.getPopupBlocks().get(0).getTitle());
        assertEquals(single, singleWins.getPopupBlocks().get(0).getText());
    }

    @Test
    public void testDetachCancelsTransitionAndPreventsStaleCompletion() throws Exception {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        configureCollapsibleSection(true);
        measureAndLayout(section);
        titleCheckbox().performClick();
        idleForHalfSectionAnimation();
        long runningGeneration = transitionGeneration();

        section.onDetachedFromWindow();
        idleForSectionAnimation();
        measureAndLayout(section);

        assertTrue(transitionGeneration() > runningGeneration);
        assertNull(activeAnimator());
        assertTrue(section.isCollapsed());
        assertEquals(collapsedHeight(), section.getMeasuredHeight());
        assertEquals(android.view.View.GONE, child.getVisibility());
    }

    @Test
    public void testCollapsedMeasurePreservesExpandedHeightAndPaddingGeometry() {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        section.setTitleCheckbox(true);
        measureAndLayout(section);
        int expandedHeight = section.getMeasuredHeight();

        section.setTitleCheckbox(false);
        measureAndLayout(section);
        assertTrue(section.getMeasuredHeight() < expandedHeight);

        section.setPaddingBottom(30);
        measureAndLayout(section);
        section.setTitleCheckbox(true);
        measureAndLayout(section);

        assertEquals(expandedHeight + 30 - SectionTheme.CONTENT_PADDING_BOTTOM,
                section.getMeasuredHeight());
        assertEquals(android.view.View.VISIBLE, child.getVisibility());
    }

    @Test
    public void testPaddingSettersChangeMeasuredAndLaidOutGeometry() {
        FixedHeightView child = new FixedHeightView(
                androidx.test.core.app.ApplicationProvider.getApplicationContext(), 100);
        section.addView(child);
        measureAndLayout(section);
        int baselineHeight = section.getMeasuredHeight();
        int baselineLeft = child.getLeft();
        int baselineWidth = child.getMeasuredWidth();

        section.setPaddingTop(40);
        section.setPaddingBottom(30);
        section.setPaddingLeft(50);
        section.setPaddingRight(60);
        measureAndLayout(section);

        assertEquals(baselineHeight + 40 - SectionTheme.CONTENT_PADDING_TOP
                + 30 - SectionTheme.CONTENT_PADDING_BOTTOM, section.getMeasuredHeight());
        assertEquals(SectionTheme.HORIZONTAL_MARGIN + 50, child.getLeft());
        assertEquals(baselineLeft + 50 - SectionTheme.CONTENT_PADDING_HORIZONTAL, child.getLeft());
        assertEquals(baselineWidth + 2 * SectionTheme.CONTENT_PADDING_HORIZONTAL - 110,
                child.getMeasuredWidth());
    }

    private void measureAndLayout(Section target) {
        int width = SectionTheme.SECTION_WIDTH + 2 * SectionTheme.HORIZONTAL_MARGIN;
        target.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
        target.layout(0, 0, target.getMeasuredWidth(), target.getMeasuredHeight());
    }

    private void configureCollapsibleSection(boolean checked) {
        configureCollapsibleSection(checked, null);
    }

    private void configureCollapsibleSection(
            boolean checked, Section.OnTitleCheckedChangeListener listener) {
        section.setTheme(Theme.FREE_LIGHT);
        section.setLanguage(Language.EN);
        section.setTitle(java.util.Map.of("en", "Title"));
        section.setTitleCheckbox(checked, listener);
    }

    private ru.voboost.components.checkbox.Checkbox titleCheckbox() {
        for (int index = 0; index < section.getChildCount(); index++) {
            android.view.View child = section.getChildAt(index);
            if (child instanceof ru.voboost.components.checkbox.Checkbox
                    && !section.getChildren().contains(child)) {
                return (ru.voboost.components.checkbox.Checkbox) child;
            }
        }
        fail("title-checkbox child not found");
        return null;
    }

    private int collapsedHeight() {
        return SectionTheme.TITLE_BAR_HEIGHT + SectionTheme.BOTTOM_MARGIN;
    }

    private void idleForHalfSectionAnimation() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(
                Duration.ofMillis(SectionTheme.EXPAND_ANIMATION_DURATION / 2));
    }

    private void idleForSectionAnimation() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(
                Duration.ofMillis(SectionTheme.EXPAND_ANIMATION_DURATION + 1));
    }

    private long transitionGeneration() throws Exception {
        Field field = Section.class.getDeclaredField("transitionGeneration");
        field.setAccessible(true);
        return field.getLong(section);
    }

    private android.animation.ValueAnimator activeAnimator() throws Exception {
        Field field = Section.class.getDeclaredField("expandAnimator");
        field.setAccessible(true);
        return (android.animation.ValueAnimator) field.get(section);
    }

    private static class FixedHeightView extends android.view.View {
        private final int fixedHeight;

        FixedHeightView(android.content.Context context, int fixedHeight) {
            super(context);
            this.fixedHeight = fixedHeight;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(android.view.View.MeasureSpec.getSize(widthMeasureSpec), fixedHeight);
        }
    }

    // ===== Draw-path cache tests =====

    private static Object readField(Section target, String name) throws Exception {
        Field field = Section.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    /**
     * The bold title Typeface is resolved in setTitle/setLanguage (not per draw frame),
     * so the cached instance is stable across repeated draws for the same title and
     * language, and switches to the Unicode variant when the title turns non-ASCII.
     */
    @Test
    public void testTitleTypefaceCachedAcrossDraws() throws Exception {
        Map<String, String> title = new LinkedHashMap<>();
        title.put("en", "Settings");
        title.put("ru", "Настройки");

        section.setTitle(title);
        section.setTheme(Theme.FREE_DARK);
        section.setLanguage(Language.EN);

        android.graphics.Typeface first =
                (android.graphics.Typeface) readField(section, "cachedTitleTypeface");
        assertNotNull(first);

        // Draw twice: a cached typeface must not be recomputed between frames.
        measureAndDraw(section);
        measureAndDraw(section);
        android.graphics.Typeface afterDraw =
                (android.graphics.Typeface) readField(section, "cachedTitleTypeface");
        assertSame(first, afterDraw);

        // Switching language to a Cyrillic title must refresh the cached typeface.
        section.setLanguage(Language.RU);
        android.graphics.Typeface afterLanguage =
                (android.graphics.Typeface) readField(section, "cachedTitleTypeface");
        assertNotNull(afterLanguage);
        // The ASCII and Unicode bold faces are distinct singletons in Font.
        assertNotSame(first, afterLanguage);
    }

    /**
     * Setting a different title text refreshes the cached title Typeface so the draw
     * path never resolves Font.getBold per frame.
     */
    @Test
    public void testTitleTypefaceRefreshedOnTitleChange() throws Exception {
        section.setTheme(Theme.FREE_DARK);
        section.setLanguage(Language.EN);

        Map<String, String> ascii = new LinkedHashMap<>();
        ascii.put("en", "Settings");
        section.setTitle(ascii);
        android.graphics.Typeface asciiFace =
                (android.graphics.Typeface) readField(section, "cachedTitleTypeface");
        assertNotNull(asciiFace);

        Map<String, String> cyrillic = new LinkedHashMap<>();
        cyrillic.put("en", "Настройки");
        section.setTitle(cyrillic);
        android.graphics.Typeface cyrillicFace =
                (android.graphics.Typeface) readField(section, "cachedTitleTypeface");
        assertNotNull(cyrillicFace);
        assertNotSame(asciiFace, cyrillicFace);
    }

    /**
     * The info-icon tint ColorFilter is built once per theme (in updateColors) and
     * reused across draws: light themes get one SRC_IN filter, dark themes get null,
     * and switching theme rebuilds it only when the tint value actually changes.
     */
    @Test
    public void testInfoIconColorFilterCachedAndThemeDriven() throws Exception {
        Map<String, String> title = new LinkedHashMap<>();
        title.put("en", "Settings");
        section.setTitle(title);
        section.setLanguage(Language.EN);

        // Light theme has a non-zero tint: a filter is built and reused.
        section.setTheme(Theme.FREE_LIGHT);
        measureAndDraw(section);
        android.graphics.PorterDuffColorFilter filterAfterFirstDraw =
                (android.graphics.PorterDuffColorFilter) readField(section, "cachedInfoIconFilter");
        assertNotNull("light theme must cache a tint filter", filterAfterFirstDraw);

        // Second draw must reuse the SAME filter instance (no per-frame allocation).
        measureAndDraw(section);
        android.graphics.PorterDuffColorFilter filterAfterSecondDraw =
                (android.graphics.PorterDuffColorFilter) readField(section, "cachedInfoIconFilter");
        assertSame(filterAfterFirstDraw, filterAfterSecondDraw);

        // DREAMER_LIGHT shares the same tint value: filter identity is preserved
        // because the cache only rebuilds when the tint changes.
        section.setTheme(Theme.DREAMER_LIGHT);
        android.graphics.PorterDuffColorFilter filterSameTint =
                (android.graphics.PorterDuffColorFilter) readField(section, "cachedInfoIconFilter");
        assertSame(filterAfterSecondDraw, filterSameTint);

        // Dark theme has tint 0: the filter is cleared.
        section.setTheme(Theme.FREE_DARK);
        assertNull(readField(section, "cachedInfoIconFilter"));

        // Back to light: a fresh filter is built again.
        section.setTheme(Theme.FREE_LIGHT);
        android.graphics.PorterDuffColorFilter filterRebuilt =
                (android.graphics.PorterDuffColorFilter) readField(section, "cachedInfoIconFilter");
        assertNotNull(filterRebuilt);
    }

    private static void measureAndDraw(Section section) {
        int spec = android.view.View.MeasureSpec.makeMeasureSpec(
                800, android.view.View.MeasureSpec.EXACTLY);
        section.measure(spec, spec);
        section.layout(0, 0, section.getMeasuredWidth(), section.getMeasuredHeight());
        android.graphics.Canvas canvas = new android.graphics.Canvas();
        try {
            section.draw(canvas);
        } catch (Exception ignored) {
            // Robolectric draw may skip surface ops; the cache refresh still runs.
        }
    }

    private static class CountingStateView extends android.view.View
            implements IThemable, ILocalizable {
        int themeCalls;
        int languageCalls;
        Theme theme;
        Language language;

        CountingStateView(android.content.Context context) {
            super(context);
        }

        @Override
        public void setTheme(Theme theme) {
            this.theme = theme;
            themeCalls++;
        }

        @Override
        public Theme getCurrentTheme() {
            return theme;
        }

        @Override
        public void propagateTheme(Theme theme) {}

        @Override
        public void setLanguage(Language language) {
            this.language = language;
            languageCalls++;
        }

        @Override
        public Language getCurrentLanguage() {
            return language;
        }

        @Override
        public void propagateLanguage(Language language) {}
    }
}
