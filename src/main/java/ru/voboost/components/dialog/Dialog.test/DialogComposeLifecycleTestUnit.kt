package ru.voboost.components.dialog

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
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import ru.voboost.components.button.Button
import ru.voboost.components.theme.Theme

/** Deterministic Compose-to-native Dialog lifecycle coverage. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DialogComposeLifecycleTestUnit {
    @Test
    fun openDialogUsesLatestPropsAndCallbacksAndRemovesNullableButtons() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val title = mutableStateOf("First title")
        val message = mutableStateOf("First message")
        val theme = mutableStateOf(Theme.FREE_DARK)
        val confirmText = mutableStateOf<String?>("First confirm")
        val cancelText = mutableStateOf<String?>("First cancel")
        var firstCalls = 0
        var secondCalls = 0
        val confirm = mutableStateOf<(() -> Unit)?>({ firstCalls++ })
        lateinit var dialog: Dialog
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    DialogLifecycleHost(
                        theme = theme.value,
                        title = title.value,
                        message = message.value,
                        confirmText = confirmText.value,
                        cancelText = cancelText.value,
                        onConfirm = confirm.value,
                        onDialogCreated = { dialog = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val staleConfirm =
            findButton(
                dialog.getPopupForTest().getOverlayViewForTest(),
                "First confirm",
            )

        title.value = "Second title"
        message.value = "Second message"
        theme.value = Theme.FREE_LIGHT
        confirmText.value = "Second confirm"
        cancelText.value = null
        confirm.value = { secondCalls++ }
        idleMainLooper()

        assertTrue(dialog.isShowing)
        assertEquals(Theme.FREE_LIGHT, dialog.currentTheme)
        assertFalse(staleConfirm.isAttachedToWindow)
        staleConfirm.performClick()
        assertEquals(0, firstCalls)
        assertEquals(0, secondCalls)
        assertNull(
            findButtonOrNull(
                dialog.getPopupForTest().getOverlayViewForTest(),
                "First cancel",
            ),
        )
        findButton(
            dialog.getPopupForTest().getOverlayViewForTest(),
            "Second confirm",
        ).performClick()
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    @Test
    fun dismissUsesLatestCallback() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val dismiss = mutableStateOf<(() -> Unit)?>({ firstCalls++ })
        lateinit var dialog: Dialog
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    DialogLifecycleHost(
                        theme = Theme.FREE_DARK,
                        onDismiss = dismiss.value,
                        onDialogCreated = { dialog = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()

        dismiss.value = { secondCalls++ }
        idleMainLooper()
        dialog.getPopupForTest().dismiss()

        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    @Test
    fun disposalDismissesImmediatelyAndReleasesButtonCallbacks() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val visible = mutableStateOf(true)
        var calls = 0
        lateinit var dialog: Dialog
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    if (visible.value) {
                        DialogLifecycleHost(
                            theme = Theme.FREE_DARK,
                            confirmText = "Confirm",
                            onConfirm = { calls++ },
                            onDialogCreated = { dialog = it },
                        )
                    }
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        val staleButton = findButton(dialog.getPopupForTest().getOverlayViewForTest(), "Confirm")

        visible.value = false
        idleMainLooper()

        assertFalse(dialog.isShowing)
        staleButton.performClick()
        assertEquals(0, calls)
    }

    @Test
    fun nullableDismissCallbackIsPhysicallyClearedAndReinstalled() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var firstCalls = 0
        var secondCalls = 0
        val dismiss = mutableStateOf<(() -> Unit)?>({ firstCalls++ })
        lateinit var dialog: Dialog
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    DialogLifecycleHost(
                        theme = Theme.FREE_DARK,
                        onDismiss = dismiss.value,
                        onDialogCreated = { dialog = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()
        // While non-null, the native dismiss slot is wired.
        assertNotNull(readDismissListener(dialog))

        dismiss.value = null
        idleMainLooper()
        // Physically cleared: no native dismiss listener remains.
        assertNull(readDismissListener(dialog))

        dismiss.value = { secondCalls++ }
        idleMainLooper()
        // Reinstalled; the latest callback is reached on dismissal.
        assertNotNull(readDismissListener(dialog))
        dialog.getPopupForTest().dismiss()
        assertEquals(0, firstCalls)
        assertEquals(1, secondCalls)
    }

    @Test
    fun factoryCancelButtonWiresCancelActionNotConfirmAction() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var confirmCalls = 0
        var cancelCalls = 0
        lateinit var dialog: Dialog
        val composeView =
            ComposeView(activity).apply {
                setContent {
                    DialogLifecycleHost(
                        theme = Theme.FREE_DARK,
                        confirmText = "Confirm",
                        cancelText = "Cancel",
                        onConfirm = { confirmCalls++ },
                        onCancel = { cancelCalls++ },
                        onDialogCreated = { dialog = it },
                    )
                }
            }
        activity.setContentView(composeView)
        idleMainLooper()

        // Tapping the cancel button must invoke onCancel, never onConfirm.
        findButton(dialog.getPopupForTest().getOverlayViewForTest(), "Cancel").performClick()
        assertEquals(0, confirmCalls)
        assertEquals(1, cancelCalls)

        // The confirm button is independently wired.
        findButton(dialog.getPopupForTest().getOverlayViewForTest(), "Confirm").performClick()
        assertEquals(1, confirmCalls)
        assertEquals(1, cancelCalls)
    }

    private fun idleMainLooper() {
        Snapshot.sendApplyNotifications()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun findButton(
        view: View,
        text: String,
    ): Button {
        return requireNotNull(findButtonOrNull(view, text)) { "Button not found: $text" }
    }

    private fun findButtonOrNull(
        view: View,
        text: String,
    ): Button? {
        if (view is Button && view.text == text) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findButtonOrNull(view.getChildAt(index), text)?.let { return it }
            }
        }
        return null
    }

    private fun readDismissListener(dialog: Dialog): Any? {
        val field = Dialog::class.java.getDeclaredField("onDismiss")
        field.isAccessible = true
        return field.get(dialog)
    }
}
