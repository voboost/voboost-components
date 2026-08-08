package ru.voboost.components.dialog;

import static org.junit.Assert.*;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Robolectric;
import org.robolectric.annotation.Config;

import ru.voboost.components.theme.Theme;
import ru.voboost.components.button.Button;

/**
 * Unit tests for Dialog component.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33})
public class DialogTestUnit {

    private Context context;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
    }

    @Test
    public void testInitialization() {
        Dialog dialog = new Dialog(context);
        assertNotNull("Dialog should be initialized", dialog);
    }

    @Test
    public void testSetTheme() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        assertEquals(Theme.FREE_DARK, dialog.getCurrentTheme());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullTheme() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(null);
    }

    @Test
    public void testSetTitle() {
        Dialog dialog = new Dialog(context);
        dialog.setTitle("Test Title");
        assertEquals("Test Title", dialog.getTitle());
    }

    @Test
    public void testSetMessage() {
        Dialog dialog = new Dialog(context);
        dialog.setMessage("Test Message");
        assertEquals("Test Message", dialog.getMessage());
    }

    @Test
    public void testAllThemes() {
        Dialog dialog = new Dialog(context);
        for (Theme theme : Theme.values()) {
            dialog.setTheme(theme);
            assertEquals(theme, dialog.getCurrentTheme());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void testShowWithoutTheme() {
        Dialog dialog = new Dialog(context);
        dialog.setTitle("Test");
        dialog.show(); // Should throw because theme is not set
    }

    @Test
    public void testConfirmButtonCallback() {
        final boolean[] confirmed = {false};
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setConfirmButton("OK", () -> confirmed[0] = true);
        dialog.show();
        // Note: callback tested via button click in visual tests
        assertFalse("Not confirmed yet", confirmed[0]);
    }

    @Test
    public void testCancelButtonCallback() {
        final boolean[] cancelled = {false};
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setCancelButton("Cancel", () -> cancelled[0] = true);
        dialog.show();
        // Note: callback tested via button click in visual tests
        assertFalse("Not cancelled yet", cancelled[0]);
    }

    @Test
    public void testContentUpdateAfterShow() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Original Title");
        dialog.show();

        // Update content after show
        dialog.setTitle("Updated Title");
        dialog.show();

        assertEquals("Title should be updated", "Updated Title", dialog.getTitle());
    }

    @Test
    public void testMessageUpdate() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setMessage("Original Message");
        assertEquals("Message should be set", "Original Message", dialog.getMessage());

        dialog.setMessage("Updated Message");
        assertEquals("Message should be updated", "Updated Message", dialog.getMessage());
    }

    @Test
    public void testButtonsUpdate() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setConfirmButton("OK", () -> {});
        dialog.setCancelButton("Cancel", () -> {});
        dialog.show();

        // Update buttons
        dialog.setConfirmButton("Yes", () -> {});
        dialog.setCancelButton("No", () -> {});
        dialog.show();

        assertNotNull("Dialog should still work after button update", dialog);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetConfirmButtonWithNullText() {
        Dialog dialog = new Dialog(context);
        dialog.setConfirmButton(null, () -> {});
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetConfirmButtonWithEmptyText() {
        Dialog dialog = new Dialog(context);
        dialog.setConfirmButton("", () -> {});
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetCancelButtonWithNullText() {
        Dialog dialog = new Dialog(context);
        dialog.setCancelButton(null, () -> {});
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetCancelButtonWithEmptyText() {
        Dialog dialog = new Dialog(context);
        dialog.setCancelButton("", () -> {});
    }

    @Test
    public void testSetNullTitle() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle(null);
        assertNull("Null title should be accepted", dialog.getTitle());
    }

    @Test
    public void testSetNullMessage() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setMessage(null);
        assertNull("Null message should be accepted", dialog.getMessage());
    }

    @Test
    public void testShowTwice() {
        Dialog dialog = new Dialog(context);
        dialog.setTheme(Theme.FREE_DARK);
        dialog.show();
        assertTrue("Dialog should be showing", dialog.isShowing());

        dialog.show(); // Show again
        assertTrue("Dialog should still be showing", dialog.isShowing());
        dialog.dismiss();
    }

    @Test
    public void openDialogUpdatesContentThemeAndCallbacksWithoutRecreate() {
        ComponentActivity activity = Robolectric.buildActivity(ComponentActivity.class).setup().get();
        Dialog dialog = new Dialog(activity);
        final int[] firstCalls = {0};
        final int[] secondCalls = {0};
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setTitle("Old title");
        dialog.setMessage("Old message");
        dialog.setConfirmButton("Old confirm", () -> firstCalls[0]++);
        dialog.setCancelButton("Old cancel", () -> firstCalls[0]++);
        dialog.show();
        Button staleConfirm = findButton(dialog.getPopupForTest().getOverlayViewForTest(), "Old confirm");

        dialog.setTheme(Theme.FREE_LIGHT);
        dialog.setTitle("New title");
        dialog.setMessage("New message");
        dialog.setConfirmButton("New confirm", () -> secondCalls[0]++);
        dialog.setCancelButton("New cancel", () -> secondCalls[0]++);

        assertEquals(Theme.FREE_LIGHT, dialog.getCurrentTheme());
        assertNotNull(findText(dialog.getPopupForTest().getOverlayViewForTest(), "New title"));
        assertNotNull(findText(dialog.getPopupForTest().getOverlayViewForTest(), "New message"));
        assertFalse(staleConfirm.isAttachedToWindow());
        staleConfirm.performClick();
        assertEquals(0, firstCalls[0]);
        assertEquals(0, secondCalls[0]);

        findButton(dialog.getPopupForTest().getOverlayViewForTest(), "New confirm").performClick();
        assertEquals(0, firstCalls[0]);
        assertEquals(1, secondCalls[0]);
        dialog.getPopupForTest().dismiss();
        activity.finish();
    }

    @Test
    public void clearingButtonsWhileOpenRemovesViewsAndCallbacks() {
        ComponentActivity activity = Robolectric.buildActivity(ComponentActivity.class).setup().get();
        Dialog dialog = new Dialog(activity);
        final int[] calls = {0};
        dialog.setTheme(Theme.FREE_DARK);
        dialog.setConfirmButton("Confirm", () -> calls[0]++);
        dialog.setCancelButton("Cancel", () -> calls[0]++);
        dialog.show();
        Button staleConfirm = findButton(dialog.getPopupForTest().getOverlayViewForTest(), "Confirm");
        Button staleCancel = findButton(dialog.getPopupForTest().getOverlayViewForTest(), "Cancel");

        dialog.clearConfirmButton();
        dialog.clearCancelButton();

        assertNull(findButtonOrNull(dialog.getPopupForTest().getOverlayViewForTest(), "Confirm"));
        assertNull(findButtonOrNull(dialog.getPopupForTest().getOverlayViewForTest(), "Cancel"));
        staleConfirm.performClick();
        staleCancel.performClick();
        assertEquals(0, calls[0]);
        dialog.getPopupForTest().dismiss();
        activity.finish();
    }

    private static TextView findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) {
            return (TextView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                TextView result = findText(group.getChildAt(index), text);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static Button findButton(View view, String text) {
        Button button = findButtonOrNull(view, text);
        assertNotNull("Button not found: " + text, button);
        return button;
    }

    private static Button findButtonOrNull(View view, String text) {
        if (view instanceof Button && text.equals(((Button) view).getText())) {
            return (Button) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                Button result = findButtonOrNull(group.getChildAt(index), text);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }
}
