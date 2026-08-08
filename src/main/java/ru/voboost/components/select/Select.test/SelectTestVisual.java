package ru.voboost.components.select;

import static com.github.takahirom.roborazzi.RoborazziKt.captureRoboImage;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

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

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.popup.Popup;
import ru.voboost.components.theme.Theme;

/**
 * Visual regression tests for Select component using Roborazzi.
 *
 * <p>
 * Captures two states at the automotive 1920x720 configuration:
 * <ul>
 * <li>Collapsed trigger ({@link Select}) across all four themes and RU/EN languages.</li>
 * <li>Open popup wheel state — the {@link SelectPopup} overlay rendered via
 * {@link Popup#getOverlayViewForTest()}. The popup is opened through the same
 * {@code showPopup()} path production uses.</li>
 * </ul>
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class SelectTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/select/Select.screenshots";

    private static final int SCREEN_WIDTH = 1920;
    private static final int SCREEN_HEIGHT = 720;

    @Rule
    public TestName testName = new TestName();

    private Context context;
    private FrameLayout container;
    private List<SelectOption> options;

    @Before
    public void setUp() {
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.create().start().resume();
        Activity activity = controller.get();
        context = activity;
        container = new FrameLayout(context);
        activity.setContentView(container);
        options = createTestOptions();
    }

    private String getScreenshotPath() {
        return SCREENSHOT_BASE_PATH + "/" + testName.getMethodName() + ".png";
    }

    // ============================================================
    // COLLAPSED TRIGGER — ALL THEMES
    // ============================================================

    @Test
    public void select_collapsed_free_dark() {
        layoutCollapsed(createSelect(Theme.FREE_DARK, Language.EN, "auto"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void select_collapsed_free_light() {
        layoutCollapsed(createSelect(Theme.FREE_LIGHT, Language.EN, "auto"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void select_collapsed_dreamer_dark() {
        layoutCollapsed(createSelect(Theme.DREAMER_DARK, Language.EN, "auto"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void select_collapsed_dreamer_light() {
        layoutCollapsed(createSelect(Theme.DREAMER_LIGHT, Language.EN, "auto"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void select_collapsed_free_dark_russian() {
        layoutCollapsed(createSelect(Theme.FREE_DARK, Language.RU, "auto"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // COLLAPSED TRIGGER — SELECTION VARIATIONS
    // ============================================================

    @Test
    public void select_collapsed_eco_selected() {
        layoutCollapsed(createSelect(Theme.FREE_LIGHT, Language.EN, "eco"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    @Test
    public void select_collapsed_sport_selected() {
        layoutCollapsed(createSelect(Theme.FREE_LIGHT, Language.EN, "sport"));
        captureRoboImage(container, getScreenshotPath(), new RoborazziOptions());
    }

    // ============================================================
    // OPEN POPUP WHEEL STATE — ALL THEMES
    // ============================================================

    @Test
    public void select_popup_open_free_dark() {
        captureOpenPopup(Theme.FREE_DARK);
    }

    @Test
    public void select_popup_open_free_light() {
        captureOpenPopup(Theme.FREE_LIGHT);
    }

    @Test
    public void select_popup_open_dreamer_dark() {
        captureOpenPopup(Theme.DREAMER_DARK);
    }

    @Test
    public void select_popup_open_dreamer_light() {
        captureOpenPopup(Theme.DREAMER_LIGHT);
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private Select createSelect(Theme theme, Language language, String selectedValue) {
        Select select = new Select(context);
        select.setOptions(options);
        select.setTheme(theme);
        select.setLanguage(language);
        select.setSelectedValue(selectedValue);
        return select;
    }

    private void layoutCollapsed(Select select) {
        container.addView(select);
        int widthSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY);
        container.measure(widthSpec, heightSpec);
        container.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
    }

    /**
     * Opens the wheel popup on an initialized SelectPrimitive and captures the popup overlay
     * view at 1920x720. The popup is opened via the production {@code showPopup()} path;
     * {@link Popup#getOverlayViewForTest()} returns the scrim + centered panel (wheel +
     * Confirm/Cancel buttons) and resets the enter animation so it renders fully opaque and
     * at full scale. The popup is dismissed after capture so the activity window is clean.
     */
    private void captureOpenPopup(Theme theme) {
        SelectPrimitive primitive = new SelectPrimitive(context);
        primitive.setOptions(options);
        primitive.setTheme(theme);
        primitive.setLanguage(Language.EN);
        primitive.setSelectedValue("auto");

        LinearLayout host = new LinearLayout(context);
        host.setOrientation(LinearLayout.VERTICAL);
        host.setGravity(Gravity.CENTER);
        host.addView(primitive);
        container.addView(host);

        int widthSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY);
        container.measure(widthSpec, heightSpec);
        container.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        showPopup(primitive);

        SelectPopup selectPopup = getField(primitive, "selectPopup", SelectPopup.class);
        Popup popup = getField(selectPopup, "popup", Popup.class);
        View overlay = popup.getOverlayViewForTest();
        overlay.measure(widthSpec, heightSpec);
        overlay.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        captureRoboImage(overlay, getScreenshotPath(), new RoborazziOptions());

        popup.dismiss();
    }

    private void showPopup(SelectPrimitive primitive) {
        try {
            Method method = SelectPrimitive.class.getDeclaredMethod("showPopup");
            method.setAccessible(true);
            method.invoke(primitive);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T getField(Object target, String name, Class<T> type) {
        try {
            Class<?> currentClass = target.getClass();
            while (currentClass != null) {
                try {
                    Field field = currentClass.getDeclaredField(name);
                    field.setAccessible(true);
                    return type.cast(field.get(target));
                } catch (NoSuchFieldException ignored) {
                    currentClass = currentClass.getSuperclass();
                }
            }
            throw new NoSuchFieldException(name);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private List<SelectOption> createTestOptions() {
        List<SelectOption> list = new ArrayList<>();

        Map<String, String> auto = new HashMap<>();
        auto.put("en", "Automatic");
        auto.put("ru", "Автоматический");
        list.add(new SelectOption("auto", auto));

        Map<String, String> manual = new HashMap<>();
        manual.put("en", "Manual");
        manual.put("ru", "Ручной");
        list.add(new SelectOption("manual", manual));

        Map<String, String> eco = new HashMap<>();
        eco.put("en", "Eco Mode");
        eco.put("ru", "Эко режим");
        list.add(new SelectOption("eco", eco));

        Map<String, String> sport = new HashMap<>();
        sport.put("en", "Sport Mode");
        sport.put("ru", "Спорт режим");
        list.add(new SelectOption("sport", sport));

        Map<String, String> comfort = new HashMap<>();
        comfort.put("en", "Comfort");
        comfort.put("ru", "Комфорт");
        list.add(new SelectOption("comfort", comfort));

        return list;
    }
}
