package ru.voboost.components.checkbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Checkbox component for Jetpack Compose.
 * Wraps Java LinearLayout container with optional label and description.
 *
 * Every nullable prop is a controlled value: non-null applies it and a later null clears or
 * resets the corresponding native state on the same View instance. [onViewCreated] is the one
 * exception — it is a creation lifecycle callback that runs at most once per newly created
 * native View and is never replayed on recomposition.
 *
 * @param theme Theme enum value
 * @param checked Current checked state
 * @param onCheckedChange Callback when checked state changes. The latest callback supplied
 * after recomposition is invoked without recreating the native view.
 * @param enabled Whether the checkbox is interactive
 * @param label Optional label text (localized); null clears it
 * @param labelBold Whether the label uses the bold title-checkbox style
 * @param description Optional description text below (localized); null clears it
 * @param language Optional language for text rendering; null resets to the default ("en")
 * @param onViewCreated Optional callback when the AndroidView is created (at most once)
 */
@Composable
fun Checkbox(
    theme: Theme,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    label: Map<String, String>? = null,
    labelBold: Boolean = false,
    description: Map<String, String>? = null,
    language: Language? = null,
    onViewCreated: ((ru.voboost.components.checkbox.Checkbox) -> Unit)? = null,
) {
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val checkedChangeListener =
        remember {
            ru.voboost.components.checkbox.Checkbox.OnCheckedChangeListener { isChecked ->
                currentOnCheckedChange(isChecked)
            }
        }

    AndroidView(
        factory = { context ->
            ru.voboost.components.checkbox.Checkbox(context).apply {
                setTheme(theme)
                setChecked(checked)
                isEnabled = enabled
                setLabel(label)
                setLabelBold(labelBold)
                setDescription(description)
                applyLanguage(language)
                setOnCheckedChangeListener(checkedChangeListener)
                onViewCreated?.invoke(this)
            }
        },
        update = { checkboxView ->
            checkboxView.setTheme(theme)
            checkboxView.isEnabled = enabled
            checkboxView.setLabel(label)
            checkboxView.setLabelBold(labelBold)
            checkboxView.setDescription(description)
            checkboxView.applyLanguage(language)
            if (checkboxView.isChecked != checked) {
                checkboxView.setCheckedAnimated(checked)
            }
        },
    )
}

/**
 * Applies the current optional [Language]. Non-null sets it; null resets native language state
 * so localized text falls back to the default code instead of retaining a stale language.
 */
private fun ru.voboost.components.checkbox.Checkbox.applyLanguage(language: Language?) {
    if (language != null) {
        setLanguage(language)
    } else {
        resetLanguage()
    }
}
