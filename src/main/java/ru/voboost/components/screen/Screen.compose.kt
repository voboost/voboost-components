package ru.voboost.components.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.panel.Panel
import ru.voboost.components.screen.compose.ScreenContentScope
import ru.voboost.components.screen.compose.ScreenReconciler
import ru.voboost.components.screen.compose.buildScreenDescription
import ru.voboost.components.screen.compose.validate
import ru.voboost.components.tabs.TabItem
import ru.voboost.components.tabs.Tabs
import ru.voboost.components.theme.Theme

/**
 * Screen component for Jetpack Compose.
 *
 * Full-screen container with tabs and panels. Automatically manages Tabs creation
 * and panel switching based on selectedTab state.
 *
 * @param tabs List of TabItem for sidebar navigation
 * @param panels Array of Panel components for each tab
 * @param selectedTab Currently selected tab value
 * @param onTabSelected Callback when tab selection changes
 * @param theme Theme enum value
 * @param language Language enum value, propagated to the whole component tree
 * @param offsetX Horizontal offset in pixels (default: 175)
 * @param offsetY Vertical offset in pixels (default: 50)
 * @param gapX Horizontal gap between tabs and panels in pixels (default: 0)
 * @param screenLiftState Screen lift state (1=lowered, 2=raised, default: 2)
 * @param onScreenLift Callback when screen lift state changes
 * @param onScreenReady Callback invoked once with the underlying Screen view after its first update
 *   has installed all current props, allowing imperative interop actions such as showToast
 *   (renamed to `onViewCreated` in the keyed Compose content overload below; semantics identical)
 *
 * Panels are installed before the selected tab is activated. Recomposition updates panel
 * content and dispatches through the latest callbacks; nullable lift callbacks are removed
 * from the native view when null. All parameters and the underlying view are main-thread state.
 */
@Composable
fun Screen(
    tabs: List<TabItem>,
    panels: Array<Panel>,
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    theme: Theme,
    language: Language,
    offsetX: Int = 175,
    offsetY: Int = 50,
    gapX: Int = 0,
    screenLiftState: Int = 2,
    onScreenLift: ((Int) -> Unit)? = null,
    onScreenReady: ((ru.voboost.components.screen.Screen) -> Unit)? = null,
) {
    ScreenContent(
        tabs = tabs,
        panels = panels,
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        theme = theme,
        language = language,
        offsetX = offsetX,
        offsetY = offsetY,
        gapX = gapX,
        screenLiftState = screenLiftState,
        onScreenLift = onScreenLift,
        onScreenReady = onScreenReady,
        screenFactory = { ru.voboost.components.screen.Screen(it) },
        tabsFactory = { Tabs(it) },
    )
}

/**
 * Keyed Compose Screen content API (Layer 3 — preferred).
 *
 * Renders a full-screen container from a keyed, typed content tree declared through [content].
 * The non-composable scope lambda is re-executed on every recomposition to produce a fresh
 * immutable description tree; the tree is validated before any native mutation and then reconciled
 * against the native Screen so stable key+type nodes reuse their native instances across reorder
 * and recomposition. Selection and panel descriptions are atomic: [selectedPanelKey] must match a
 * panel declared in [content], and panel identity is derived solely from each [TabItem.value]
 * (stable and non-empty).
 *
 * Controlled-state semantics: [selectedPanelKey], radio/select values, checkbox checked state, and
 * nullable content properties are authoritative whenever reconciliation runs. A native touch may
 * update a control optimistically before it emits its callback; the callback requests a caller
 * state update and, if caller state is unchanged, the next recomposition restores the supplied
 * value. Native listeners always reach the latest lambdas through one stable adapter per handle.
 *
 * [onViewCreated] fires exactly once per newly created native Screen after its initial
 * properties, listeners, and tree are installed; it is not replayed on ordinary recomposition.
 * The existing array-based `Screen` overload above remains available during the compatibility
 * period.
 *
 * @param selectedPanelKey value of the currently selected panel's TabItem (must match a declared panel)
 * @param onSelectedPanelChange callback when the selected panel changes (reaches the latest lambda)
 * @param theme Theme enum value; root Screen owns theme authority and propagates to descendants
 * @param language Language enum value; root Screen owns language authority and propagates to descendants
 * @param modifier Compose modifier applied to the AndroidView
 * @param offsetX horizontal offset in pixels (default: 175)
 * @param offsetY vertical offset in pixels (default: 50)
 * @param gapX horizontal gap between tabs and panels in pixels (default: 0)
 * @param screenLiftState screen lift state (default: SCREEN_RAISED)
 * @param onScreenLift callback when screen lift state changes; null physically clears the slot
 * @param onViewCreated one-shot callback with the underlying native Screen after first installation
 * @param content keyed, typed content tree declared through [ScreenContentScope]
 */
@Composable
fun Screen(
    selectedPanelKey: String,
    onSelectedPanelChange: (String) -> Unit,
    theme: Theme,
    language: Language,
    modifier: Modifier = Modifier,
    offsetX: Int = 175,
    offsetY: Int = 50,
    gapX: Int = 0,
    screenLiftState: Int = Screen.SCREEN_RAISED,
    onScreenLift: ((Int) -> Unit)? = null,
    onViewCreated: ((Screen) -> Unit)? = null,
    content: ScreenContentScope.() -> Unit,
) {
    val currentOnSelectedPanelChange = rememberUpdatedState(onSelectedPanelChange)
    val currentOnScreenLift = rememberUpdatedState(onScreenLift)
    val currentOnViewCreated = rememberUpdatedState(onViewCreated)
    val createdScreen = remember { arrayOfNulls<Screen>(1) }
    val reconciler =
        remember {
            ScreenReconciler(
                tabsFactory = { Tabs(it) },
            )
        }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            Screen(context).also { screen ->
                createdScreen[0] = screen
            }
        },
        update = { screenView ->
            // Execute the non-composable scope DSL on every recomposition → fresh description tree.
            val description = buildScreenDescription(content)
            // Validate the complete tree BEFORE any native mutation. A bad tree throws
            // IllegalArgumentException (reporting the parent path and key) before any native View is
            // created or mutated, satisfying the failure-before-mutation contract.
            description.validate(selectedPanelKey)
            // Root Screen owns theme/language + offsets.
            screenView.setTheme(theme)
            screenView.setLanguage(language)
            screenView.setOffsetX(offsetX)
            screenView.setOffsetY(offsetY)
            screenView.setGapX(gapX)
            // Reconcile the keyed tree against the native Screen.
            reconciler.apply(
                screen = screenView,
                selectedPanelKey = selectedPanelKey,
                description = description,
                onSelectedPanelChange = { currentOnSelectedPanelChange.value(it) },
                screenLiftState = screenLiftState,
                onScreenLift = { state -> currentOnScreenLift.value?.invoke(state) },
                theme = theme,
                language = language,
            )
            // onViewCreated fires exactly once per newly created native Screen, after the first
            // update has installed initial properties/listeners/tree.
            if (createdScreen[0] === screenView) {
                createdScreen[0] = null
                currentOnViewCreated.value?.invoke(screenView)
            }
        },
        onRelease = { screenView ->
            // Release the entire keyed registry (sections, leaves, and horizontal rows) and clear
            // Screen-level listeners. Row registries live on the reconciler instance.
            reconciler.release(screenView)
        },
    )
}

@Composable
internal fun ScreenContent(
    tabs: List<TabItem>,
    panels: Array<Panel>,
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    theme: Theme,
    language: Language,
    offsetX: Int,
    offsetY: Int,
    gapX: Int,
    screenLiftState: Int,
    onScreenLift: ((Int) -> Unit)?,
    onScreenReady: ((ru.voboost.components.screen.Screen) -> Unit)?,
    screenFactory: (android.content.Context) -> ru.voboost.components.screen.Screen,
    tabsFactory: (android.content.Context) -> Tabs,
) {
    val currentOnTabSelected = rememberUpdatedState(onTabSelected)
    val currentOnScreenLift = rememberUpdatedState(onScreenLift)
    val currentOnScreenReady = rememberUpdatedState(onScreenReady)
    val readyScreen = remember { arrayOfNulls<ru.voboost.components.screen.Screen>(1) }
    val tabListener =
        remember {
            Tabs.OnValueChangeListener { currentOnTabSelected.value(it) }
        }
    val liftListener =
        remember {
            ru.voboost.components.screen.Screen.OnScreenLiftListener {
                currentOnScreenLift.value?.invoke(it)
            }
        }

    AndroidView(
        factory = { context ->
            screenFactory(context).apply {
                setTabs(tabsFactory(context))
            }
        },
        update = { screenView ->
            screenView.setTheme(theme)
            screenView.setLanguage(language)
            screenView.setOffsetX(offsetX)
            screenView.setOffsetY(offsetY)
            screenView.setGapX(gapX)

            val currentPanels = screenView.getPanels()
            if (currentPanels == null || !currentPanels.contentEquals(panels)) {
                screenView.setPanels(panels)
            }

            screenView.getTabs()?.apply {
                setItems(tabs)
                setOnValueChangeListener(tabListener)

                if (selectedTab != getSelectedValue()) {
                    setSelectedValue(selectedTab, false)
                }
                screenView.setActivePanel(getSelectedIndex())
            }

            // Update screen lift state
            screenView.onScreenLift(screenLiftState)
            screenView.setOnScreenLiftListener(if (onScreenLift != null) liftListener else null)

            // AndroidView invokes update after factory. Report readiness only after that first
            // update has installed all current state, and once for each created native view.
            if (readyScreen[0] !== screenView) {
                readyScreen[0] = screenView
                currentOnScreenReady.value?.invoke(screenView)
            }
        },
        onReset = { view ->
            // Cleanup listeners to prevent memory leaks
            view.getTabs()?.setOnValueChangeListener(null)
            view.setOnScreenLiftListener(null)
        },
        onRelease = { view ->
            view.getTabs()?.setOnValueChangeListener(null)
            view.setOnScreenLiftListener(null)
            view.setTabs(null)
            view.setPanels(null)
        },
    )
}
