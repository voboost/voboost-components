package ru.voboost.components.buttons;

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

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Visual regression tests for Buttons component Java implementation using Roborazzi.
 *
 * <p>Each test renders the Buttons row in a meaningful theme/state combination (different
 * selected values, optional right text / description, language switch) and captures one
 * screenshot. Activity + FrameLayout host, measured and laid out at 1920x200.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class ButtonsTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/buttons/Buttons.screenshots";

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

    /** Builds, measures, and lays out a Buttons row at a fixed 1920x200 box. */
    private Buttons createButtons(
            Theme theme, Language language, List<ButtonConfig> configs, String selectedValue) {
        Buttons buttons = new Buttons(context);
        buttons.setTheme(theme);
        buttons.setLanguage(language);
        buttons.setButtons(configs);
        buttons.setSelectedValue(selectedValue);

        container.removeAllViews();
        container.addView(buttons);

        int widthSpec = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY);
        container.measure(widthSpec, heightSpec);
        container.layout(0, 0, 1920, 200);

        return buttons;
    }

    private Map<String, String> map(String en, String ru) {
        Map<String, String> map = new HashMap<>();
        map.put("en", en);
        map.put("ru", ru);
        return map;
    }

    private List<ButtonConfig> suspensionButtons() {
        return Arrays.asList(
                new ButtonConfig("lower", "Lower"),
                new ButtonConfig("restore", "Restore"));
    }

    private List<ButtonConfig> driveModeButtons() {
        return Arrays.asList(
                new ButtonConfig("eco", "ECO"),
                new ButtonConfig("comfort", "Comfort"),
                new ButtonConfig("sport", "Sport"));
    }

    // ============================================================
    // ALL THEMES — second option selected (drive mode Comfort)
    // ============================================================

    @Test
    public void buttons_free_light_comfort() {
        Buttons buttons =
                createButtons(
                        Theme.FREE_LIGHT, Language.EN, driveModeButtons(), "comfort");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_free_dark_comfort() {
        Buttons buttons =
                createButtons(Theme.FREE_DARK, Language.EN, driveModeButtons(), "comfort");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_dreamer_light_comfort() {
        Buttons buttons =
                createButtons(
                        Theme.DREAMER_LIGHT, Language.EN, driveModeButtons(), "comfort");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_dreamer_dark_comfort() {
        Buttons buttons =
                createButtons(Theme.DREAMER_DARK, Language.EN, driveModeButtons(), "comfort");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // SELECTION VARIANTS — different selected values (free_dark)
    // ============================================================

    @Test
    public void buttons_free_dark_first_selected() {
        Buttons buttons =
                createButtons(Theme.FREE_DARK, Language.EN, driveModeButtons(), "eco");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_free_dark_last_selected() {
        Buttons buttons =
                createButtons(Theme.FREE_DARK, Language.EN, driveModeButtons(), "sport");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_free_dark_two_buttons_first() {
        Buttons buttons =
                createButtons(Theme.FREE_DARK, Language.EN, suspensionButtons(), "lower");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_free_dark_two_buttons_second() {
        Buttons buttons =
                createButtons(Theme.FREE_DARK, Language.EN, suspensionButtons(), "restore");
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // OPTIONAL CONTENT — right text and description
    // ============================================================

    @Test
    public void buttons_with_right_text_free_light() {
        Buttons buttons =
                createButtons(Theme.FREE_LIGHT, Language.EN, suspensionButtons(), "restore");
        buttons.setRightText(map("Suspension level", "Уровень подвески"));
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_with_description_dreamer_dark() {
        Buttons buttons =
                createButtons(Theme.DREAMER_DARK, Language.EN, driveModeButtons(), "comfort");
        buttons.setDescription(map("Select preferred driving mode", "Выберите режим вождения"));
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void buttons_with_right_text_and_description_free_dark() {
        Buttons buttons =
                createButtons(
                        Theme.FREE_DARK,
                        Language.EN,
                        Arrays.asList(
                                new ButtonConfig("on", "ON"),
                                new ButtonConfig("off", "OFF")),
                        "on");
        buttons.setRightText(map("Auto headlamp", "Авто фары"));
        buttons.setDescription(
                map("Lower suspension when parked", "Понизить подвеску при парковке"));
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // LANGUAGE — Russian interface
    // ============================================================

    @Test
    public void buttons_russian_dreamer_light() {
        Buttons buttons =
                createButtons(
                        Theme.DREAMER_LIGHT,
                        Language.RU,
                        Arrays.asList(
                                new ButtonConfig("lower", "Нижний"),
                                new ButtonConfig("restore", "Восстановить")),
                        "restore");
        buttons.setRightText(map("Suspension level", "Уровень подвески"));
        captureRoboImage(buttons, getScreenshotPath(), new RoborazziOptions());
    }
}
