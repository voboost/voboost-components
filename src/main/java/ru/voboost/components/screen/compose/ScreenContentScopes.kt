@file:JvmName("ScreenContentScopes")

package ru.voboost.components.screen.compose

import android.graphics.Bitmap
import android.view.View
import ru.voboost.components.button.ButtonStyle
import ru.voboost.components.buttons.ButtonConfig
import ru.voboost.components.radio.RadioButton
import ru.voboost.components.section.SectionPopupBlock
import ru.voboost.components.select.Select
import ru.voboost.components.select.SelectOption
import ru.voboost.components.tabs.TabItem

/**
 * Public alias for the wheel rendering mode of a nested [ru.voboost.components.select.Select].
 *
 * Exposed so the keyed Compose [SectionContentScope.select] signature reads
 * `mode: SelectMode = SelectMode.CURVED` without forcing every Compose caller to import the
 * nested Java enum. The underlying type is [Select.Mode]; the alias carries no extra behavior.
 */
typealias SelectMode = Select.Mode

/**
 * Receiver for the keyed `Screen { }` Compose content lambda.
 *
 * The scope is intentionally non-composable: invoking [panel] records a description of one panel
 * and its descendants into an immutable tree that the reconciler validates and applies. The scope
 * is rebuilt on every recomposition so the description always reflects the latest caller state,
 * and panel identity is derived solely from [TabItem.value] (stable and non-empty).
 */
interface ScreenContentScope {
    /**
     * Declares one panel keyed by [tab]. The [tab]'s [TabItem.value] is the panel identity and
     * MUST be stable and non-empty; do not supply a value that can disagree with the tab list.
     *
     * @param tab the tab item that selects this panel; its value is the panel key
     * @param compact compact-panel mode flag, propagated to the native Panel
     * @param image optional compact-panel background image, propagated to the native Panel
     * @param content nested section descriptions
     */
    fun panel(
        tab: TabItem,
        compact: Boolean = false,
        image: Bitmap? = null,
        content: PanelContentScope.() -> Unit,
    )
}

/**
 * Receiver for one panel's section descriptions.
 */
interface PanelContentScope {
    /**
     * Declares one titled section keyed by [key]. Keys MUST be stable and unique within the panel.
     *
     * @param key stable section identity within the panel
     * @param title localized section title
     * @param titleChecked initial title-checkbox state; null disables the checkbox
     * @param onTitleCheckedChange current title-checkbox callback; null clears the slot
     * @param infoText single info-popup text block; null omits the info affordance
     * @param infoBlocks multiple info-popup blocks; ignored when [infoText] is non-null
     * @param content nested typed leaf-node descriptions
     */
    fun section(
        key: Any,
        title: Map<String, String>,
        titleChecked: Boolean? = null,
        onTitleCheckedChange: ((Boolean) -> Unit)? = null,
        infoText: Map<String, String>? = null,
        infoBlocks: List<SectionPopupBlock>? = null,
        content: SectionContentScope.() -> Unit = {},
    )
}

/**
 * Receiver for one section's typed leaf-node descriptions. Every node is keyed by a stable [Any]
 * identity; the reconciler reuses the same native instance across recomposition and reorder when
 * both the key and the node type are stable.
 */
interface SectionContentScope {
    /**
     * Declares a single [ru.voboost.components.button.Button].
     *
     * @param key stable node identity within the section
     * @param text current button label
     * @param style visual style (default [ButtonStyle.SECONDARY])
     * @param enabled enabled state
     * @param title optional localized title above the button
     * @param descriptionAbove optional localized description above the button
     * @param description optional localized description below the button
     * @param boldText bold-text toggle
     * @param onClick current click callback
     */
    fun button(
        key: Any,
        text: String,
        style: ButtonStyle = ButtonStyle.SECONDARY,
        enabled: Boolean = true,
        title: Map<String, String>? = null,
        descriptionAbove: Map<String, String>? = null,
        description: Map<String, String>? = null,
        boldText: Boolean = false,
        onClick: () -> Unit,
    )

    /**
     * Declares a [ru.voboost.components.radio.Radio] group.
     *
     * @param key stable node identity within the section
     * @param buttons radio button options
     * @param value currently selected radio value (authoritative on reconciliation)
     * @param onValueChange current selection callback
     * @param title optional localized title
     * @param description optional localized description below the radio group
     */
    fun radio(
        key: Any,
        buttons: List<RadioButton>,
        value: String,
        onValueChange: (String) -> Unit,
        title: Map<String, String>? = null,
        description: Map<String, String>? = null,
    )

    /**
     * Declares a [ru.voboost.components.checkbox.Checkbox].
     *
     * @param key stable node identity within the section
     * @param checked current checked state (authoritative on reconciliation)
     * @param onCheckedChange current checked-change callback
     * @param label optional localized label
     * @param description optional localized description
     * @param labelBold bold-label toggle
     */
    fun checkbox(
        key: Any,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        label: Map<String, String>? = null,
        description: Map<String, String>? = null,
        labelBold: Boolean = false,
    )

    /**
     * Declares a [ru.voboost.components.select.Select].
     *
     * @param key stable node identity within the section
     * @param options wheel options
     * @param value currently selected option value (authoritative on reconciliation)
     * @param onValueChange current selection callback
     * @param title optional localized title
     * @param descriptionAbove optional localized description above the select
     * @param description optional localized description below the select
     * @param mode wheel rendering mode (default [SelectMode.CURVED])
     * @param confirmText optional localized confirm-button label
     * @param cancelText optional localized cancel-button label
     */
    fun select(
        key: Any,
        options: List<SelectOption>,
        value: String,
        onValueChange: (String) -> Unit,
        title: Map<String, String>? = null,
        descriptionAbove: Map<String, String>? = null,
        description: Map<String, String>? = null,
        mode: SelectMode = SelectMode.CURVED,
        confirmText: Map<String, String>? = null,
        cancelText: Map<String, String>? = null,
    )

    /**
     * Declares a [ru.voboost.components.buttons.Buttons] group.
     *
     * @param key stable node identity within the section
     * @param buttons button configurations
     * @param selectedValue currently selected button value (null clears it)
     * @param onValueChange current selection callback
     * @param title optional localized title
     * @param descriptionAbove optional localized description above the group
     * @param rightText optional localized right-aligned text
     * @param description optional localized description below the group
     */
    fun buttons(
        key: Any,
        buttons: List<ButtonConfig>,
        selectedValue: String? = null,
        onValueChange: ((String) -> Unit)? = null,
        title: Map<String, String>? = null,
        descriptionAbove: Map<String, String>? = null,
        rightText: Map<String, String>? = null,
        description: Map<String, String>? = null,
    )

    /**
     * Declares a deliberately narrow horizontal row of weighted buttons. This exists to express
     * the real two-weighted-button demo row; it is not a general Compose layout system.
     *
     * @param key stable node identity within the section
     * @param paddingLeft row left padding in pixels
     * @param paddingTop row top padding in pixels
     * @param paddingRight row right padding in pixels
     * @param paddingBottom row bottom padding in pixels
     * @param gap horizontal gap between row children in pixels
     * @param content nested weighted-button descriptions
     */
    fun horizontalRow(
        key: Any,
        paddingLeft: Int = 0,
        paddingTop: Int = 0,
        paddingRight: Int = 0,
        paddingBottom: Int = 0,
        gap: Int = 0,
        content: RowContentScope.() -> Unit,
    )

    /**
     * Declares an application-owned Android [View] escape hatch.
     *
     * This is only for application Views, NOT for constructing Voboost components from Compose,
     * and NOT a general Compose slot. The [factory] runs once per newly created node; [update]
     * runs on every reconciliation; [onRelease] runs exactly once when the node is removed or the
     * registry is released.
     *
     * @param key stable node identity within the section
     * @param factory creates the application View the first time this key/type appears
     * @param update applies the latest caller state to the retained View
     * @param onRelease invoked exactly once when the View leaves the tree or the registry releases
     */
    fun nativeView(
        key: Any,
        factory: (android.content.Context) -> View,
        update: (View) -> Unit = {},
        onRelease: (View) -> Unit = {},
    )
}

/**
 * Receiver for the weighted-button children of a [SectionContentScope.horizontalRow].
 */
interface RowContentScope {
    /**
     * Declares one weighted button inside a horizontal row.
     *
     * @param key stable node identity within the row
     * @param text current button label
     * @param style visual style (default [ButtonStyle.SECONDARY])
     * @param width fixed width in pixels; zero means weight-driven
     * @param height fixed height in pixels
     * @param weight layout weight (default 1f)
     * @param onClick current click callback
     */
    fun button(
        key: Any,
        text: String,
        style: ButtonStyle = ButtonStyle.SECONDARY,
        width: Int = 0,
        height: Int,
        weight: Float = 1f,
        onClick: () -> Unit,
    )
}
