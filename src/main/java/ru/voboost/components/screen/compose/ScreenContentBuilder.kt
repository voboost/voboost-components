@file:JvmName("ScreenContentBuilder")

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
 * Executes a [ScreenContentScope] lambda into an immutable [ScreenDescription].
 *
 * Runs on every recomposition. No native View is created or mutated here; the resulting
 * description is validated and applied by the reconciler.
 */
internal fun buildScreenDescription(content: ScreenContentScope.() -> Unit): ScreenDescription {
    val scope = ScreenContentScopeImpl()
    scope.content()
    return ScreenDescription(panels = scope.panels.toList())
}

private class ScreenContentScopeImpl : ScreenContentScope {
    val panels = mutableListOf<PanelDescription>()

    override fun panel(
        tab: TabItem,
        compact: Boolean,
        image: Bitmap?,
        content: PanelContentScope.() -> Unit,
    ) {
        val scope = PanelContentScopeImpl(tab, compact, image)
        scope.content()
        panels.add(scope.build())
    }
}

private class PanelContentScopeImpl(
    private val tab: TabItem,
    private val compact: Boolean,
    private val image: Bitmap?,
) : PanelContentScope {
    private val sections = mutableListOf<SectionDescription>()

    override fun section(
        key: Any,
        title: Map<String, String>,
        titleChecked: Boolean?,
        onTitleCheckedChange: ((Boolean) -> Unit)?,
        infoText: Map<String, String>?,
        infoBlocks: List<SectionPopupBlock>?,
        content: SectionContentScope.() -> Unit,
    ) {
        val scope = SectionContentScopeImpl()
        scope.content()
        sections.add(
            SectionDescription(
                key = key,
                // Defensive copy of the mutable title map so a later caller mutation cannot
                // corrupt a description already handed to the reconciler.
                title = LinkedHashMap(title),
                titleChecked = titleChecked,
                onTitleCheckedChange = onTitleCheckedChange,
                infoText = infoText?.let { LinkedHashMap(it) },
                infoBlocks = infoBlocks?.toList(),
                children = scope.children.toList(),
            ),
        )
    }

    fun build(): PanelDescription =
        PanelDescription(
            key = tab.value,
            tab = tab,
            compact = compact,
            image = image,
            sections = sections.toList(),
        )
}

private class SectionContentScopeImpl : SectionContentScope {
    val children = mutableListOf<ChildDescription>()

    override fun button(
        key: Any,
        text: String,
        style: ButtonStyle,
        enabled: Boolean,
        title: Map<String, String>?,
        descriptionAbove: Map<String, String>?,
        description: Map<String, String>?,
        boldText: Boolean,
        onClick: () -> Unit,
    ) {
        children.add(
            ChildDescription.ButtonNode(
                key = key,
                text = text,
                style = style,
                enabled = enabled,
                title = title?.let { LinkedHashMap(it) },
                descriptionAbove = descriptionAbove?.let { LinkedHashMap(it) },
                description = description?.let { LinkedHashMap(it) },
                boldText = boldText,
                onClick = onClick,
            ),
        )
    }

    override fun radio(
        key: Any,
        buttons: List<RadioButton>,
        value: String,
        onValueChange: (String) -> Unit,
        title: Map<String, String>?,
        description: Map<String, String>?,
    ) {
        children.add(
            ChildDescription.RadioNode(
                key = key,
                // Defensive copy of the options list and its immutable RadioButton elements.
                buttons = buttons.toList(),
                value = value,
                onValueChange = onValueChange,
                title = title?.let { LinkedHashMap(it) },
                description = description?.let { LinkedHashMap(it) },
            ),
        )
    }

    override fun checkbox(
        key: Any,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        label: Map<String, String>?,
        description: Map<String, String>?,
        labelBold: Boolean,
    ) {
        children.add(
            ChildDescription.CheckboxNode(
                key = key,
                checked = checked,
                onCheckedChange = onCheckedChange,
                label = label?.let { LinkedHashMap(it) },
                description = description?.let { LinkedHashMap(it) },
                labelBold = labelBold,
            ),
        )
    }

    override fun select(
        key: Any,
        options: List<SelectOption>,
        value: String,
        onValueChange: (String) -> Unit,
        title: Map<String, String>?,
        descriptionAbove: Map<String, String>?,
        description: Map<String, String>?,
        mode: SelectMode,
        confirmText: Map<String, String>?,
        cancelText: Map<String, String>?,
    ) {
        children.add(
            ChildDescription.SelectNode(
                key = key,
                options = options.toList(),
                value = value,
                onValueChange = onValueChange,
                title = title?.let { LinkedHashMap(it) },
                descriptionAbove = descriptionAbove?.let { LinkedHashMap(it) },
                description = description?.let { LinkedHashMap(it) },
                mode = mode,
                confirmText = confirmText?.let { LinkedHashMap(it) },
                cancelText = cancelText?.let { LinkedHashMap(it) },
            ),
        )
    }

    override fun buttons(
        key: Any,
        buttons: List<ButtonConfig>,
        selectedValue: String?,
        onValueChange: ((String) -> Unit)?,
        title: Map<String, String>?,
        descriptionAbove: Map<String, String>?,
        rightText: Map<String, String>?,
        description: Map<String, String>?,
    ) {
        children.add(
            ChildDescription.ButtonsNode(
                key = key,
                buttons = buttons.toList(),
                selectedValue = selectedValue,
                onValueChange = onValueChange,
                title = title?.let { LinkedHashMap(it) },
                descriptionAbove = descriptionAbove?.let { LinkedHashMap(it) },
                rightText = rightText?.let { LinkedHashMap(it) },
                description = description?.let { LinkedHashMap(it) },
            ),
        )
    }

    override fun horizontalRow(
        key: Any,
        paddingLeft: Int,
        paddingTop: Int,
        paddingRight: Int,
        paddingBottom: Int,
        gap: Int,
        content: RowContentScope.() -> Unit,
    ) {
        val scope = RowContentScopeImpl()
        scope.content()
        children.add(
            ChildDescription.HorizontalRowNode(
                key = key,
                paddingLeft = paddingLeft,
                paddingTop = paddingTop,
                paddingRight = paddingRight,
                paddingBottom = paddingBottom,
                gap = gap,
                children = scope.buttons.toList(),
            ),
        )
    }

    override fun nativeView(
        key: Any,
        factory: (android.content.Context) -> View,
        update: (View) -> Unit,
        onRelease: (View) -> Unit,
    ) {
        children.add(
            ChildDescription.NativeViewNode(
                key = key,
                factory = factory,
                update = update,
                onRelease = onRelease,
            ),
        )
    }
}

private class RowContentScopeImpl : RowContentScope {
    val buttons = mutableListOf<RowButtonNode>()

    override fun button(
        key: Any,
        text: String,
        style: ButtonStyle,
        width: Int,
        height: Int,
        weight: Float,
        onClick: () -> Unit,
    ) {
        buttons.add(
            RowButtonNode(
                key = key,
                text = text,
                style = style,
                width = width,
                height = height,
                weight = weight,
                onClick = onClick,
            ),
        )
    }
}
