package ru.voboost.components.toast;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import ru.voboost.components.theme.Theme;

/**
 * Unit tests for {@link Toast.Builder} covering null rejection, defaults, negative-duration
 * rejection, hidden/unattached result, and multiple independent builds.
 */
@RunWith(RobolectricTestRunner.class)
public class ToastBuilderTestUnit {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    @Test
    public void testCreateRejectsNullContext() {
        try {
            Toast.create(null, Theme.FREE_DARK, "text");
            fail("Expected IllegalArgumentException for null context");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCreateRejectsNullTheme() {
        try {
            Toast.create(context, null, "text");
            fail("Expected IllegalArgumentException for null theme");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCreateRejectsNullText() {
        try {
            Toast.create(context, Theme.FREE_DARK, null);
            fail("Expected IllegalArgumentException for null text");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testDefaultsMatchNativeToast() {
        Toast toast = Toast.create(context, Theme.FREE_DARK, "Hello").build();
        assertEquals(ToastAnimation.DURATION_SHORT, toast.getDuration());
        assertFalse("Close button defaults to false", toast.isShowCloseButton());
    }

    @Test
    public void testNegativeDurationRejectedAtConfiguration() {
        Toast.Builder builder = Toast.create(context, Theme.FREE_DARK, "Hello");
        long before = builder.build().getDuration();
        try {
            Toast.create(context, Theme.FREE_DARK, "Hello").duration(-1);
            fail("Expected IllegalArgumentException for negative duration");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        assertEquals("Previously configured default duration unchanged", before,
                ToastAnimation.DURATION_SHORT);
    }

    @Test
    public void testDurationZeroAllowed() {
        Toast toast = Toast.create(context, Theme.FREE_DARK, "Hello")
                .duration(0L)
                .build();
        assertEquals(0L, toast.getDuration());
    }

    @Test
    public void testDurationCustomApplied() {
        Toast toast = Toast.create(context, Theme.FREE_DARK, "Hello")
                .duration(1234L)
                .build();
        assertEquals(1234L, toast.getDuration());
    }

    @Test
    public void testShowCloseButtonApplied() {
        Toast toast = Toast.create(context, Theme.FREE_DARK, "Hello")
                .showCloseButton(true)
                .build();
        assertTrue(toast.isShowCloseButton());
    }

    @Test
    public void testContentAndThemeApplied() {
        Toast toast = Toast.create(context, Theme.DREAMER_LIGHT, "Hello")
                .build();
        assertEquals("Hello", toast.getContent());
        assertEquals(Theme.DREAMER_LIGHT, toast.getCurrentTheme());
    }

    @Test
    public void testBuildReturnsHiddenUnattachedToast() {
        Toast toast = Toast.create(context, Theme.FREE_DARK, "Hello").build();
        assertFalse("build() must not show the Toast", toast.isShowing());
        assertEquals("Visibility must be GONE", View.GONE, toast.getVisibility());
        assertNull("Built Toast must not be attached to a parent", toast.getParent());
    }

    @Test
    public void testConsumerOnDismissPreservedByBuilder() {
        Toast.OnDismissListener consumer = () -> { };
        Toast toast = Toast.create(context, Theme.FREE_DARK, "Hello")
                .onDismiss(consumer)
                .build();
        assertSame("Consumer callback preserved on the built Toast", consumer,
                toast.getOnDismissListener());
        assertNull("Screen host observer slot starts empty", toast.getHostDismissObserver());
    }

    @Test
    public void testMultipleBuildsAreIndependent() {
        Toast.Builder builder = Toast.create(context, Theme.FREE_DARK, "Hello")
                .duration(2000L)
                .showCloseButton(true);
        Toast first = builder.build();
        Toast second = builder.build();

        assertNotNull(first);
        assertNotNull(second);
        assertTrue(first != second);
        assertEquals(2000L, first.getDuration());
        assertEquals(2000L, second.getDuration());
        assertTrue(first.isShowCloseButton());
        assertTrue(second.isShowCloseButton());
    }
}
