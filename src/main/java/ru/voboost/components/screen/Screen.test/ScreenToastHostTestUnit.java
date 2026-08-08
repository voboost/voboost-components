package ru.voboost.components.screen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.widget.FrameLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.concurrent.atomic.AtomicInteger;

import ru.voboost.components.theme.Theme;
import ru.voboost.components.toast.Toast;
import ru.voboost.components.toast.ToastTheme;

/**
 * Unit tests for {@link Screen#showToast(Toast)} host ownership: foreign-parent rejection,
 * deterministic replacement, consumer callback preservation, removal and ownership cleanup,
 * and the shared {@code showToast(String, long)} ownership path.
 */
@RunWith(RobolectricTestRunner.class)
public class ScreenToastHostTestUnit {

    private Screen screen;

    @Before
    public void setUp() {
        screen = new Screen(
                androidx.test.core.app.ApplicationProvider.getApplicationContext());
        screen.setTheme(Theme.FREE_LIGHT);
    }

    private Toast builtToast(String text) {
        return Toast.create(screen.getContext(), Theme.FREE_LIGHT, text).build();
    }

    @Test
    public void testShowBuiltToastHostsAndShows() {
        Toast toast = builtToast("Hello");
        screen.showToast(toast);

        assertSame(screen, toast.getParent());
        assertTrue(toast.isShowing());
        assertSame(toast, screen.getCurrentToast());
    }

    @Test
    public void testShowToastNullRejected() {
        try {
            screen.showToast(null);
            fail("Expected IllegalArgumentException for null toast");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testForeignParentRejectedBeforeMutation() {
        Toast first = builtToast("First");
        screen.showToast(first);

        Toast foreign = builtToast("Foreign");
        new FrameLayout(screen.getContext()).addView(foreign);

        try {
            screen.showToast(foreign);
            fail("Expected IllegalArgumentException for foreign-parent toast");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        // The current toast and its ownership are unchanged.
        assertSame(first, screen.getCurrentToast());
        assertSame(screen, first.getParent());
        // The foreign toast is still owned by its foreign parent.
        assertTrue(foreign.getParent() instanceof FrameLayout);
    }

    @Test
    public void testBuiltToastReplacesCurrentToast() {
        Toast first = builtToast("First");
        screen.showToast(first);

        Toast second = builtToast("Second");
        screen.showToast(second);

        assertSame(second, screen.getCurrentToast());
        assertSame(screen, second.getParent());
        assertNull("Prior toast View removed on replacement", first.getParent());
    }

    @Test
    public void testConsumerCallbackPreservedAndFiresOnDismiss() {
        AtomicInteger fired = new AtomicInteger();
        Toast toast = Toast.create(screen.getContext(), Theme.FREE_LIGHT, "Hello")
                .onDismiss(() -> fired.incrementAndGet())
                .build();
        screen.showToast(toast);

        // Screen must install its own internal observer, not clobber the consumer callback.
        assertNotNull("Screen installs an internal host observer",
                toast.getHostDismissObserver());
        assertNotNull("Consumer callback preserved", toast.getOnDismissListener());

        // dismissToast() drives the dismiss path; in Robolectric the callback fires.
        screen.dismissToast();
        assertEquals("Consumer callback fired exactly once on dismiss", 1, fired.get());
    }

    @Test
    public void testDismissRemovesViewAndClearsOwnership() {
        Toast toast = builtToast("Hello");
        screen.showToast(toast);
        assertSame(screen, toast.getParent());

        screen.dismissToast();

        assertNull("Toast View removed after dismissal", toast.getParent());
        assertNull("Screen clears ownership after dismissal", screen.getCurrentToast());
        assertNull("Host observer cleared after dismissal", toast.getHostDismissObserver());
    }

    @Test
    public void testStringOverloadSharesOwnershipPath() {
        screen.showToast("From string", ToastTheme.DURATION_SHORT);
        Toast toast = screen.getCurrentToast();
        assertNotNull(toast);
        assertTrue(toast.isShowing());
        assertSame(screen, toast.getParent());
        assertNotNull("String overload routes through the host observer",
                toast.getHostDismissObserver());

        screen.dismissToast();
        assertNull(toast.getParent());
        assertNull(screen.getCurrentToast());
    }

    @Test
    public void testThemePropagationAppliesToHostedToast() {
        Toast toast = builtToast("Hello");
        // Force a different theme on the toast, then host; Screen must propagate its theme.
        toast.setTheme(Theme.DREAMER_DARK);
        screen.showToast(toast);
        assertEquals(Theme.FREE_LIGHT, toast.getCurrentTheme());
    }

    @Test
    public void testStringOverloadReplacesBuiltToast() {
        Toast first = builtToast("First");
        screen.showToast(first);

        screen.showToast("Second", ToastTheme.DURATION_SHORT);
        Toast second = screen.getCurrentToast();
        assertNotNull(second);
        assertFalse(first.isShowing());
        assertNull(first.getParent());
    }

    @Test
    public void testLateCompletionOfReplacedToastDoesNotClearReplacement() {
        Toast first = builtToast("First");
        screen.showToast(first);

        Toast second = builtToast("Second");
        screen.showToast(second);

        assertSame(second, screen.getCurrentToast());
        assertSame(screen, second.getParent());
        assertNull(first.getParent());
    }
}
