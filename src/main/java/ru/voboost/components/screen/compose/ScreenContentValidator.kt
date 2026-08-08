@file:JvmName("ScreenContentValidator")

package ru.voboost.components.screen.compose

/**
 * Validates a [ScreenDescription] before any native mutation.
 *
 * Every failure throws [IllegalArgumentException] reporting the parent path and the offending key,
 * and the throw happens before any native View is created, attached, or mutated. Validation rules:
 *
 * - At least one panel.
 * - Panel keys (TabItem.value) are non-empty and unique.
 * - Within each panel, section keys are unique.
 * - Within each section, child keys are unique.
 * - Within a horizontal row, button keys are unique.
 * - [selectedPanelKey] matches one of the panel keys.
 */
internal fun ScreenDescription.validate(selectedPanelKey: String) {
    if (panels.isEmpty()) {
        throw IllegalArgumentException(
            "Screen content must declare at least one panel",
        )
    }
    val panelKeys = HashSet<String>()
    panels.forEachIndexed { panelIndex, panel ->
        val panelKey = panel.key
        if (panelKey.isEmpty()) {
            throw IllegalArgumentException(
                "Panel at index $panelIndex has an empty key (TabItem.value)",
            )
        }
        if (!panelKeys.add(panelKey)) {
            throw IllegalArgumentException(
                "Duplicate panel key '$panelKey' at index $panelIndex",
            )
        }
        validatePanel(panel, "panel[$panelKey]")
    }
    if (selectedPanelKey !in panelKeys) {
        throw IllegalArgumentException(
            "selectedPanelKey '$selectedPanelKey' does not match any panel key $panelKeys",
        )
    }
}

private fun validatePanel(
    panel: PanelDescription,
    path: String,
) {
    val sectionKeys = HashSet<Any>()
    panel.sections.forEachIndexed { sectionIndex, section ->
        val sectionKey = section.key
        if (!sectionKeys.add(sectionKey)) {
            throw IllegalArgumentException(
                "Duplicate section key '$sectionKey' in $path at index $sectionIndex",
            )
        }
        validateSection(section, "$path.section[$sectionKey]")
    }
}

private fun validateSection(
    section: SectionDescription,
    path: String,
) {
    val childKeys = HashSet<Any>()
    section.children.forEachIndexed { childIndex, child ->
        val childKey = child.key
        if (!childKeys.add(childKey)) {
            throw IllegalArgumentException(
                "Duplicate child key '$childKey' in $path at index $childIndex",
            )
        }
        if (child is ChildDescription.HorizontalRowNode) {
            validateRow(child, "$path.horizontalRow[$childKey]")
        }
    }
}

private fun validateRow(
    row: ChildDescription.HorizontalRowNode,
    path: String,
) {
    val buttonKeys = HashSet<Any>()
    row.children.forEachIndexed { buttonIndex, button ->
        if (!buttonKeys.add(button.key)) {
            throw IllegalArgumentException(
                "Duplicate row button key '${button.key}' in $path at index $buttonIndex",
            )
        }
    }
}
