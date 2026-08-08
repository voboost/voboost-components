package ru.voboost.components.button

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Button component for Jetpack Compose.
 * Wraps Java LinearLayout container with optional description.
 *
 * Every nullable prop is a controlled value: non-null applies it and a later null clears or
 * resets the corresponding native state on the same View instance. [onViewCreated] is the one
 * exception — it is a creation lifecycle callback that runs at most once per newly created
 * native View and is never replayed on recomposition.
 *
 * @param text Button display text
 * @param title Optional title text above the button (localized); null clears it
 * @param descriptionAbove Optional description text above the button, below the title (localized);
 * null clears it
 * @param boldText Whether the button label text uses bold font
 * @param style Visual style (PRIMARY or SECONDARY)
 * @param theme Theme enum value
 * @param enabled Whether the button is enabled
 * @param onClick Callback when button is clicked. The latest callback supplied after
 * recomposition is invoked without recreating the native view.
 * @param description Optional description text to the right (localized); null clears it
 * @param language Optional language for description rendering; null resets to the default ("en")
 * @param paddingTop Optional top padding override in pixels; null participates in the reset
 * @param paddingBottom Optional bottom padding override in pixels; null participates in the reset
 * @param paddingLeft Optional left padding override in pixels; null participates in the reset
 * @param paddingRight Optional right padding override in pixels; null participates in the reset
 * @param onViewCreated Optional callback when the AndroidView is created (at most once)
 */
@Composable
fun Button(
    text: String,
    title: Map<String, String>? = null,
    descriptionAbove: Map<String, String>? = null,
    boldText: Boolean = false,
    style: ButtonStyle = ButtonStyle.PRIMARY,
    theme: Theme,
    enabled: Boolean = true,
    onClick: () -> Unit,
    description: Map<String, String>? = null,
    language: Language? = null,
    paddingTop: Int? = null,
    paddingBottom: Int? = null,
    paddingLeft: Int? = null,
    paddingRight: Int? = null,
    onViewCreated: ((ru.voboost.components.button.Button) -> Unit)? = null,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val clickListener =
        remember {
            android.view.View.OnClickListener { currentOnClick() }
        }

    AndroidView(
        factory = { context ->
            ru.voboost.components.button.Button(context).apply {
                setText(text)
                setTitle(title)
                setDescriptionAbove(descriptionAbove)
                setBoldText(boldText)
                setStyle(style)
                setTheme(theme)
                isEnabled = enabled
                setDescription(description)
                applyLanguage(language)
                applyPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
                setOnClickListener(clickListener)
                onViewCreated?.invoke(this)
            }
        },
        update = { buttonView ->
            buttonView.setText(text)
            buttonView.setTitle(title)
            buttonView.setDescriptionAbove(descriptionAbove)
            buttonView.setBoldText(boldText)
            buttonView.setStyle(style)
            buttonView.setTheme(theme)
            buttonView.isEnabled = enabled
            buttonView.setDescription(description)
            buttonView.applyLanguage(language)
            buttonView.applyPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
        },
    )
}

/**
 * Applies the current optional [Language]. Non-null sets it; null resets native language state
 * so localized text falls back to the default code instead of retaining a stale language.
 */
private fun ru.voboost.components.button.Button.applyLanguage(language: Language?) {
    if (language != null) {
        setLanguage(language)
    } else {
        resetLanguage()
    }
}

/**
 * Applies the current optional per-side padding overrides. When every side is null the native
 * overrides are cleared so each side falls back to its default (horizontal
 * `ButtonDimensions.PADDING_HORIZONTAL_PX`, vertical 0). When any side is non-null all four
 * overrides are written, defaulting the unset sides to 0 — matching the Java Builder semantics.
 */
private fun ru.voboost.components.button.Button.applyPadding(
    left: Int?,
    top: Int?,
    right: Int?,
    bottom: Int?,
) {
    if (left == null && top == null && right == null && bottom == null) {
        resetPadding()
    } else {
        padding(
            left ?: 0,
            top ?: 0,
            right ?: 0,
            bottom ?: 0,
        )
    }
}
