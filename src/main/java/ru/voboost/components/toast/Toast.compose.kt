package ru.voboost.components.toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.theme.Theme

/**
 * Hosts one visible native [Toast] for the supplied [eventKey].
 *
 * Recomposition updates the current toast in place. The optional [onDismiss] callback always
 * reaches the latest lambda through a single remembered native listener; when it is null the
 * native dismiss listener is physically cleared and the same remembered listener is reinstalled
 * when it becomes non-null again, so `A -> B -> null -> A` never leaves a stale delivery path.
 * [eventKey] is a lifecycle identity key for the notification event (not a clearable property):
 * changing it replaces the toast and restarts its lifetime. Leaving composition immediately
 * cancels callbacks and animations.
 *
 * @param theme visual theme
 * @param modifier modifier applied to the attached native View
 * @param text current notification text
 * @param duration auto-dismiss duration in milliseconds; zero disables it
 * @param showCloseButton whether the close affordance is visible
 * @param eventKey identity of the notification event; change it to show a new toast
 * @param onDismiss callback for an explicit or timed dismissal; null clears the native listener
 */
@Composable
fun Toast(
    theme: Theme,
    modifier: Modifier = Modifier,
    text: String = "",
    duration: Long = ToastTheme.DURATION_SHORT,
    showCloseButton: Boolean = false,
    eventKey: Any? = Unit,
    onDismiss: (() -> Unit)? = null,
) {
    key(eventKey) {
        ToastEventHost(
            theme = theme,
            modifier = modifier,
            text = text,
            duration = duration,
            showCloseButton = showCloseButton,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ToastEventHost(
    theme: Theme,
    modifier: Modifier,
    text: String,
    duration: Long,
    showCloseButton: Boolean,
    onDismiss: (() -> Unit)?,
) {
    val context = LocalContext.current
    val currentDismiss = rememberUpdatedState(onDismiss)
    val dismissListener =
        remember {
            ru.voboost.components.toast.Toast.OnDismissListener { currentDismiss.value?.invoke() }
        }
    val toast =
        remember(context) {
            ru.voboost.components.toast.Toast(context).apply {
                setTheme(theme)
                setContent(text)
                setDuration(duration)
                setShowCloseButton(showCloseButton)
                setOnDismissListener(dismissListener)
            }
        }

    AndroidView(
        modifier = modifier,
        factory = { toast },
        update = { view ->
            view.setTheme(theme)
            view.setContent(text)
            view.setDuration(duration)
            view.setShowCloseButton(showCloseButton)
            if (onDismiss != null) {
                view.setOnDismissListener(dismissListener)
            } else {
                view.setOnDismissListener(null)
            }
        },
    )

    DisposableEffect(toast) {
        toast.show()
        onDispose { toast.releaseFromCompose() }
    }
}
