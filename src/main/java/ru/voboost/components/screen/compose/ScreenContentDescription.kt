@file:JvmName("ScreenContentDescription")

package ru.voboost.components.screen.compose

import android.graphics.Bitmap
import android.view.View
import ru.voboost.components.button.ButtonStyle
import ru.voboost.components.buttons.ButtonConfig
import ru.voboost.components.radio.RadioButton
import ru.voboost.components.section.SectionPopupBlock
import ru.voboost.components.select.SelectOption
import ru.voboost.components.tabs.TabItem

/**
 * Discriminator for typed Section-child description nodes.
 *
 * Stable key plus stable [NodeType] reuses the same native instance across recomposition and
 * reorder. Stable key plus a changed [NodeType] releases the old instance and creates the new
 * type after validation (never mid-mutation).
 */
internal enum class NodeType {
    BUTTON,
    RADIO,
    CHECKBOX,
    SELECT,
    BUTTONS,
    HORIZONTAL_ROW,
    NATIVE_VIEW,
    ROW_BUTTON,
}

/**
 * Immutable description of the whole keyed `Screen { }` content tree.
 *
 * Built fresh on every recomposition by executing the non-composable scope DSL against the
 * caller's latest state. Mutable input collections are defensively copied at the boundary so a
 * later caller mutation cannot corrupt a description already handed to the reconciler.
 */
internal data class ScreenDescription(
    val panels: List<PanelDescription>,
) {
    /** All panel keys in order; equal to the list of [TabItem.value] in declaration order. */
    val panelKeys: List<String> get() = panels.map { it.key }
}

internal data class PanelDescription(
    val key: String,
    val tab: TabItem,
    val compact: Boolean,
    val image: Bitmap?,
    val sections: List<SectionDescription>,
)

internal data class SectionDescription(
    val key: Any,
    val title: Map<String, String>,
    val titleChecked: Boolean?,
    val onTitleCheckedChange: ((Boolean) -> Unit)?,
    val infoText: Map<String, String>?,
    val infoBlocks: List<SectionPopupBlock>?,
    val children: List<ChildDescription>,
)

/**
 * One typed Section-child node. The runtime-captured callbacks ([onClick], [onValueChange], …)
 * are stored directly so the single stable native listener adapter per handle can read the latest
 * value without `rememberUpdatedState` (a non-composable node DSL cannot call it per node).
 */
internal sealed class ChildDescription {
    abstract val key: Any
    abstract val type: NodeType

    internal data class ButtonNode(
        override val key: Any,
        val text: String,
        val style: ButtonStyle,
        val enabled: Boolean,
        val title: Map<String, String>?,
        val descriptionAbove: Map<String, String>?,
        val description: Map<String, String>?,
        val boldText: Boolean,
        val onClick: () -> Unit,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.BUTTON
    }

    internal data class RadioNode(
        override val key: Any,
        val buttons: List<RadioButton>,
        val value: String,
        val onValueChange: (String) -> Unit,
        val title: Map<String, String>?,
        val description: Map<String, String>?,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.RADIO
    }

    internal data class CheckboxNode(
        override val key: Any,
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val label: Map<String, String>?,
        val description: Map<String, String>?,
        val labelBold: Boolean,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.CHECKBOX
    }

    internal data class SelectNode(
        override val key: Any,
        val options: List<SelectOption>,
        val value: String,
        val onValueChange: (String) -> Unit,
        val title: Map<String, String>?,
        val descriptionAbove: Map<String, String>?,
        val description: Map<String, String>?,
        val mode: SelectMode,
        val confirmText: Map<String, String>?,
        val cancelText: Map<String, String>?,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.SELECT
    }

    internal data class ButtonsNode(
        override val key: Any,
        val buttons: List<ButtonConfig>,
        val selectedValue: String?,
        val onValueChange: ((String) -> Unit)?,
        val title: Map<String, String>?,
        val descriptionAbove: Map<String, String>?,
        val rightText: Map<String, String>?,
        val description: Map<String, String>?,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.BUTTONS
    }

    internal data class HorizontalRowNode(
        override val key: Any,
        val paddingLeft: Int,
        val paddingTop: Int,
        val paddingRight: Int,
        val paddingBottom: Int,
        val gap: Int,
        val children: List<RowButtonNode>,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.HORIZONTAL_ROW
    }

    internal data class NativeViewNode(
        override val key: Any,
        val factory: (android.content.Context) -> View,
        val update: (View) -> Unit,
        val onRelease: (View) -> Unit,
    ) : ChildDescription() {
        override val type: NodeType get() = NodeType.NATIVE_VIEW
    }
}

internal data class RowButtonNode(
    val key: Any,
    val text: String,
    val style: ButtonStyle,
    val width: Int,
    val height: Int,
    val weight: Float,
    val onClick: () -> Unit,
) {
    val type: NodeType get() = NodeType.ROW_BUTTON
}
