@file:JvmName("ScreenContentChildFactories")

package ru.voboost.components.screen.compose

import android.content.Context
import android.widget.LinearLayout
import ru.voboost.components.button.Button
import ru.voboost.components.buttons.Buttons
import ru.voboost.components.checkbox.Checkbox
import ru.voboost.components.i18n.Language
import ru.voboost.components.radio.Radio
import ru.voboost.components.select.Select
import ru.voboost.components.theme.Theme

/**
 * Maps a typed Section-child description to a [DesiredChild] for the section registry.
 *
 * Each node creates its native View once with a single stable listener adapter that reads the
 * latest callback through a captured [LatestHolder]; the [DesiredChild.update] closure refreshes
 * both properties and the holder on every recomposition. This satisfies the §5.5 contract: stable
 * identity through reorder/add/remove/type-change, latest callbacks, and full property updates
 * including nullable `A -> null -> B` resets.
 */
internal fun ChildDescription.toDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
    rowRegistries: java.util.IdentityHashMap<LinearLayout, HandleRegistry>,
): DesiredChild =
    when (this) {
        is ChildDescription.ButtonNode -> buttonDesiredChild(context, theme, language)
        is ChildDescription.RadioNode -> radioDesiredChild(context, theme, language)
        is ChildDescription.CheckboxNode -> checkboxDesiredChild(context, theme, language)
        is ChildDescription.SelectNode -> selectDesiredChild(context, theme, language)
        is ChildDescription.ButtonsNode -> buttonsDesiredChild(context, theme, language)
        is ChildDescription.HorizontalRowNode ->
            rowDesiredChild(
                context,
                theme,
                language,
                rowRegistries,
            )
        is ChildDescription.NativeViewNode -> nativeViewDesiredChild(context)
    }

private fun ChildDescription.ButtonNode.buttonDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
): DesiredChild {
    // The holder is created ONCE inside `create` and stashed on the handle. The single stable
    // click listener captures it; every later `update` refreshes the SAME holder through the
    // handle, so the retained listener always reaches the latest onClick lambda.
    return DesiredChild(
        key = key,
        type = NodeType.BUTTON,
        create = {
            val holder = LatestHolder<() -> Unit>(onClick)
            val view =
                Button(context).apply {
                    setTheme(theme)
                    setLanguage(language)
                }
            view.setOnClickListener { holder.get().invoke() }
            NodeHandle(key, NodeType.BUTTON, view, state = holder)
        },
        update = { view, handle ->
            val button = view as Button
            button.setText(text)
            button.setStyle(style)
            button.isEnabled = enabled
            button.setBoldText(boldText)
            button.setTitle(title ?: emptyMap())
            button.setDescriptionAbove(descriptionAbove ?: emptyMap())
            button.setDescription(description ?: emptyMap())
            @Suppress("UNCHECKED_CAST")
            (handle.state as LatestHolder<() -> Unit>).set(onClick)
        },
    )
}

private fun ChildDescription.RadioNode.radioDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
): DesiredChild {
    return DesiredChild(
        key = key,
        type = NodeType.RADIO,
        create = {
            val holder = LatestHolder<(String) -> Unit>(onValueChange)
            val view =
                Radio(context).apply {
                    setTheme(theme)
                    setLanguage(language)
                }
            view.setOnValueChangeListener(
                Radio.OnValueChangeListener {
                        value ->
                    holder.get()(value)
                },
            )
            NodeHandle(key, NodeType.RADIO, view, state = holder)
        },
        update = { view, handle ->
            val radio = view as Radio
            radio.setButtons(buttons)
            if (radio.getSelectedValue() != value) {
                radio.setSelectedValue(value, false)
            }
            radio.setTitle(title ?: emptyMap())
            radio.setDescription(description ?: emptyMap())
            @Suppress("UNCHECKED_CAST")
            (handle.state as LatestHolder<(String) -> Unit>).set(onValueChange)
        },
    )
}

private fun ChildDescription.CheckboxNode.checkboxDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
): DesiredChild {
    return DesiredChild(
        key = key,
        type = NodeType.CHECKBOX,
        create = {
            val holder = LatestHolder<(Boolean) -> Unit>(onCheckedChange)
            val view =
                Checkbox(context).apply {
                    setTheme(theme)
                    setLanguage(language)
                }
            view.setOnCheckedChangeListener(
                Checkbox.OnCheckedChangeListener {
                        checked ->
                    holder.get()(checked)
                },
            )
            NodeHandle(key, NodeType.CHECKBOX, view, state = holder)
        },
        update = { view, handle ->
            val checkbox = view as Checkbox
            if (checkbox.isChecked() != checked) {
                checkbox.setChecked(checked)
            }
            checkbox.setLabel(label ?: emptyMap())
            checkbox.setDescription(description ?: emptyMap())
            checkbox.setLabelBold(labelBold)
            @Suppress("UNCHECKED_CAST")
            (handle.state as LatestHolder<(Boolean) -> Unit>).set(onCheckedChange)
        },
    )
}

private fun ChildDescription.SelectNode.selectDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
): DesiredChild {
    return DesiredChild(
        key = key,
        type = NodeType.SELECT,
        create = {
            val holder = LatestHolder<(String) -> Unit>(onValueChange)
            val view =
                Select(context).apply {
                    setTheme(theme)
                    setLanguage(language)
                }
            view.setOnValueChangeListener(
                Select.OnValueChangeListener {
                        value ->
                    holder.get()(value)
                },
            )
            NodeHandle(key, NodeType.SELECT, view, state = holder)
        },
        update = { view, handle ->
            val select = view as Select
            select.setOptions(options)
            select.setSelectedValue(value)
            select.setMode(mode)
            select.setTitle(title ?: emptyMap())
            select.setDescriptionAbove(descriptionAbove ?: emptyMap())
            select.setDescription(description ?: emptyMap())
            select.setConfirmText(confirmText ?: emptyMap())
            select.setCancelText(cancelText ?: emptyMap())
            @Suppress("UNCHECKED_CAST")
            (handle.state as LatestHolder<(String) -> Unit>).set(onValueChange)
        },
    )
}

private fun ChildDescription.ButtonsNode.buttonsDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
): DesiredChild {
    // onValueChange is nullable. The stable adapter is always installed on creation; when the
    // callback is null the adapter is a no-op. The holder is refreshed on every update so a
    // later non-null callback takes effect without reinstalling the native listener.
    return DesiredChild(
        key = key,
        type = NodeType.BUTTONS,
        create = {
            val holder = LatestHolder<((String) -> Unit)?>(onValueChange)
            val view =
                Buttons(context).apply {
                    setTheme(theme)
                    setLanguage(language)
                }
            view.setOnValueChangeListener(
                Buttons.OnValueChangeListener {
                        value ->
                    holder.get()?.invoke(value)
                },
            )
            NodeHandle(key, NodeType.BUTTONS, view, state = holder)
        },
        update = { view, handle ->
            val buttonsView = view as Buttons
            buttonsView.setButtons(buttons)
            buttonsView.setSelectedValue(selectedValue)
            buttonsView.setTitle(title ?: emptyMap())
            buttonsView.setDescriptionAbove(descriptionAbove ?: emptyMap())
            buttonsView.setRightText(rightText ?: emptyMap())
            buttonsView.setDescription(description ?: emptyMap())
            @Suppress("UNCHECKED_CAST")
            (handle.state as LatestHolder<((String) -> Unit)?>).set(onValueChange)
        },
    )
}

private fun ChildDescription.HorizontalRowNode.rowDesiredChild(
    context: Context,
    theme: Theme,
    language: Language,
    rowRegistries: java.util.IdentityHashMap<LinearLayout, HandleRegistry>,
): DesiredChild {
    return DesiredChild(
        key = key,
        type = NodeType.HORIZONTAL_ROW,
        create = {
            val row =
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
                }
            NodeHandle(key, NodeType.HORIZONTAL_ROW, row)
        },
        update = { view, _ ->
            val row = view as LinearLayout
            row.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
            reconcileRowButtons(row, children, gap, theme, language, rowRegistries)
        },
    )
}

private fun ChildDescription.NativeViewNode.nativeViewDesiredChild(context: Context): DesiredChild {
    // The factory/update/onRelease are application-supplied. The factory runs once per newly
    // created node; update runs on every reconciliation; onRelease runs exactly once when the
    // node leaves the tree or the registry releases. The created View is captured at first create
    // so the once-only onRelease closure always references the same instance.
    return DesiredChild(
        key = key,
        type = NodeType.NATIVE_VIEW,
        create = {
            val created = factory(context)
            NodeHandle(key, NodeType.NATIVE_VIEW, created, onRelease = { onRelease(created) })
        },
        update = { view, _ -> update(view) },
    )
}

// --- Horizontal-row child reconciliation (weighted buttons) ---

private fun reconcileRowButtons(
    row: LinearLayout,
    buttons: List<RowButtonNode>,
    gap: Int,
    theme: Theme,
    language: Language,
    rowRegistries: java.util.IdentityHashMap<LinearLayout, HandleRegistry>,
) {
    val registry = rowRegistries.getOrPut(row) { HandleRegistry() }
    val desired =
        buttons.mapIndexed { index, node ->
            DesiredChild(
                key = node.key,
                type = NodeType.ROW_BUTTON,
                create = {
                    val holder = LatestHolder<() -> Unit>(node.onClick)
                    val view =
                        Button(row.context).apply {
                            setTheme(theme)
                            setLanguage(language)
                        }
                    view.setOnClickListener { holder.get().invoke() }
                    NodeHandle(node.key, NodeType.ROW_BUTTON, view, state = holder)
                },
                update = { view, handle ->
                    val button = view as Button
                    button.setText(node.text)
                    button.setStyle(node.style)
                    // Apply the horizontal gap as a left margin on every button after
                    // the first, so weighted buttons in the row are separated by `gap`.
                    val leftMargin = if (index > 0) gap else 0
                    view.layoutParams =
                        LinearLayout.LayoutParams(
                            if (node.width > 0) node.width else 0,
                            node.height,
                            node.weight,
                        ).apply { this.leftMargin = leftMargin }
                    @Suppress("UNCHECKED_CAST")
                    (handle.state as LatestHolder<() -> Unit>).set(node.onClick)
                },
            )
        }
    registry.reconcile(
        desired = desired,
        parent = row,
        detachAndRelease = { view, handle ->
            clearNodeListeners(view)
            row.removeView(view)
            handle.onRelease?.invoke()
        },
        attach = { view, index, isNew ->
            if (isNew) {
                row.addView(view, index)
            } else if (row.indexOfChild(view) != index) {
                row.removeView(view)
                row.addView(view, index)
            }
        },
    )
}
