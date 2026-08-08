package ru.voboost.components.section

// ============================================================
// EXTENSION FUNCTIONS FOR SECTION
// ============================================================

/**
 * Extension function to add a Radio component to Section.
 */
fun ru.voboost.components.section.Section.addRadio(
    buttons: List<ru.voboost.components.radio.RadioButton>,
    selectedValue: String,
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    title: Map<String, String>? = null,
    descriptionAbove: Map<String, String>? = null,
    descriptionBelow: Map<String, String>? = null,
    marginLeft: Int? = null,
    marginTop: Int? = null,
    marginRight: Int? = null,
    marginBottom: Int? = null,
    onValueChange: ((String) -> Unit)? = null,
): ru.voboost.components.radio.Radio {
    val builder =
        ru.voboost.components.radio.Radio.create(
            context,
            theme,
            language,
            buttons,
            selectedValue,
        )
    if (title != null) {
        builder.title(title)
    }
    if (descriptionAbove != null) {
        builder.descriptionAbove(descriptionAbove)
    }
    if (descriptionBelow != null) {
        builder.description(descriptionBelow)
    }
    if (marginLeft != null || marginTop != null || marginRight != null || marginBottom != null) {
        builder.margin(marginLeft ?: 0, marginTop ?: 0, marginRight ?: 0, marginBottom ?: 0)
    }
    if (onValueChange != null) {
        builder.onValueChange { onValueChange(it) }
    }
    return addRadio(builder.build())
}

/**
 * Extension function to add a Button component to Section.
 */
fun ru.voboost.components.section.Section.addButton(
    text: String,
    style: ru.voboost.components.button.ButtonStyle,
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    description: Map<String, String>? = null,
    boldText: Boolean = false,
    marginLeft: Int? = null,
    marginTop: Int? = null,
    marginRight: Int? = null,
    marginBottom: Int? = null,
    onClick: (() -> Unit)? = null,
): ru.voboost.components.button.Button {
    val builder =
        ru.voboost.components.button.Button.create(
            context,
            theme,
            language,
            text,
            style,
        )
    if (description != null) {
        builder.description(description)
    }
    builder.boldText(boldText)
    if (marginLeft != null || marginTop != null || marginRight != null || marginBottom != null) {
        builder.margin(marginLeft ?: 0, marginTop ?: 0, marginRight ?: 0, marginBottom ?: 0)
    }
    if (onClick != null) {
        builder.onClick { onClick() }
    }
    return addButton(builder.build())
}

/**
 * Extension function to add a Checkbox component to Section.
 */
fun ru.voboost.components.section.Section.addCheckbox(
    checked: Boolean,
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    label: Map<String, String>? = null,
    description: Map<String, String>? = null,
    marginLeft: Int? = null,
    marginTop: Int? = null,
    marginRight: Int? = null,
    marginBottom: Int? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
): ru.voboost.components.checkbox.Checkbox {
    val builder =
        ru.voboost.components.checkbox.Checkbox.create(
            context,
            theme,
            language,
            checked,
        )
    if (label != null) {
        builder.label(label)
    }
    if (description != null) {
        builder.description(description)
    }
    if (marginLeft != null || marginTop != null || marginRight != null || marginBottom != null) {
        builder.margin(marginLeft ?: 0, marginTop ?: 0, marginRight ?: 0, marginBottom ?: 0)
    }
    if (onCheckedChange != null) {
        builder.onCheckedChange { onCheckedChange(it) }
    }
    return addCheckbox(builder.build())
}

/**
 * Extension function to add a Select component to Section.
 */
fun ru.voboost.components.section.Section.addSelect(
    options: List<ru.voboost.components.select.SelectOption>,
    selectedValue: String,
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    title: Map<String, String>? = null,
    descriptionAbove: Map<String, String>? = null,
    description: Map<String, String>? = null,
    marginLeft: Int? = null,
    marginTop: Int? = null,
    marginRight: Int? = null,
    marginBottom: Int? = null,
    onValueChange: ((String) -> Unit)? = null,
): ru.voboost.components.select.Select {
    val builder =
        ru.voboost.components.select.Select.create(
            context,
            theme,
            language,
            options,
            selectedValue,
        )
    if (title != null) {
        builder.title(title)
    }
    if (descriptionAbove != null) {
        builder.descriptionAbove(descriptionAbove)
    }
    if (description != null) {
        builder.description(description)
    }
    if (marginLeft != null || marginTop != null || marginRight != null || marginBottom != null) {
        builder.margin(marginLeft ?: 0, marginTop ?: 0, marginRight ?: 0, marginBottom ?: 0)
    }
    if (onValueChange != null) {
        builder.onValueChange { onValueChange(it) }
    }
    return addSelect(builder.build())
}

/**
 * Extension function to add a Buttons component to Section.
 */
fun ru.voboost.components.section.Section.addButtons(
    buttons: List<ru.voboost.components.buttons.ButtonConfig>,
    selectedValue: String,
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    title: Map<String, String>? = null,
    rightText: Map<String, String>? = null,
    description: Map<String, String>? = null,
    marginLeft: Int? = null,
    marginTop: Int? = null,
    marginRight: Int? = null,
    marginBottom: Int? = null,
    onValueChange: ((String) -> Unit)? = null,
): ru.voboost.components.buttons.Buttons {
    val builder =
        ru.voboost.components.buttons.Buttons.create(
            context,
            theme,
            language,
            buttons,
            selectedValue,
        )
    if (title != null) {
        builder.title(title)
    }
    if (rightText != null) {
        builder.rightText(rightText)
    }
    if (description != null) {
        builder.description(description)
    }
    if (marginLeft != null || marginTop != null || marginRight != null || marginBottom != null) {
        builder.margin(marginLeft ?: 0, marginTop ?: 0, marginRight ?: 0, marginBottom ?: 0)
    }
    if (onValueChange != null) {
        builder.onValueChange { onValueChange(it) }
    }
    return addButtons(builder.build())
}

// ============================================================
// RECEIVER-LAMBDA DSL EXTENSIONS (Layer 2 — Kotlin ergonomics)
//
// These overloads wrap the Java Builder (Layer 1) so Kotlin callers never
// write .create()/.build() explicitly. The receiver-lambda `config` runs
// against the Builder, so optional properties are set as Builder method
// calls (description(map), margin(l, t, r, b), onClick { }).
// The existing param-based overloads above remain for compatibility.
// ============================================================

/**
 * Adds a [Button] to this Section via a receiver-lambda DSL over [Button.Builder].
 *
 * Required params are passed directly; everything else is configured inside [config]
 * by calling Builder methods on `this`.
 *
 * Before (Java Builder):
 * ```kotlin
 * val button = addButton(
 *     Button.create(context, Theme.FREE_DARK, Language.EN, "Confirm", ButtonStyle.PRIMARY)
 *         .description(descMap)
 *         .margin(0, 10, 0, 10)
 *         .onClick { }
 *         .build(),
 * )
 * ```
 *
 * After (Kotlin DSL):
 * ```kotlin
 * val button = addButton(Theme.FREE_DARK, Language.EN, "Confirm", ButtonStyle.PRIMARY) {
 *     description(descMap)
 *     margin(0, 10, 0, 10)
 *     onClick { }
 * }
 * ```
 *
 * @param theme Required theme.
 * @param language Required language.
 * @param text Required button text.
 * @param style Required button style.
 * @param config Optional receiver-lambda applied to [Button.Builder] before build.
 * @return The built and added [Button].
 */
fun ru.voboost.components.section.Section.addButton(
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    text: String,
    style: ru.voboost.components.button.ButtonStyle,
    config: ru.voboost.components.button.Button.Builder.() -> Unit = {},
): ru.voboost.components.button.Button {
    val builder =
        ru.voboost.components.button.Button.create(context, theme, language, text, style)
    builder.apply(config)
    val result = builder.build()
    return addButton(result)
}

/**
 * Adds a [Radio] to this Section via a receiver-lambda DSL over [Radio.Builder].
 *
 * Before (Java Builder):
 * ```kotlin
 * val radio = addRadio(
 *     Radio.create(context, Theme.FREE_DARK, Language.EN, buttons, "a")
 *         .title(titleMap)
 *         .margin(0, 10, 0, 10)
 *         .build(),
 * )
 * ```
 *
 * After (Kotlin DSL):
 * ```kotlin
 * val radio = addRadio(Theme.FREE_DARK, Language.EN, buttons, "a") {
 *     title(titleMap)
 *     margin(0, 10, 0, 10)
 * }
 * ```
 *
 * @param theme Required theme.
 * @param language Required language.
 * @param buttons Required radio button list.
 * @param selectedValue Required initially selected value.
 * @param config Optional receiver-lambda applied to [Radio.Builder] before build.
 * @return The built and added [Radio].
 */
fun ru.voboost.components.section.Section.addRadio(
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    buttons: List<ru.voboost.components.radio.RadioButton>,
    selectedValue: String,
    config: ru.voboost.components.radio.Radio.Builder.() -> Unit = {},
): ru.voboost.components.radio.Radio {
    val builder =
        ru.voboost.components.radio.Radio.create(context, theme, language, buttons, selectedValue)
    builder.apply(config)
    val result = builder.build()
    return addRadio(result)
}

/**
 * Adds a [Checkbox] to this Section via a receiver-lambda DSL over [Checkbox.Builder].
 *
 * Before (Java Builder):
 * ```kotlin
 * val checkbox = addCheckbox(
 *     Checkbox.create(context, Theme.FREE_DARK, Language.EN, true)
 *         .label(labelMap)
 *         .margin(0, 10, 0, 10)
 *         .build(),
 * )
 * ```
 *
 * After (Kotlin DSL):
 * ```kotlin
 * val checkbox = addCheckbox(Theme.FREE_DARK, Language.EN, true) {
 *     label(labelMap)
 *     margin(0, 10, 0, 10)
 * }
 * ```
 *
 * @param theme Required theme.
 * @param language Required language.
 * @param checked Required initial checked state.
 * @param config Optional receiver-lambda applied to [Checkbox.Builder] before build.
 * @return The built and added [Checkbox].
 */
fun ru.voboost.components.section.Section.addCheckbox(
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    checked: Boolean,
    config: ru.voboost.components.checkbox.Checkbox.Builder.() -> Unit = {},
): ru.voboost.components.checkbox.Checkbox {
    val builder = ru.voboost.components.checkbox.Checkbox.create(context, theme, language, checked)
    builder.apply(config)
    val result = builder.build()
    return addCheckbox(result)
}

/**
 * Adds a [Select] to this Section via a receiver-lambda DSL over [Select.Builder].
 *
 * Before (Java Builder):
 * ```kotlin
 * val select = addSelect(
 *     Select.create(context, Theme.FREE_DARK, Language.EN, options, "a")
 *         .title(titleMap)
 *         .margin(0, 10, 0, 10)
 *         .build(),
 * )
 * ```
 *
 * After (Kotlin DSL):
 * ```kotlin
 * val select = addSelect(Theme.FREE_DARK, Language.EN, options, "a") {
 *     title(titleMap)
 *     margin(0, 10, 0, 10)
 * }
 * ```
 *
 * @param theme Required theme.
 * @param language Required language.
 * @param options Required option list.
 * @param selectedValue Required initially selected value.
 * @param config Optional receiver-lambda applied to [Select.Builder] before build.
 * @return The built and added [Select].
 */
fun ru.voboost.components.section.Section.addSelect(
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    options: List<ru.voboost.components.select.SelectOption>,
    selectedValue: String,
    config: ru.voboost.components.select.Select.Builder.() -> Unit = {},
): ru.voboost.components.select.Select {
    val builder =
        ru.voboost.components.select.Select.create(context, theme, language, options, selectedValue)
    builder.apply(config)
    val result = builder.build()
    return addSelect(result)
}

/**
 * Adds a [Buttons] group to this Section via a receiver-lambda DSL over [Buttons.Builder].
 *
 * Before (Java Builder):
 * ```kotlin
 * val buttons = addButtons(
 *     Buttons.create(context, Theme.FREE_DARK, Language.EN, configs, "a")
 *         .title(titleMap)
 *         .margin(0, 10, 0, 10)
 *         .build(),
 * )
 * ```
 *
 * After (Kotlin DSL):
 * ```kotlin
 * val buttons = addButtons(Theme.FREE_DARK, Language.EN, configs, "a") {
 *     title(titleMap)
 *     margin(0, 10, 0, 10)
 * }
 * ```
 *
 * @param theme Required theme.
 * @param language Required language.
 * @param buttons Required button config list.
 * @param selectedValue Required initially selected value.
 * @param config Optional receiver-lambda applied to [Buttons.Builder] before build.
 * @return The built and added [Buttons].
 */
fun ru.voboost.components.section.Section.addButtons(
    theme: ru.voboost.components.theme.Theme,
    language: ru.voboost.components.i18n.Language,
    buttons: List<ru.voboost.components.buttons.ButtonConfig>,
    selectedValue: String,
    config: ru.voboost.components.buttons.Buttons.Builder.() -> Unit = {},
): ru.voboost.components.buttons.Buttons {
    val builder =
        ru.voboost.components.buttons.Buttons.create(
            context,
            theme,
            language,
            buttons,
            selectedValue,
        )
    builder.apply(config)
    val result = builder.build()
    return addButtons(result)
}
