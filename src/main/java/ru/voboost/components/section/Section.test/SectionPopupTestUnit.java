package ru.voboost.components.section;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.Theme;

@RunWith(RobolectricTestRunner.class)
public class SectionPopupTestUnit {

    private Activity activity;

    @Before
    public void setUp() {
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.create().start().resume();
        activity = controller.get();
    }

    @Test
    public void testCreate() {
        SectionPopup popup = new SectionPopup(activity);
        assertNotNull(popup);
        assertFalse(popup.isShowing());
    }

    @Test
    public void testShow() {
        SectionPopup popup = new SectionPopup(activity);
        popup.setTheme(Theme.FREE_DARK);
        popup.setLanguage(Language.EN);
        Map<String, String> title = new HashMap<>();
        title.put("en", "Power mode");
        Map<String, String> text1 = new HashMap<>();
        text1.put("en", "Help text");
        popup.setTitle(title);
        popup.setBlocks(java.util.Collections.singletonList(
                new Section.PopupBlock(null, text1)));
        popup.show();
        assertTrue(popup.isShowing());
        popup.dismiss();
    }

    @Test
    public void testShowMultipleBlocks() {
        SectionPopup popup = new SectionPopup(activity);
        popup.setTheme(Theme.FREE_DARK);
        popup.setLanguage(Language.EN);
        Map<String, String> title = new HashMap<>();
        title.put("en", "Power mode");

        Map<String, String> block1Title = new HashMap<>();
        block1Title.put("en", "Pure EV");
        Map<String, String> block1Text = new HashMap<>();
        block1Text.put("en", "Description...");

        Map<String, String> block2Title = new HashMap<>();
        block2Title.put("en", "HEV");
        Map<String, String> block2Text = new HashMap<>();
        block2Text.put("en", "Description...");

        popup.setTitle(title);
        popup.setBlocks(java.util.Arrays.asList(
                new Section.PopupBlock(block1Title, block1Text),
                new Section.PopupBlock(block2Title, block2Text)
        ));
        popup.show();
        assertTrue(popup.isShowing());
        popup.dismiss();
    }

    @Test
    public void testShowWithoutThemeIsNoOp() {
        SectionPopup popup = new SectionPopup(activity);
        popup.show();
        assertFalse(popup.isShowing());
    }

    @Test
    public void testMissingLanguageFallsBackAndVisibleLanguageChangeRebuildsContent() {
        SectionPopup popup = new SectionPopup(activity);
        popup.setTheme(Theme.FREE_DARK);
        popup.setLanguage(Language.EN);
        Map<String, String> title = new LinkedHashMap<>();
        title.put("ru", "Русский заголовок");
        title.put("en", "English title");
        popup.setTitle(title);
        popup.setBlocks(java.util.Collections.singletonList(
                new Section.PopupBlock(null, Map.of("ru", "Русский текст"))));

        popup.show();
        assertTrue(collectText(popup.getOverlayView()).contains("English title"));
        assertTrue(collectText(popup.getOverlayView()).contains("Русский текст"));

        popup.setLanguage(Language.RU);

        List<String> updated = collectText(popup.getOverlayView());
        assertTrue(updated.contains("Русский заголовок"));
        assertTrue(updated.contains("Русский текст"));
        assertFalse(updated.contains("English title"));
        popup.dismiss();
    }

    @Test
    public void testTitleBlocksAndMapsAreSnapshottedBeforeShow() {
        SectionPopup popup = new SectionPopup(activity);
        popup.setTheme(Theme.FREE_DARK);
        popup.setLanguage(Language.EN);
        Map<String, String> title = new LinkedHashMap<>();
        title.put("ru", "Original title");
        Map<String, String> body = new LinkedHashMap<>();
        body.put("ru", "Original body");
        List<Section.PopupBlock> blocks = new ArrayList<>();
        blocks.add(new Section.PopupBlock(null, body));
        popup.setTitle(title);
        popup.setBlocks(blocks);

        title.put("ru", "Mutated title");
        body.put("ru", "Mutated body");
        blocks.clear();
        popup.show();

        List<String> rendered = collectText(popup.getOverlayView());
        assertTrue(rendered.contains("Original title"));
        assertTrue(rendered.contains("Original body"));
        assertEquals(2, rendered.size());
        popup.dismiss();
    }

    @Test
    public void testSectionPublicSettersUpdateAndClearVisiblePopup() {
        Section section = new Section(activity);
        section.setTheme(Theme.FREE_DARK);
        section.setLanguage(Language.EN);
        section.setTitle(Map.of("en", "Old title", "ru", "Старый заголовок"));
        section.setPopupText(Map.of("en", "Old body", "ru", "Старый текст"));
        section.showPopup();
        assertTrue(collectText(section.getPopupOverlayView()).contains("Old title"));

        section.setLanguage(Language.RU);
        assertTrue(collectText(section.getPopupOverlayView()).contains("Старый заголовок"));

        section.setTitle(Map.of("en", "New title", "ru", "Новый заголовок"));
        section.setPopupText(Map.of("en", "New body", "ru", "Новый текст"));
        List<String> replaced = collectText(section.getPopupOverlayView());
        assertTrue(replaced.contains("Новый заголовок"));
        assertTrue(replaced.contains("Новый текст"));
        assertFalse(replaced.contains("Старый текст"));

        section.setPopupText((Map<String, String>) null);
        assertFalse(section.hasPopupText());
        assertFalse(collectText(section.getPopupOverlayView()).contains("Новый текст"));
    }

    private static List<String> collectText(View view) {
        List<String> result = new ArrayList<>();
        collectText(view, result);
        return result;
    }

    private static void collectText(View view, List<String> result) {
        if (view instanceof TextView) {
            result.add(((TextView) view).getText().toString());
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                collectText(group.getChildAt(index), result);
            }
        }
    }
}
