package ru.voboost.components.dialog;

import static com.github.takahirom.roborazzi.RoborazziKt.captureRoboImage;

import android.app.Activity;
import android.view.View;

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
 * Visual regression tests for Dialog component Java implementation using Roborazzi.
 *
 * <p>Dialog renders through the window-based Popup overlay (scrim + centered panel + buttons).
 * Each test shows the Dialog on an Activity host, then captures the Popup overlay view
 * (measured at 1920x720) so the centered panel composites with the dim background. Covers
 * all four themes and the meaningful content/button combinations a real visual regression
 * would care about.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
        sdk = {33},
        qualifiers = "w1920dp-h720dp-land-mdpi")
public class DialogTestVisual {

    private static final String SCREENSHOT_BASE_PATH =
            "src/main/java/ru/voboost/components/dialog/Dialog.screenshots";

    @Rule
    public TestName testName = new TestName();

    private Activity activity;

    @Before
    public void setUp() {
        // Create an Activity host: Dialog needs an Activity context to resolve its
        // lifecycle owner and to attach its Popup window for screenshot capture.
        ActivityController<Activity> controller = Robolectric.buildActivity(Activity.class);
        controller.create().start().resume();
        activity = controller.get();
        activity.setContentView(new android.widget.FrameLayout(activity));
    }

    private String getScreenshotPath() {
        return SCREENSHOT_BASE_PATH + "/" + testName.getMethodName() + ".png";
    }

    /**
     * Configures and shows a Dialog, then captures the Popup overlay view (the scrim + centered
     * panel built by Popup). The overlay is measured and laid out at the automotive 1920x720
     * size before capture so the centered panel and buttons render in place. The Dialog is
     * dismissed after capture so the window is released.
     */
    private void captureDialog(Dialog dialog) {
        dialog.show();
        View overlay = dialog.getPopupForTest().getOverlayViewForTest();
        int widthSpec = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY);
        overlay.measure(widthSpec, heightSpec);
        overlay.layout(0, 0, 1920, 720);
        captureRoboImage(overlay, getScreenshotPath(), new RoborazziOptions());
        dialog.dismiss();
    }

    // ============================================================
    // ALL THEMES — title + message + both buttons
    // ============================================================

    @Test
    public void dialog_free_dark_both_buttons() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Reset Settings");
        dialog.setMessage("Are you sure you want to reset all settings?");
        dialog.setConfirmButton("Reset", () -> {});
        dialog.setCancelButton("Cancel", () -> {});
        captureDialog(dialog);
    }

    @Test
    public void dialog_free_light_both_buttons() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_LIGHT);
        dialog.setTitle("Reset Settings");
        dialog.setMessage("Are you sure you want to reset all settings?");
        dialog.setConfirmButton("Reset", () -> {});
        dialog.setCancelButton("Cancel", () -> {});
        captureDialog(dialog);
    }

    @Test
    public void dialog_dreamer_dark_both_buttons() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.DREAMER_DARK);
        dialog.setTitle("Reset Settings");
        dialog.setMessage("Are you sure you want to reset all settings?");
        dialog.setConfirmButton("Reset", () -> {});
        dialog.setCancelButton("Cancel", () -> {});
        captureDialog(dialog);
    }

    @Test
    public void dialog_dreamer_light_both_buttons() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.DREAMER_LIGHT);
        dialog.setTitle("Reset Settings");
        dialog.setMessage("Are you sure you want to reset all settings?");
        dialog.setConfirmButton("Reset", () -> {});
        dialog.setCancelButton("Cancel", () -> {});
        captureDialog(dialog);
    }

    // ============================================================
    // BUTTON COMBINATIONS — confirm-only, cancel-only (free_dark)
    // ============================================================

    @Test
    public void dialog_confirm_only() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Delete Item");
        dialog.setMessage("This action cannot be undone.");
        dialog.setConfirmButton("Delete", () -> {});
        captureDialog(dialog);
    }

    @Test
    public void dialog_cancel_only() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Information");
        dialog.setMessage("Your changes have been saved.");
        dialog.setCancelButton("Close", () -> {});
        captureDialog(dialog);
    }

    // ============================================================
    // CONTENT VARIANTS — title only, long content, unicode
    // ============================================================

    @Test
    public void dialog_title_only() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Loading...");
        dialog.setConfirmButton("OK", () -> {});
        captureDialog(dialog);
    }

    @Test
    public void dialog_long_title_and_message() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("System Update Available");
        dialog.setMessage(
                "A new system update is ready to install. The update will take approximately"
                        + " 10 minutes to complete. Make sure your vehicle is parked in a safe"
                        + " location.");
        dialog.setConfirmButton("Install", () -> {});
        dialog.setCancelButton("Later", () -> {});
        captureDialog(dialog);
    }

    @Test
    public void dialog_russian_text() {
        Dialog dialog = new Dialog(activity);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Сброс настроек");
        dialog.setMessage("Вы уверены, что хотите сбросить все настройки?");
        dialog.setConfirmButton("Сброс", () -> {});
        dialog.setCancelButton("Отмена", () -> {});
        captureDialog(dialog);
    }
}
