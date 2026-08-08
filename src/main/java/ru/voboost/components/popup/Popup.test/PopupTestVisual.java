package ru.voboost.components.popup;

import static com.github.takahirom.roborazzi.RoborazziKt.captureRoboImage;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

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

import ru.voboost.components.theme.Theme;

/**
 * Visual regression tests for Popup component using Roborazzi.
 *
 * <p>
 * Popup extends {@link android.app.Dialog}; for Robolectric capture the popup is shown
 * (it attaches its overlay — scrim + centered 1300x580 panel — to the activity window)
 * and the full window {@code DecorView} is captured at the automotive 1920x720
 * configuration. {@link Popup#getOverlayViewForTest()} resets the enter animation
 * (alpha/scale) so the panel is fully visible even though ObjectAnimator does not run
 * synchronously in Robolectric.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class PopupTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/popup/Popup.screenshots";

    private static final int SCREEN_WIDTH = 1920;
    private static final int SCREEN_HEIGHT = 720;

    @Rule
    public TestName testName = new TestName();

    private Context context;
    private Activity activity;

    @Before
    public void setUp() {
        // Create an Activity whose window the Dialog attaches to when shown
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.create().start().resume();
        activity = controller.get();
        context = activity;
        activity.setContentView(new FrameLayout(context));
    }

    private String getScreenshotPath() {
        return SCREENSHOT_BASE_PATH + "/" + testName.getMethodName() + ".png";
    }

    /**
     * Builds a popup, injects a title+message content view, applies the theme, shows it
     * (so the overlay attaches to the activity window), and captures the popup overlay view
     * at 1920x720. {@link Popup#getOverlayViewForTest()} returns the scrim + centered
     * 1300x580 panel and resets the enter animation so the panel renders fully opaque and
     * at full scale even though ObjectAnimator does not run synchronously in Robolectric.
     */
    private void capturePopup(Theme theme, String title, String message) {
        Popup popup = new Popup(context);
        popup.setTheme(theme);
        popup.setPopupContentView(createContent(title, message, theme));
        popup.show();
        View overlay = popup.getOverlayViewForTest();

        int widthSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_WIDTH, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_HEIGHT, View.MeasureSpec.EXACTLY);
        overlay.measure(widthSpec, heightSpec);
        overlay.layout(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

        captureRoboImage(overlay, getScreenshotPath(), new RoborazziOptions());
        popup.dismiss();
    }

    private View createContent(String title, String message, Theme theme) {
        boolean dark = theme == Theme.FREE_DARK || theme == Theme.DREAMER_DARK;
        int titleColor = dark ? Color.WHITE : Color.parseColor("#1a1e28");
        int messageColor = dark ? Color.parseColor("#80ffffff") : Color.parseColor("#801a1e28");

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        root.setLayoutParams(params);

        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextColor(titleColor);
        titleView.setTextSize(32f);
        titleView.setGravity(Gravity.CENTER);
        root.addView(titleView);

        TextView messageView = new TextView(context);
        messageView.setText(message);
        messageView.setTextColor(messageColor);
        messageView.setTextSize(28f);
        messageView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        msgParams.topMargin = 40;
        messageView.setLayoutParams(msgParams);
        root.addView(messageView);

        return root;
    }

    // ============================================================
    // ALL THEMES — DEFAULT CONTENT
    // ============================================================

    @Test
    public void popup_free_dark() {
        capturePopup(Theme.FREE_DARK, "Reset Settings",
                "Are you sure you want to reset all settings?");
    }

    @Test
    public void popup_free_light() {
        capturePopup(Theme.FREE_LIGHT, "Reset Settings",
                "Are you sure you want to reset all settings?");
    }

    @Test
    public void popup_dreamer_dark() {
        capturePopup(Theme.DREAMER_DARK, "Reset Settings",
                "Are you sure you want to reset all settings?");
    }

    @Test
    public void popup_dreamer_light() {
        capturePopup(Theme.DREAMER_LIGHT, "Reset Settings",
                "Are you sure you want to reset all settings?");
    }

    // ============================================================
    // CONTENT VARIATIONS
    // ============================================================

    @Test
    public void popup_free_dark_long_message() {
        capturePopup(Theme.FREE_DARK, "System Update Available",
                "A new system update is ready to install. The update will take approximately "
                        + "10 minutes to complete. Make sure your vehicle is parked in a safe location.");
    }

    @Test
    public void popup_free_light_russian() {
        capturePopup(Theme.FREE_LIGHT, "Сброс настроек",
                "Вы уверены, что хотите сбросить все настройки?");
    }
}
