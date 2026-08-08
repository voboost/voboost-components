package ru.voboost.components.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import ru.voboost.components.theme.Theme

/**
 * Shows a native [Dialog] for as long as this composable remains in composition.
 *
 * An open dialog is updated in place after recomposition. Optional callbacks always reach the
 * latest lambdas through a single remembered native listener per callback. When an optional
 * callback ([onConfirm], [onCancel], [onDismiss]) is null its native callback slot is
 * physically cleared and the same remembered listener is reinstalled when it becomes non-null
 * again, so `A -> B -> null -> A` never leaves a stale delivery path. [onDialogCreated] is the
 * one exception — it is a creation lifecycle callback that runs at most once per newly created
 * native dialog and is never replayed on recomposition. Disposal dismisses immediately and
 * releases callback references.
 *
 * @param theme visual theme
 * @param title current title; empty omits it
 * @param message current message; empty omits it
 * @param confirmText current confirm label; null removes the button and clears its callback slot
 * @param cancelText current cancel label; null removes the button and clears its callback slot
 * @param onConfirm current confirm callback; null clears its native callback slot
 * @param onCancel current cancel callback; null clears its native callback slot
 * @param onDismiss current callback for outside, direct, or owner dismissal; null clears its
 * native callback slot
 * @param onDialogCreated creation lifecycle callback invoked at most once per newly created
 * native dialog, after its initial properties and listener adapters are installed and before the
 * library-owned first [show()][ru.voboost.components.dialog.Dialog.show]. Not replayed on
 * recomposition. Replacing the callback after creation is not retroactive. Intended for tests
 * and exceptional imperative interop; Compose properties remain authoritative on later updates.
 */
@Composable
fun Dialog(
    theme: Theme,
    title: String = "",
    message: String = "",
    confirmText: String? = null,
    cancelText: String? = null,
    onConfirm: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onDialogCreated: ((ru.voboost.components.dialog.Dialog) -> Unit)? = null,
) = DialogLifecycleHost(
    theme = theme,
    title = title,
    message = message,
    confirmText = confirmText,
    cancelText = cancelText,
    onConfirm = onConfirm,
    onCancel = onCancel,
    onDismiss = onDismiss,
    onDialogCreated = onDialogCreated,
)

@Composable
internal fun DialogLifecycleHost(
    theme: Theme,
    title: String = "",
    message: String = "",
    confirmText: String? = null,
    cancelText: String? = null,
    onConfirm: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onDialogCreated: ((ru.voboost.components.dialog.Dialog) -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentConfirm = rememberUpdatedState(onConfirm)
    val currentCancel = rememberUpdatedState(onCancel)
    val currentDismiss = rememberUpdatedState(onDismiss)
    val currentCreated = rememberUpdatedState(onDialogCreated)
    val confirmAction = remember { Runnable { currentConfirm.value?.invoke() } }
    val cancelAction = remember { Runnable { currentCancel.value?.invoke() } }
    val dismissAction = remember { Runnable { currentDismiss.value?.invoke() } }
    val dialog =
        remember(context) {
            ru.voboost.components.dialog.Dialog(context).apply {
                setOnDismissListener(dismissAction)
                setTheme(theme)
                setTitle(title)
                setMessage(message)
                if (confirmText != null) {
                    setConfirmButton(confirmText, confirmAction)
                }
                if (cancelText != null) {
                    setCancelButton(cancelText, cancelAction)
                }
                currentCreated.value?.invoke(this)
            }
        }

    SideEffect {
        dialog.setTheme(theme)
        dialog.setTitle(title)
        dialog.setMessage(message)
        if (confirmText == null) {
            dialog.clearConfirmButton()
        } else {
            dialog.setConfirmButton(confirmText, confirmAction)
        }
        if (cancelText == null) {
            dialog.clearCancelButton()
        } else {
            dialog.setCancelButton(cancelText, cancelAction)
        }
        if (onDismiss == null) {
            dialog.setOnDismissListener(null)
        } else {
            dialog.setOnDismissListener(dismissAction)
        }
    }

    DisposableEffect(dialog) {
        dialog.show()
        onDispose { dialog.dispose() }
    }
}
