package ru.voboost.components.toast

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import ru.voboost.components.theme.Theme

/** Deterministic Compose host and event lifecycle coverage for Toast. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ToastComposeLifecycleTestUnit {
    @Test
    fun toastIsAttachedVisibleAndUpdatedInPlaceWithLatestCallback() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val text = mutableStateOf("First")
        val theme = mutableStateOf(Theme.FREE_DARK)
        val closeButton = mutableStateOf(false)
        var firstCalls = 0
        var secondCalls = 0
        val dismiss = mutableStateOf<(() -> Unit)?>({ firstCalls++ })
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Toast(
                        theme = theme.value,
                        text = text.value,
                        duration = 0,
                        showCloseButton = closeButton.value,
                        onDismiss = dismiss.value,
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val toast = requireNotNull(findToastOrNull(composeView))

        assertTrue(toast.isAttachedToWindow)
        assertTrue(toast.isShowing)
        assertEquals(View.VISIBLE, toast.visibility)

        text.value = "Second"
        theme.value = Theme.FREE_LIGHT
        closeButton.value = true
        dismiss.value = { secondCalls++ }
        idleMainLooper()

        assertSame(toast, findToastOrNull(composeView))
        assertEquals("Second", toast.content)
        assertEquals(Theme.FREE_LIGHT, toast.currentTheme)
        assertTrue(toast.isShowCloseButton)
        toast.dismiss()
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    @Test
    fun changingEventKeyReplacesSessionAndReleasesOldView() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val eventKey = mutableStateOf(1)
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Toast(
                        theme = Theme.FREE_DARK,
                        text = "Event ${eventKey.value}",
                        duration = 0,
                        eventKey = eventKey.value,
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val firstToast = requireNotNull(findToastOrNull(composeView))

        eventKey.value = 2
        idleMainLooper()
        val secondToast = requireNotNull(findToastOrNull(composeView))

        assertFalse(firstToast === secondToast)
        assertFalse(firstToast.isShowing)
        assertNull(firstToast.parent)
        assertTrue(secondToast.isShowing)
        assertTrue(secondToast.isAttachedToWindow)
    }

    @Test
    fun disposalDetachesAndCancelsToastWithoutDismissCallback() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val visible = mutableStateOf(true)
        var dismissCalls = 0
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    if (visible.value) {
                        Toast(
                            theme = Theme.FREE_DARK,
                            text = "Disposable",
                            duration = 1000,
                            onDismiss = { dismissCalls++ },
                        )
                    }
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val toast = requireNotNull(findToastOrNull(composeView))
        assertTrue(toast.hasPendingAutoDismissForTest())

        visible.value = false
        idleMainLooper()

        assertFalse(toast.isShowing)
        assertNull(toast.parent)
        assertFalse(toast.hasPendingAutoDismissForTest())
        assertEquals(0, dismissCalls)
    }

    @Test
    fun nullableDismissCallbackIsPhysicallyClearedAndReinstalled() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val dismiss = mutableStateOf<(() -> Unit)?>({ firstCalls++ })
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    Toast(
                        theme = Theme.FREE_DARK,
                        text = "Dismissable",
                        duration = 0,
                        onDismiss = dismiss.value,
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val toast = requireNotNull(findToastOrNull(composeView))
        // While non-null, the native dismiss listener is wired.
        assertNotNull(readDismissListener(toast))

        dismiss.value = null
        idleMainLooper()
        // Physically cleared: no native dismiss listener remains.
        assertNull(readDismissListener(toast))

        dismiss.value = { secondCalls++ }
        idleMainLooper()
        // Reinstalled; the latest callback is reached on dismissal.
        assertNotNull(readDismissListener(toast))
        toast.dismiss()
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    private fun idleMainLooper() {
        Snapshot.sendApplyNotifications()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun findToastOrNull(view: View): ru.voboost.components.toast.Toast? {
        if (view is ru.voboost.components.toast.Toast) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findToastOrNull(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun readDismissListener(toast: ru.voboost.components.toast.Toast): Any? {
        val cls = ru.voboost.components.toast.Toast::class.java
        val field = cls.getDeclaredField("onDismissListener")
        field.isAccessible = true
        return field.get(toast)
    }
}
