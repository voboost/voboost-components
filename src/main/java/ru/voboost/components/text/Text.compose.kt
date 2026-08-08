package ru.voboost.components.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Text data model with localization support.
 * Immutable localized value model used by the Compose Text overload.
 *
 * @param value Stable internal identifier; never displayed as a localization fallback
 * @param label Translation map copied in stable iteration order; null Java values are rejected
 */
class TextData(
    val value: String,
    label: Map<Language, String>,
) {
    val label: Map<Language, String> =
        java.util.Collections.unmodifiableMap(
            label.mapValuesTo(LinkedHashMap()) { (_, value) ->
                requireNotNull(value) { "Text labels cannot contain null values" }
            },
        )

    init {
        if (value.isBlank()) {
            throw IllegalArgumentException("Text value cannot be blank")
        }

        if (label.isEmpty()) {
            throw IllegalArgumentException("Text must have at least one label")
        }
    }

    /**
     * Get localized text for specified language
     * @param language Language enum value
     * @return Localized text from the provided map
     */
    fun getText(language: Language): String {
        return label[language] ?: label.values.firstOrNull().orEmpty()
    }

    /** Returns the stable identifier when this model is destructured. */
    operator fun component1(): String = value

    /** Returns the defensive localized-label snapshot when this model is destructured. */
    operator fun component2(): Map<Language, String> = label

    /** Returns a validated copy with optionally replaced fields. */
    fun copy(
        value: String = this.value,
        label: Map<Language, String> = this.label,
    ): TextData = TextData(value, label)

    override fun equals(other: Any?): Boolean =
        this === other || (other is TextData && value == other.value && label == other.label)

    override fun hashCode(): Int = 31 * value.hashCode() + label.hashCode()

    override fun toString(): String = "TextData(value=$value, label=$label)"
}

/**
 * Text component with internal theming and external localization.
 * Minimal Kotlin Compose wrapper around Java Custom View implementation.
 *
 * @param text Text data model with localized labels
 * @param language Language enum value
 * @param theme Theme enum value
 * @param role Text role (CONTROL or TITLE)
 * @param onViewCreated Optional callback when the AndroidView is created (useful for testing)
 */
@Composable
fun Text(
    text: TextData,
    language: Language,
    theme: Theme,
    role: TextRole = TextRole.CONTROL,
    onViewCreated: ((ru.voboost.components.text.Text) -> Unit)? = null,
) {
    AndroidView(
        factory = { context ->
            val textView = ru.voboost.components.text.Text(context)
            // Set initial values
            textView.setText(text.label)
            textView.setLanguage(language)
            textView.setTheme(theme)
            textView.setRole(role)

            // Notify caller about view creation (useful for testing)
            onViewCreated?.invoke(textView)

            textView
        },
        update = { textView ->
            // Update parameters when they change
            textView.setText(text.label)
            textView.setLanguage(language)
            textView.setTheme(theme)
            textView.setRole(role)
        },
    )
}

/**
 * Text component with simple string text (no localization).
 * Convenience overload for non-localized text.
 *
 * @param text Simple string text
 * @param theme Theme enum value
 * @param role Text role (CONTROL or TITLE)
 * @param onViewCreated Optional callback when the AndroidView is created (useful for testing)
 */
@Composable
fun Text(
    text: String,
    theme: Theme,
    role: TextRole = TextRole.CONTROL,
    onViewCreated: ((ru.voboost.components.text.Text) -> Unit)? = null,
) {
    AndroidView(
        factory = { context ->
            val textView = ru.voboost.components.text.Text(context)
            // Set initial values
            textView.setText(text)
            textView.setTheme(theme)
            textView.setRole(role)

            // Notify caller about view creation (useful for testing)
            onViewCreated?.invoke(textView)

            textView
        },
        update = { textView: ru.voboost.components.text.Text ->
            // Update parameters when they change
            textView.setText(text)
            textView.setTheme(theme)
            textView.setRole(role)
        },
    )
}
