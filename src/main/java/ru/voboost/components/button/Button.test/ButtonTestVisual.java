package ru.voboost.components.button;

import static com.github.takahirom.roborazzi.RoborazziKt.captureRoboImage;

import android.app.Activity;
import android.content.Context;
import android.view.MotionEvent;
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
 * Visual regression tests for Button component Java implementation using Roborazzi.
 *
 * <p>Each test renders a single Button in a meaningful theme/style/state combination and
 * captures one screenshot. Activity + FrameLayout host, measured and laid out at 1920x720.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class ButtonTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/button/Button.screenshots";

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
     * Builds, measures, and lays out a Button at a fixed 800x120 box and attaches it to the
     * container. Pressed state is simulated by dispatching ACTION_DOWN so the visual pressed
     * feedback renders in the captured screenshot.
     */
    private Button createButton(
            Theme theme, ButtonStyle style, String text, boolean enabled, boolean pressed) {
        Button button = new Button(context);
        button.setTheme(theme);
        button.setLanguage(Language.EN);
        button.setStyle(style);
        button.setText(text);
        button.setEnabled(enabled);

        container.removeAllViews();
        container.addView(button);

        int widthSpec = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY);
        container.measure(widthSpec, heightSpec);
        container.layout(0, 0, 800, 120);

        if (pressed) {
            MotionEvent down =
                    MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 400f, 60f, 0);
            button.dispatchTouchEvent(down);
            down.recycle();
        }

        return button;
    }

    private Map<String, String> singleMap(String text) {
        Map<String, String> map = new HashMap<>();
        map.put("en", text);
        map.put("ru", text);
        return map;
    }

    // ============================================================
    // PRIMARY — all four themes, normal/pressed/disabled
    // ============================================================

    @Test
    public void button_primary_free_light_normal() {
        Button button = createButton(Theme.FREE_LIGHT, ButtonStyle.PRIMARY, "Primary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_free_light_pressed() {
        Button button = createButton(Theme.FREE_LIGHT, ButtonStyle.PRIMARY, "Primary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_free_light_disabled() {
        Button button = createButton(Theme.FREE_LIGHT, ButtonStyle.PRIMARY, "Primary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_free_dark_normal() {
        Button button = createButton(Theme.FREE_DARK, ButtonStyle.PRIMARY, "Primary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_free_dark_pressed() {
        Button button = createButton(Theme.FREE_DARK, ButtonStyle.PRIMARY, "Primary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_free_dark_disabled() {
        Button button = createButton(Theme.FREE_DARK, ButtonStyle.PRIMARY, "Primary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_dreamer_light_normal() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.PRIMARY, "Primary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_dreamer_light_pressed() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.PRIMARY, "Primary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_dreamer_light_disabled() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.PRIMARY, "Primary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_dreamer_dark_normal() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.PRIMARY, "Primary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_dreamer_dark_pressed() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.PRIMARY, "Primary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_primary_dreamer_dark_disabled() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.PRIMARY, "Primary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // SECONDARY — all four themes, normal/pressed/disabled
    // ============================================================

    @Test
    public void button_secondary_free_light_normal() {
        Button button =
                createButton(Theme.FREE_LIGHT, ButtonStyle.SECONDARY, "Secondary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_free_light_pressed() {
        Button button =
                createButton(Theme.FREE_LIGHT, ButtonStyle.SECONDARY, "Secondary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_free_light_disabled() {
        Button button =
                createButton(Theme.FREE_LIGHT, ButtonStyle.SECONDARY, "Secondary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_free_dark_normal() {
        Button button =
                createButton(Theme.FREE_DARK, ButtonStyle.SECONDARY, "Secondary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_free_dark_pressed() {
        Button button = createButton(Theme.FREE_DARK, ButtonStyle.SECONDARY, "Secondary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_free_dark_disabled() {
        Button button =
                createButton(Theme.FREE_DARK, ButtonStyle.SECONDARY, "Secondary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_dreamer_light_normal() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.SECONDARY, "Secondary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_dreamer_light_pressed() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.SECONDARY, "Secondary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_dreamer_light_disabled() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.SECONDARY, "Secondary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_dreamer_dark_normal() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.SECONDARY, "Secondary", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_dreamer_dark_pressed() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.SECONDARY, "Secondary", true, true);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_secondary_dreamer_dark_disabled() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.SECONDARY, "Secondary", false, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // CONTENT VARIANTS — description, multiline, unicode
    // ============================================================

    @Test
    public void button_with_description_free_light() {
        Button button =
                createButton(Theme.FREE_LIGHT, ButtonStyle.SECONDARY, "Settings", true, false);
        button.setDescription(singleMap("Open advanced settings"));
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_with_description_free_dark() {
        Button button =
                createButton(Theme.FREE_DARK, ButtonStyle.PRIMARY, "Calibrate", true, false);
        button.setDescription(singleMap("Run camera calibration"));
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_multiline_description_dreamer_dark() {
        Button button =
                createButton(Theme.DREAMER_DARK, ButtonStyle.PRIMARY, "Calibrate", true, false);
        button.setDescription(singleMap("Run camera calibration.\nDrive straight for 2 minutes."));
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void button_unicode_text_dreamer_light() {
        Button button =
                createButton(Theme.DREAMER_LIGHT, ButtonStyle.PRIMARY, "Настройки", true, false);
        captureRoboImage(button, getScreenshotPath(), new RoborazziOptions());
    }
}
