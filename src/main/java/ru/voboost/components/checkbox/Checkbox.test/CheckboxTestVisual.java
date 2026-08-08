package ru.voboost.components.checkbox;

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

import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.Theme;

import java.util.HashMap;
import java.util.Map;

/**
 * Visual regression tests for Checkbox component Java implementation using Roborazzi.
 *
 * <p>Each test renders the Checkbox in a meaningful theme/state combination (checked/unchecked,
 * enabled/disabled, label/description content) and captures one screenshot. Activity +
 * FrameLayout host, measured and laid out at 800x150.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class CheckboxTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/checkbox/Checkbox.screenshots";

    @Rule
    public TestName testName = new TestName();

    private Context context;
    private FrameLayout container;
    private Activity activity;

    @Before
    public void setUp() {
        // Create an Activity to attach views to (required for Roborazzi screenshot capture)
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.create().start().resume();
        activity = controller.get();
        context = activity;
        container = new FrameLayout(context);
        activity.setContentView(container);
    }

    private String getScreenshotPath() {
        return SCREENSHOT_BASE_PATH + "/" + testName.getMethodName() + ".png";
    }

    /**
     * Builds, measures, and lays out a Checkbox at a fixed 800x150 box. When a description is
     * present the box is raised to 200 so the extra text line is not clipped.
     */
    private Checkbox createCheckbox(
            Theme theme,
            boolean checked,
            boolean enabled,
            Map<String, String> label,
            Map<String, String> description) {
        Checkbox checkbox = new Checkbox(context);
        checkbox.setTheme(theme);
        checkbox.setLanguage(Language.EN);
        checkbox.setChecked(checked);
        checkbox.setEnabled(enabled);
        if (label != null) {
            checkbox.setLabel(label);
        }
        if (description != null) {
            checkbox.setDescription(description);
        }

        container.removeAllViews();
        container.addView(checkbox);

        int height = description != null ? 200 : 150;
        int widthSpec = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY);
        container.measure(widthSpec, heightSpec);
        container.layout(0, 0, 800, height);

        return checkbox;
    }

    private Map<String, String> map(String en, String ru) {
        Map<String, String> map = new HashMap<>();
        map.put("en", en);
        map.put("ru", ru);
        return map;
    }

    // ============================================================
    // ALL THEMES — bare checkbox, checked / unchecked
    // ============================================================

    @Test
    public void checkbox_free_light_unchecked() {
        Checkbox checkbox = createCheckbox(Theme.FREE_LIGHT, false, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_free_light_checked() {
        Checkbox checkbox = createCheckbox(Theme.FREE_LIGHT, true, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_free_dark_unchecked() {
        Checkbox checkbox = createCheckbox(Theme.FREE_DARK, false, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_free_dark_checked() {
        Checkbox checkbox = createCheckbox(Theme.FREE_DARK, true, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_dreamer_light_unchecked() {
        Checkbox checkbox = createCheckbox(Theme.DREAMER_LIGHT, false, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_dreamer_light_checked() {
        Checkbox checkbox = createCheckbox(Theme.DREAMER_LIGHT, true, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_dreamer_dark_unchecked() {
        Checkbox checkbox = createCheckbox(Theme.DREAMER_DARK, false, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_dreamer_dark_checked() {
        Checkbox checkbox = createCheckbox(Theme.DREAMER_DARK, true, true, null, null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // WITH LABEL — checked / unchecked across light and dark
    // ============================================================

    @Test
    public void checkbox_free_light_label_checked() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.FREE_LIGHT, true, true, map("Auto mode", "Авто режим"), null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_free_dark_label_unchecked() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.FREE_DARK, false, true, map("Enable feature", "Включить"), null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // WITH LABEL + DESCRIPTION
    // ============================================================

    @Test
    public void checkbox_dreamer_light_label_description_unchecked() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.DREAMER_LIGHT,
                        false,
                        true,
                        map("Auto mode", "Авто режим"),
                        map(
                                "Automatically adjust based on conditions",
                                "Автоматическая подстройка"));
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_dreamer_dark_label_description_checked() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.DREAMER_DARK,
                        true,
                        true,
                        map("Night mode", "Ночной режим"),
                        map("Enable dark theme for night driving", "Тёмная тема для ночи"));
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // DISABLED STATE — checked and unchecked
    // ============================================================

    @Test
    public void checkbox_free_light_disabled_unchecked() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.FREE_LIGHT, false, false, map("Disabled option", "Отключено"), null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void checkbox_free_dark_disabled_checked() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.FREE_DARK, true, false, map("Disabled option", "Отключено"), null);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // LANGUAGE — Russian interface with full content
    // ============================================================

    @Test
    public void checkbox_dreamer_dark_russian_full() {
        Checkbox checkbox =
                createCheckbox(
                        Theme.DREAMER_DARK,
                        true,
                        true,
                        map("Enable", "Включить"),
                        map("Allow this feature", "Разрешить эту функцию"));
        checkbox.setLanguage(Language.RU);
        captureRoboImage(checkbox, getScreenshotPath(), new RoborazziOptions());
    }
}
