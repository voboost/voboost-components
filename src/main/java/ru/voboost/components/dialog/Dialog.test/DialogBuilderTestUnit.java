package ru.voboost.components.dialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.lang.reflect.Field;

import ru.voboost.components.button.ButtonStyle;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for {@link Dialog.Builder} covering null rejection, native defaults,
 * absent-until-set buttons, distinct builds, no implicit show, and callback ownership.
 */
@RunWith(RobolectricTestRunner.class)
public class DialogBuilderTestUnit {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    private static Object readField(Dialog dialog, String name) throws Exception {
        Field field = Dialog.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(dialog);
    }

    @Test
    public void testCreateRejectsNullContext() {
        try {
            Dialog.create(null, Theme.FREE_DARK);
            fail("Expected IllegalArgumentException for null context");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCreateRejectsNullTheme() {
        try {
            Dialog.create(context, null);
            fail("Expected IllegalArgumentException for null theme");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testBuildAppliesThemeTitleAndMessage() throws Exception {
        Dialog dialog = Dialog.create(context, Theme.FREE_LIGHT)
                .title("Title")
                .message("Message")
                .build();

        assertEquals(Theme.FREE_LIGHT, dialog.getCurrentTheme());
        assertEquals("Title", dialog.getTitle());
        assertEquals("Message", dialog.getMessage());
    }

    @Test
    public void testBuildNullTitleAndMessageTolerated() {
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK)
                .title(null)
                .message(null)
                .build();
        assertNull(dialog.getTitle());
        assertNull(dialog.getMessage());
    }

    @Test
    public void testConfirmButtonRejectsNullText() {
        try {
            Dialog.create(context, Theme.FREE_DARK).confirmButton(null, null);
            fail("Expected IllegalArgumentException for null confirm text");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCancelButtonRejectsNullText() {
        try {
            Dialog.create(context, Theme.FREE_DARK).cancelButton(null, null);
            fail("Expected IllegalArgumentException for null cancel text");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testConfirmButtonStyleRejectsNull() {
        try {
            Dialog.create(context, Theme.FREE_DARK).confirmButtonStyle(null);
            fail("Expected IllegalArgumentException for null confirm style");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCancelButtonStyleRejectsNull() {
        try {
            Dialog.create(context, Theme.FREE_DARK).cancelButtonStyle(null);
            fail("Expected IllegalArgumentException for null cancel style");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testButtonsAbsentUntilConfigured() throws Exception {
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK).build();
        assertNull("Confirm text absent until configured", readField(dialog, "confirmText"));
        assertNull("Cancel text absent until configured", readField(dialog, "cancelText"));
    }

    @Test
    public void testSettingStyleAloneDoesNotCreateButton() throws Exception {
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK)
                .confirmButtonStyle(ButtonStyle.SECONDARY)
                .cancelButtonStyle(ButtonStyle.PRIMARY)
                .build();
        assertNull(readField(dialog, "confirmText"));
        assertNull(readField(dialog, "cancelText"));
    }

    @Test
    public void testNativeStyleDefaults() throws Exception {
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK)
                .confirmButton("OK", null)
                .cancelButton("Cancel", null)
                .build();
        assertEquals(ButtonStyle.PRIMARY, readField(dialog, "confirmButtonStyle"));
        assertEquals(ButtonStyle.SECONDARY, readField(dialog, "cancelButtonStyle"));
    }

    @Test
    public void testCustomStylesApplied() throws Exception {
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK)
                .confirmButton("OK", null)
                .cancelButton("Cancel", null)
                .confirmButtonStyle(ButtonStyle.SECONDARY)
                .cancelButtonStyle(ButtonStyle.PRIMARY)
                .build();
        assertEquals(ButtonStyle.SECONDARY, readField(dialog, "confirmButtonStyle"));
        assertEquals(ButtonStyle.PRIMARY, readField(dialog, "cancelButtonStyle"));
    }

    @Test
    public void testBuildDoesNotShow() {
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK)
                .title("Title")
                .confirmButton("OK", null)
                .build();
        assertFalse("build() must not call show()", dialog.isShowing());
    }

    @Test
    public void testMultipleBuildsAreIndependent() throws Exception {
        Dialog.Builder builder = Dialog.create(context, Theme.FREE_DARK)
                .title("Shared title")
                .confirmButton("OK", null);

        Dialog first = builder.build();
        Dialog second = builder.build();

        assertNotSame("Each build() returns a distinct Dialog", first, second);
        assertEquals("Shared title", first.getTitle());
        assertEquals("Shared title", second.getTitle());
        // Mutating one must not affect the other.
        first.setTitle("Changed");
        assertEquals("Changed", first.getTitle());
        assertEquals("Shared title", second.getTitle());
    }

    @Test
    public void testCallbacksAssignedToBuiltDialog() throws Exception {
        Runnable confirm = () -> { };
        Runnable cancel = () -> { };
        Runnable dismiss = () -> { };
        Dialog dialog = Dialog.create(context, Theme.FREE_DARK)
                .confirmButton("OK", confirm)
                .cancelButton("Cancel", cancel)
                .onDismiss(dismiss)
                .build();

        assertSame(confirm, readField(dialog, "onConfirm"));
        assertSame(cancel, readField(dialog, "onCancel"));
        assertSame(dismiss, readField(dialog, "onDismiss"));
    }

    @Test
    public void testBuilderRetainsConfigurationAcrossBuilds() throws Exception {
        Runnable confirm = () -> { };
        Dialog.Builder builder = Dialog.create(context, Theme.FREE_DARK)
                .confirmButton("OK", confirm);
        Dialog first = builder.build();
        Dialog second = builder.build();
        assertNotNull(first);
        assertNotNull(second);
        // The builder retained the callback while it is retained.
        assertSame(confirm, readField(second, "onConfirm"));
    }
}
