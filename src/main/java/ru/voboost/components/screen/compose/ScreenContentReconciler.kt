@file:JvmName("ScreenContentReconciler")

package ru.voboost.components.screen.compose

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.VisibleForTesting
import ru.voboost.components.button.Button
import ru.voboost.components.buttons.Buttons
import ru.voboost.components.checkbox.Checkbox
import ru.voboost.components.i18n.Language
import ru.voboost.components.panel.Panel
import ru.voboost.components.radio.Radio
import ru.voboost.components.section.Section
import ru.voboost.components.section.SectionPopupBlock
import ru.voboost.components.select.Select
import ru.voboost.components.theme.Theme

/**
 * One native child handle retained in a parent's keyed registry.
 *
 * Holds the native [View], its stable [key] and [type], an optional [release] action invoked
 * exactly once when the node leaves the tree, and a [state] slot. [state] is created once in the
 * node's `create` closure (typically a [LatestHolder] that the single stable native listener
 * adapter captures) so a later `update` can refresh the latest callback through the SAME holder
 * the installed listener reads, without recreating the listener or the holder.
 */
internal class NodeHandle(
    val key: Any,
    val type: NodeType,
    val view: View,
    internal val state: Any? = null,
    internal val onRelease: (() -> Unit)? = null,
)

/**
 * Keyed handle registry for one parent (Section or horizontal row).
 *
 * Identity rules (handoff §5.5):
 * - Stable key + stable type reuses the same native instance.
 * - Stable key + changed type releases the old handle BEFORE the new type is created, so a
 *   mid-mutation throw never leaves a half-released registry. Creation happens after validation.
 * - Missing key creates a fresh handle.
 *
 * On [reconcile], removed handles have their consumer + internal listeners cleared before the
 * View is detached, then [NodeHandle.onRelease] runs exactly once. [releaseAll] releases the
 * entire registry and is called from `AndroidView.onRelease`.
 */
internal class HandleRegistry {
    private val handles = LinkedHashMap<Any, NodeHandle>()

    /**
     * Reconciles the desired children against the retained handles.
     *
     * @param desired desired children in target order
     * @param detachAndRelease clears listeners, removes the View from [parent], and runs the
     *   handle's release action once
     * @param attach attaches a (possibly reused) child View at [index]; the caller uses it to
     *   apply parent-specific spacing margins on first attach and to reorder retained Views
     */
    inline fun reconcile(
        desired: List<DesiredChild>,
        parent: ViewGroup,
        detachAndRelease: (View, NodeHandle) -> Unit,
        attach: (view: View, index: Int, isNew: Boolean) -> Unit,
    ) {
        val desiredTypes = HashMap<Any, NodeType>(desired.size)
        for (child in desired) desiredTypes[child.key] = child.type

        // Pass 1: release handles whose key left OR whose type changed. The new type is created
        // in Pass 2, so a type change never throws with the old View half-released.
        val toRemove = ArrayList<Any>()
        for ((key, handle) in handles) {
            val newType = desiredTypes[key]
            if (newType == null || newType != handle.type) {
                toRemove.add(key)
            }
        }
        for (key in toRemove) {
            val handle = handles.remove(key)!!
            detachAndRelease(handle.view, handle)
        }

        // Pass 2: create or reuse handles in desired order; apply properties; attach/reorder.
        desired.forEachIndexed { index, child ->
            val existing = handles[child.key]
            val handle = existing ?: child.create().also { handles[child.key] = it }
            child.update(handle.view, handle)
            attach(handle.view, index, existing == null)
        }
    }

    fun releaseAll(detachAndRelease: (View, NodeHandle) -> Unit) {
        for ((_, handle) in handles) {
            detachAndRelease(handle.view, handle)
        }
        handles.clear()
    }
}

/**
 * One desired child passed to [HandleRegistry.reconcile]. [create] builds the native View once with
 * its single stable listener adapter and the [LatestHolder] that adapter reads (stashed on the
 * returned [NodeHandle.state]); [update] applies the latest caller state to an existing or freshly
 * created View AND refreshes the same holder through [NodeHandle.state], so the retained listener
 * always reaches the latest callback.
 */
internal class DesiredChild(
    val key: Any,
    val type: NodeType,
    val create: () -> NodeHandle,
    val update: (View, NodeHandle) -> Unit,
)

/**
 * Mutable latest-callback holder for a single stable native listener adapter.
 *
 * A non-composable node DSL cannot call `rememberUpdatedState` per arbitrary node, so each handle
 * keeps one of these and the listener reads [get] on every event. [set] is called on every
 * recomposition from the corresponding [DesiredChild.update].
 */
internal class LatestHolder<T>(initial: T) {
    @Volatile
    private var value: T = initial

    fun get(): T = value

    fun set(next: T) {
        value = next
    }
}

/**
 * The top-level reconciler that owns one native [ru.voboost.components.screen.Screen] and keeps
 * its Tabs/Panel/Section tree in sync with the latest validated [ScreenDescription].
 *
 * All native mutation runs on the Android main thread (the reconciler is only invoked from a
 * Compose `AndroidView.update`, which is main-thread). The root Screen owns theme/language
 * authority; Java propagation updates descendants. Panels reuse across recomposition by key
 * (TabItem.value); sections reuse by their stable key; section children reuse by stable key+type.
 */
internal class ScreenReconciler(
    private val tabsFactory: (Context) -> ru.voboost.components.tabs.Tabs,
) {
    private val panelHandles = LinkedHashMap<String, Panel>()
    private val sectionKeys = java.util.IdentityHashMap<Panel, MutableMap<Section, Any>>()
    private val sectionRegistries = java.util.IdentityHashMap<Section, HandleRegistry>()

    // Row registries live on the reconciler instance (not a module-level static) so a disposed or
    // errored composition can never leak weighted-row Views or their callback holders into another
    // composition. Each horizontal-row LinearLayout owns one keyed HandleRegistry of row buttons.
    private val rowRegistries = java.util.IdentityHashMap<LinearLayout, HandleRegistry>()

    private var tabListener: ru.voboost.components.tabs.Tabs.OnValueChangeListener? = null
    private var liftListener: ru.voboost.components.screen.Screen.OnScreenLiftListener? = null
    private val selectedPanelCallback = LatestHolder<(String) -> Unit>({})
    private val screenLiftCallback = LatestHolder<((Int) -> Unit)?>(null)

    /**
     * Applies [selectedPanelKey] and [description] to the native [screen]. Assumes [description]
     * has already been validated by [validate].
     */
    fun apply(
        screen: ru.voboost.components.screen.Screen,
        selectedPanelKey: String,
        description: ScreenDescription,
        onSelectedPanelChange: (String) -> Unit,
        screenLiftState: Int,
        onScreenLift: ((Int) -> Unit)?,
        theme: Theme,
        language: Language,
    ) {
        selectedPanelCallback.set(onSelectedPanelChange)
        screenLiftCallback.set(onScreenLift)
        val context = screen.context
        val tabs = screen.tabs ?: tabsFactory(context).also { screen.setTabs(it) }

        // Root Screen owns theme/language authority; the caller passes the LATEST
        // values on every recomposition so a theme/language switch propagates to
        // descendants (created Panels/Sections/leaves below use these values).
        screen.setTheme(theme)
        screen.setLanguage(language)

        // Tabs: items + selection + single stable listener adapter reading the latest callback.
        tabs.setItems(description.panels.map { it.tab })
        if (tabListener == null) {
            tabListener =
                ru.voboost.components.tabs.Tabs.OnValueChangeListener { value ->
                    selectedPanelCallback.get().invoke(value)
                }
        }
        tabs.setOnValueChangeListener(tabListener)
        if (tabs.selectedValue != selectedPanelKey) {
            tabs.setSelectedValue(selectedPanelKey, false)
        }

        // Reconcile panels by key (TabItem.value). Build/reuse Panel Views, then feed them to
        // Screen.setPanels in declaration order. Screen.setPanels preserves identity-order reuse
        // and the active panel across the array swap.
        reconcilePanels(context, description.panels, theme, language)
        screen.setPanels(panelHandles.values.toTypedArray())
        screen.setActivePanel(indexOfPanelKey(description, selectedPanelKey))

        // Screen lift + single stable listener adapter; null physically clears the slot.
        screen.onScreenLift(screenLiftState)
        if (onScreenLift != null) {
            if (liftListener == null) {
                liftListener =
                    ru.voboost.components.screen.Screen.OnScreenLiftListener { state ->
                        screenLiftCallback.get()?.invoke(state)
                    }
            }
            screen.setOnScreenLiftListener(liftListener)
        } else {
            screen.setOnScreenLiftListener(null)
        }
    }

    /** Releases every retained handle and clears Screen-level listeners. */
    fun release(screen: ru.voboost.components.screen.Screen) {
        screen.tabs?.setOnValueChangeListener(null)
        tabListener = null
        selectedPanelCallback.set({})
        screen.setOnScreenLiftListener(null)
        liftListener = null
        screenLiftCallback.set(null)
        for ((_, panel) in panelHandles) {
            releasePanelSections(panel)
        }
        panelHandles.clear()
        releaseAllRowRegistries()
        screen.setTabs(null)
        screen.setPanels(null)
    }

    /**
     * Releases every horizontal-row registry owned by this reconciler, detaching each row button
     * and running its consumer [NodeHandle.onRelease] exactly once.
     */
    @VisibleForTesting
    internal fun releaseAllRowRegistries() {
        for ((_, registry) in rowRegistries) {
            registry.releaseAll { view, handle ->
                clearNodeListeners(view)
                (view.parent as? ViewGroup)?.removeView(view)
                handle.onRelease?.invoke()
            }
        }
        rowRegistries.clear()
    }

    private fun reconcilePanels(
        context: Context,
        panels: List<PanelDescription>,
        theme: Theme,
        language: Language,
    ) {
        val desiredKeys = HashSet<String>(panels.size)
        for (panel in panels) desiredKeys.add(panel.key)

        // Release panels whose key left the tree.
        val removedKeys = ArrayList<String>()
        for ((key, panel) in panelHandles) {
            if (key !in desiredKeys) {
                releasePanelSections(panel)
                removedKeys.add(key)
            }
        }
        for (key in removedKeys) panelHandles.remove(key)

        // Reuse or create panels in desired order; rebuild the ordered map.
        val ordered = LinkedHashMap<String, Panel>(panels.size)
        for (desc in panels) {
            val panel =
                panelHandles.remove(desc.key) ?: Panel(context).apply {
                    setTheme(theme)
                    setLanguage(language)
                }
            panel.setCompact(desc.compact)
            panel.setImage(desc.image)
            reconcilePanelSections(panel, desc.sections, theme, language)
            ordered[desc.key] = panel
        }
        panelHandles.clear()
        panelHandles.putAll(ordered)
    }

    private fun reconcilePanelSections(
        panel: Panel,
        sections: List<SectionDescription>,
        theme: Theme,
        language: Language,
    ) {
        val keyMap = sectionKeys.getOrPut(panel) { java.util.IdentityHashMap() }
        val currentSections = childViews(panel).filterIsInstance<Section>()
        val desiredByKey = LinkedHashMap<Any, SectionDescription>()
        for (s in sections) desiredByKey[s.key] = s

        // Remove sections whose key left; clear their listeners and child registries first.
        for (section in currentSections) {
            val key = keyMap[section]
            if (key == null || !desiredByKey.containsKey(key)) {
                section.setOnTitleCheckedChangeListener(null)
                releaseSectionRegistry(section)
                keyMap.remove(section)
                panel.removeView(section)
            }
        }

        // Reuse or create sections in desired order; apply properties; reorder retained ones.
        for ((idx, desc) in sections.withIndex()) {
            val section =
                currentSections.firstOrNull { current -> keyMap[current] == desc.key }
                    ?: Section(panel.context).apply {
                        setTheme(theme)
                        setLanguage(language)
                    }
            keyMap[section] = desc.key
            applySectionProperties(panel.context, section, desc, theme, language)
            if (section.parent !== panel) {
                panel.addView(section, idx)
            } else if (panel.indexOfChild(section) != idx) {
                panel.removeView(section)
                panel.addView(section, idx)
            }
        }
    }

    private fun applySectionProperties(
        context: Context,
        section: Section,
        desc: SectionDescription,
        theme: Theme,
        language: Language,
    ) {
        section.setTitle(desc.title)
        applySectionPopup(section, desc.infoText, desc.infoBlocks)
        if (desc.titleChecked != null) {
            val listener =
                Section.OnTitleCheckedChangeListener { checked ->
                    desc.onTitleCheckedChange?.invoke(checked)
                }
            if (!section.hasTitleCheckbox()) {
                section.setTitleCheckbox(desc.titleChecked, listener)
            } else {
                section.setOnTitleCheckedChangeListener(listener)
                if (section.isTitleChecked() != desc.titleChecked) {
                    section.setTitleCheckbox(desc.titleChecked)
                }
            }
        } else if (section.hasTitleCheckbox()) {
            section.clearTitleCheckbox()
        }
        reconcileSectionChildren(context, section, desc.children, theme, language)
    }

    private fun applySectionPopup(
        section: Section,
        infoText: Map<String, String>?,
        infoBlocks: List<SectionPopupBlock>?,
    ) {
        when {
            infoText != null -> section.setPopupText(infoText)
            infoBlocks != null ->
                section.setPopupText(infoBlocks.map { Section.PopupBlock(it.title, it.text) })
            else -> section.clearPopupText()
        }
    }

    private fun releasePanelSections(panel: Panel) {
        val keyMap = sectionKeys.remove(panel)
        for (section in childViews(panel).filterIsInstance<Section>()) {
            section.setOnTitleCheckedChangeListener(null)
            releaseSectionRegistry(section)
        }
        keyMap?.clear()
    }

    private fun releaseSectionRegistry(section: Section) {
        sectionRegistries.remove(section)?.releaseAll { view, handle ->
            // A HORIZONTAL_ROW leaf owns its own row-button HandleRegistry keyed on the
            // LinearLayout in rowRegistries. Release it here so removing a panel/section
            // that contains a horizontalRow does not leak the row's buttons/holders in
            // rowRegistries for the reconciler's lifetime (only releaseAllRowRegistries
            // on full disposal would otherwise clear them).
            if (handle.type == NodeType.HORIZONTAL_ROW && view is LinearLayout) {
                rowRegistries.remove(view)?.releaseAll { rowButton, rowHandle ->
                    clearNodeListeners(rowButton)
                    (rowButton.parent as? ViewGroup)?.removeView(rowButton)
                    rowHandle.onRelease?.invoke()
                }
            }
            clearNodeListeners(view)
            (view.parent as? ViewGroup)?.removeView(view)
            handle.onRelease?.invoke()
        }
    }

    private fun reconcileSectionChildren(
        context: Context,
        section: Section,
        children: List<ChildDescription>,
        theme: Theme,
        language: Language,
    ) {
        val registry = sectionRegistries.getOrPut(section) { HandleRegistry() }
        val desired = children.map { it.toDesiredChild(context, theme, language, rowRegistries) }
        registry.reconcile(
            desired = desired,
            parent = section,
            detachAndRelease = { view, handle ->
                clearNodeListeners(view)
                section.removeView(view)
                handle.onRelease?.invoke()
            },
            attach = { view, index, isNew ->
                attachSectionChild(section, view, index, isNew)
            },
        )
    }

    private fun attachSectionChild(
        section: Section,
        view: View,
        index: Int,
        isNew: Boolean,
    ) {
        if (isNew) {
            // Use the typed adders so the Section applies its spacing margins on first attach.
            when (view) {
                is Button -> section.addButton(view)
                is Radio -> section.addRadio(view)
                is Checkbox -> section.addCheckbox(view)
                is Select -> section.addSelect(view)
                is Buttons -> section.addButtons(view)
                else -> section.addView(view, index)
            }
        } else if (section.indexOfChild(view) != index) {
            // Reorder a retained View without recreating it. removeView+addView is used (instead of
            // a bare addView) because re-adding an existing direct child is the version-agnostic way
            // to move it; some ViewGroup implementations/shadows reject re-adding a self-parented
            // child and Section applies its bottom-margin bookkeeping in the typed remove path.
            section.removeView(view)
            section.addView(view, index)
        }
    }

    private fun indexOfPanelKey(
        desc: ScreenDescription,
        key: String,
    ): Int = desc.panels.indexOfFirst { it.key == key }
}

/**
 * Clears the consumer-facing native listener slot for a leaf View before detaching, so a late
 * event cannot fire into a stale callback.
 */
internal fun clearNodeListeners(view: View) {
    when (view) {
        is Button -> view.setOnClickListener(null)
        is Radio -> view.setOnValueChangeListener(null)
        is Checkbox -> view.setOnCheckedChangeListener(null)
        is Select -> view.setOnValueChangeListener(null)
        is Buttons -> view.setOnValueChangeListener(null)
    }
}

/**
 * Returns a snapshot of a ViewGroup's direct children. Used instead of the Kotlin
 * `androidx.core.view.children` extension to avoid pulling a new API surface into the reconciler
 * and to stay explicit about the iteration over the (possibly mutating) child array.
 */
internal fun childViews(group: ViewGroup): List<View> {
    val count = group.childCount
    val out = ArrayList<View>(count)
    for (i in 0 until count) {
        val child = group.getChildAt(i) ?: continue
        out.add(child)
    }
    return out
}
