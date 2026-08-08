package ru.voboost.components.text;

import static com.github.takahirom.roborazzi.RoborazziKt.captureRoboImage;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import com.github.takahirom.roborazzi.RoborazziOptions;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.HashMap;
import java.util.Map;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.Theme;

/**
 * Visual regression tests for Text component Java implementation using Roborazzi.
 *
 * <p>
 * Captures the {@link Text} (a platform {@link android.widget.TextView} subclass) in an
 * Activity-hosted FrameLayout at the automotive 1920x720 configuration, across roles
 * (CONTROL/TITLE), all four themes, both languages (EN/RU), and short/medium/long content.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class TextTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/text/Text.screenshots";

    private static final int SCREEN_WIDTH = 1920;
    private static final int SCREEN_HEIGHT = 720;

    @Rule
    public TestName testName = new TestName();

    private Context context;
    private FrameLayout container;

    @Before
    public void setUp() {
        // Create an Activity to attach views to (required for Roborazzi screenshot capture)
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.create().start().resume();
        Activity activity = controller.get();
        context = activity;
        container = new FrameLayout(context);
        activity.setContentView(container);
    }

    private String getScreenshotPath() {
        return SCREENSHOT_BASE_PATH + "/" + testName.getMethodName() + ".png";
    }

    /**
     * Builds, attaches and lays out a Text view for capture.
     *
     * @param role     CONTROL or TITLE
     * @param theme    one of the four themes
     * @param language EN or RU
     * @param content  text to render
     */
    private Text createText(TextRole role, Theme theme, Language language, String content) {
        Text textView = new Text(context);
        textView.setText(content);
        textView.setRole(role);
        textView.setTheme(theme);
        textView.setLanguage(language);

        container.addView(textView);

        int widthSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY);
        container.measure(widthSpec, heightSpec);
        container.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        return textView;
    }

    private Map<Language, String> localizedMap(String en, String ru) {
        Map<Language, String> map = new HashMap<>();
        map.put(Language.EN, en);
        map.put(Language.RU, ru);
        return map;
    }

    // ============================================================
    // CONTROL ROLE — ALL THEMES, EN
    // ============================================================

    @Test
    public void text_control_free_dark_en() {
        createText(TextRole.CONTROL, Theme.FREE_DARK, Language.EN, "Control Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_control_free_light_en() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.EN, "Control Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_control_dreamer_dark_en() {
        createText(TextRole.CONTROL, Theme.DREAMER_DARK, Language.EN, "Control Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_control_dreamer_light_en() {
        createText(TextRole.CONTROL, Theme.DREAMER_LIGHT, Language.EN, "Control Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // CONTROL ROLE — ALL THEMES, RU
    // ============================================================

    @Test
    public void text_control_free_dark_ru() {
        createText(TextRole.CONTROL, Theme.FREE_DARK, Language.RU, "Текст Управления");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_control_free_light_ru() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.RU, "Текст Управления");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_control_dreamer_dark_ru() {
        createText(TextRole.CONTROL, Theme.DREAMER_DARK, Language.RU, "Текст Управления");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_control_dreamer_light_ru() {
        createText(TextRole.CONTROL, Theme.DREAMER_LIGHT, Language.RU, "Текст Управления");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // TITLE ROLE — ALL THEMES, EN
    // ============================================================

    @Test
    public void text_title_free_dark_en() {
        createText(TextRole.TITLE, Theme.FREE_DARK, Language.EN, "Title Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_title_free_light_en() {
        createText(TextRole.TITLE, Theme.FREE_LIGHT, Language.EN, "Title Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_title_dreamer_dark_en() {
        createText(TextRole.TITLE, Theme.DREAMER_DARK, Language.EN, "Title Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_title_dreamer_light_en() {
        createText(TextRole.TITLE, Theme.DREAMER_LIGHT, Language.EN, "Title Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // TITLE ROLE — ALL THEMES, RU
    // ============================================================

    @Test
    public void text_title_free_dark_ru() {
        createText(TextRole.TITLE, Theme.FREE_DARK, Language.RU, "Заголовок");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_title_free_light_ru() {
        createText(TextRole.TITLE, Theme.FREE_LIGHT, Language.RU, "Заголовок");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_title_dreamer_dark_ru() {
        createText(TextRole.TITLE, Theme.DREAMER_DARK, Language.RU, "Заголовок");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_title_dreamer_light_ru() {
        createText(TextRole.TITLE, Theme.DREAMER_LIGHT, Language.RU, "Заголовок");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // LOCALIZED TEXT MAP
    // ============================================================

    @Test
    public void text_localized_en() {
        Text textView = new Text(context);
        textView.setText(localizedMap("Test Text", "Тестовый Текст"));
        textView.setRole(TextRole.CONTROL);
        textView.setTheme(Theme.FREE_LIGHT);
        textView.setLanguage(Language.EN);
        container.addView(textView);
        int w = View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY);
        int h = View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY);
        container.measure(w, h);
        container.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_localized_ru() {
        Text textView = new Text(context);
        textView.setText(localizedMap("Test Text", "Тестовый Текст"));
        textView.setRole(TextRole.CONTROL);
        textView.setTheme(Theme.FREE_LIGHT);
        textView.setLanguage(Language.RU);
        container.addView(textView);
        int w = View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY);
        int h = View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY);
        container.measure(w, h);
        container.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // CONTENT LENGTH VARIATIONS
    // ============================================================

    @Test
    public void text_short_content() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.EN, "Short");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_medium_content() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.EN, "Medium Length Text");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_long_content() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.EN,
                "This is a very long text that should test text rendering and wrapping capabilities");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_empty() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.EN, "");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void text_special_chars() {
        createText(TextRole.CONTROL, Theme.FREE_LIGHT, Language.EN, "Special: !@#$%^&*()");
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }
}
