package ru.voboost.components.screen;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.voboost.components.i18n.ILocalizable;
import ru.voboost.components.i18n.Language;
import ru.voboost.components.panel.Panel;
import ru.voboost.components.tabs.Tabs;
import ru.voboost.components.theme.IThemable;
import ru.voboost.components.theme.Theme;
import ru.voboost.components.toast.Toast;
import ru.voboost.components.toast.ToastTheme;

/**
 * Screen component - A full-screen container for automotive applications.
 *
 * <p>
 * This component provides a full-screen container with:
 * <ul>
 * <li>Multi-theme support (Free/Dreamer, Light/Dark)</li>
 * <li>Container layout management for Tabs and Panel components</li>
 * <li>Screen lift functionality for automotive use</li>
 * </ul>
 *
 * <p>
 * Usage:
 *
 * <pre>
 * Screen screen = new Screen(context);
 * screen.setTheme(Theme.FREE_LIGHT);
 * </pre>
 */
public class Screen extends ViewGroup implements IThemable, ILocalizable {
    // Constants
    public static final int SCREEN_LOWERED = 1;
    public static final int SCREEN_RAISED = 2;

    // Theme & Language
    private Theme currentTheme;
    private Language currentLanguage;

    // Offset fields (using defaults from ScreenTheme)
    private int offsetX = ScreenTheme.DEFAULT_OFFSET_X;
    private int offsetY = ScreenTheme.DEFAULT_OFFSET_Y;
    private int gapX = ScreenTheme.DEFAULT_GAP_X;

    // Animations (panel transition + tab indicator); disabled in pixel tests
    private boolean animationsEnabled = true;

    // Screen lift state
    private int screenLiftState = SCREEN_RAISED;
    private OnScreenLiftListener onScreenLiftListener;

    // Component references
    private Tabs tabs;
    private Panel[] panels;
    private int activePanelIndex = -1;
    private ScreenView tabsScrollView;
    private ScreenView[] panelWrappers;
    private Toast currentToast;
    private long tabsGeneration;
    private long panelsGeneration;
    private final Tabs.OnTabChangeListener panelSelectionListener = ignored -> syncActivePanelToTabs();

    // Reentrant structural-mutation serialization. A Tabs/Panels setter can be
    // reentered from a child detach/attach/theme/language callback while the
    // outer call is still mid-removeView. Executing the nested call inline
    // corrupts Android's child array. Instead, a nested call records the latest
    // request, bumps the generation (so the outer call detects it is stale),
    // and returns without touching the hierarchy. The outer call drains the
    // latest pending request after it safely returns.
    // null Tabs/Panel[] is a real queued clear operation, so each domain uses a
    // separate "has pending" boolean instead of relying on a null sentinel.
    private boolean tabsMutationInProgress;
    private boolean hasPendingTabsMutation;
    private Tabs pendingTabs;

    private boolean panelsMutationInProgress;
    private boolean hasPendingPanelsMutation;
    private Panel[] pendingPanelsSnapshot;

    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    // Animation state
    private AnimatorSet currentPanelTransition;
    private ScreenView animatingOutWrapper;

    // ============================================================
    // INTERFACES
    // ============================================================

    /**
     * Listener interface for screen lift state changes.
     */
    public interface OnScreenLiftListener {
        /**
         * Called when the screen lift state changes.
         *
         * @param state the new screen lift state (SCREEN_LOWERED or SCREEN_RAISED)
         */
        void onScreenLift(int state);
    }

    // ============================================================
    // CONSTRUCTORS
    // ============================================================

    public Screen(Context context) {
        super(context);
        init(context);
    }

    public Screen(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public Screen(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    public Screen(
            Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init(context);
    }

    // ============================================================
    // INITIALIZATION
    // ============================================================

    private Context savedContext;

    private void init(Context context) {
        this.savedContext = context;
        // Disable clip for panel transition animation and child overflow
        setClipChildren(false);
        setClipToPadding(false);
    }

    // ============================================================
    // PUBLIC API
    // ============================================================

    /**
     * Returns the available content height in pixels.
     * Fixed at {@link ScreenTheme#AVAILABLE_HEIGHT} (720) regardless of screen
     * lift state.
     */
    public int getAvailableHeight() {
        return ScreenTheme.AVAILABLE_HEIGHT;
    }
    /**
     * Sets the theme for the component.
     *
     * @param theme the theme to apply
     * @throws IllegalArgumentException if theme is null
     */
    @Override
    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }

        this.currentTheme = theme;
        setBackground(ScreenTheme.getBackgroundDrawable(savedContext, theme));
        propagateTheme(theme);
        invalidate();
    }

    /**
     * Returns the current theme.
     *
     * @return the current theme
     */
    public Theme getCurrentTheme() {
        return currentTheme;
    }

    /**
     * Sets the language for the component.
     *
     * @param language the language to apply
     * @throws IllegalArgumentException if language is null
     */
    @Override
    public void setLanguage(Language language) {
        if (language == null) {
            throw new IllegalArgumentException("Language cannot be null");
        }

        this.currentLanguage = language;
        propagateLanguage(language);
        invalidate();
    }

    /**
     * Returns the current language.
     *
     * @return the current language
     */
    public Language getCurrentLanguage() {
        return currentLanguage;
    }

    /**
     * Sets the X offset for the screen content.
     *
     * @param offsetX the X offset in pixels (must be non-negative)
     * @throws IllegalArgumentException if offsetX is negative
     */
    public void setOffsetX(int offsetX) {
        if (offsetX < 0) {
            throw new IllegalArgumentException("OffsetX cannot be negative");
        }

        this.offsetX = offsetX;
        requestLayout();
    }

    /**
     * Returns the current X offset.
     *
     * @return the X offset in pixels
     */
    public int getOffsetX() {
        return offsetX;
    }

    /**
     * Sets the Y offset for the screen content.
     *
     * @param offsetY the Y offset in pixels (must be non-negative)
     * @throws IllegalArgumentException if offsetY is negative
     */
    public void setOffsetY(int offsetY) {
        if (offsetY < 0) {
            throw new IllegalArgumentException("OffsetY cannot be negative");
        }

        this.offsetY = offsetY;
        if (tabs != null) {
            tabs.setTopPadding(offsetY);
        }
        requestLayout();
    }

    /**
     * Returns the current Y offset.
     *
     * @return the Y offset in pixels
     */
    public int getOffsetY() {
        return offsetY;
    }

    /**
     * Sets the horizontal gap between Tabs and Panel.
     *
     * @param gapX the gap in pixels (must be non-negative)
     * @throws IllegalArgumentException if gapX is negative
     */
    public void setGapX(int gapX) {
        if (gapX < 0) {
            throw new IllegalArgumentException("GapX cannot be negative");
        }

        this.gapX = gapX;
        requestLayout();
    }

    /**
     * Returns the current horizontal gap between Tabs and Panel.
     *
     * @return the gap in pixels
     */
    public int getGapX() {
        return gapX;
    }

    private ScreenView ensurePanelWrapper(int index) {
        if (panelWrappers == null || index < 0 || index >= panelWrappers.length) {
            return null;
        }
        ScreenView w = panelWrappers[index];
        if (w == null) {
            w = new ScreenView(getContext());
            w.setVerticalScrollBarEnabled(false);
            w.addView(panels[index]);
            panelWrappers[index] = w;
        }
        return w;
    }

    /**
     * Enables/disables panel transition and tab indicator animations.
     * Disabled in pixel tests so a single rendered frame is deterministic.
     */
    public void setAnimationsEnabled(boolean enabled) {
        this.animationsEnabled = enabled;
        if (tabs != null) {
            tabs.setAnimationsEnabled(enabled);
        }
    }

    /** Returns whether panel/tab animations are enabled. */
    public boolean isAnimationsEnabled() {
        return animationsEnabled;
    }

    /** Compact mode is a per-panel property; the Screen follows the active panel. */
    private boolean isActiveCompact() {
        Panel active = getActivePanel();
        return active != null && active.isCompact();
    }

    /**
     * Sets the Tabs component for the screen.
     * Screen observes tab changes without replacing the consumer listener owned by Tabs.
     *
     * @param tabs the Tabs component to add
     * @throws IllegalArgumentException if tabs already belongs to another parent
     */
    public void setTabs(Tabs tabs) {
        validateTabsParent(tabs);
        if (tabsMutationInProgress) {
            pendingTabs = tabs;
            hasPendingTabsMutation = true;
            tabsGeneration++;
            return;
        }
        tabsMutationInProgress = true;
        try {
            applyTabsMutation(tabs);
            while (hasPendingTabsMutation) {
                Tabs next = pendingTabs;
                pendingTabs = null;
                hasPendingTabsMutation = false;
                applyTabsMutation(next);
            }
        } finally {
            tabsMutationInProgress = false;
            pendingTabs = null;
            hasPendingTabsMutation = false;
        }
    }

    private void applyTabsMutation(Tabs tabs) {
        if (this.tabs == tabs) {
            if (tabs != null) {
                long operationGeneration = tabsGeneration;
                tabs.addOnTabChangeListener(panelSelectionListener);
                if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                    return;
                }
                tabs.setTopPadding(offsetY);
                if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                    return;
                }
                tabs.setAnimationsEnabled(animationsEnabled);
                if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                    return;
                }
                int selectedIndex = tabs.getSelectedIndex();
                if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                    return;
                }
                setActivePanel(selectedIndex);
            }
            return;
        }
        long operationGeneration = ++tabsGeneration;
        Tabs previousTabs = this.tabs;
        ScreenView previousWrapper = this.tabsScrollView;

        if (previousTabs != null) {
            previousTabs.removeOnTabChangeListener(panelSelectionListener);
            if (tabsGeneration != operationGeneration || this.tabs != previousTabs) {
                return;
            }
            if (previousWrapper != null) {
                if (previousTabs.getParent() == previousWrapper) {
                    previousWrapper.removeView(previousTabs);
                    if (tabsGeneration != operationGeneration || this.tabs != previousTabs) {
                        return;
                    }
                }
                if (previousWrapper.getParent() == this) {
                    super.removeView(previousWrapper);
                    if (tabsGeneration != operationGeneration || this.tabs != previousTabs) {
                        return;
                    }
                }
                if (this.tabsScrollView == previousWrapper) {
                    this.tabsScrollView = null;
                }
            } else if (previousTabs.getParent() == this) {
                super.removeView(previousTabs);
                if (tabsGeneration != operationGeneration || this.tabs != previousTabs) {
                    return;
                }
            }
        }

        this.tabs = tabs;

        // Add new tabs into a ScreenView wrapper (rubber-band stretch)
        if (tabs != null) {
            if (currentTheme != null) {
                tabs.setTheme(currentTheme);
                if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                    return;
                }
            }
            if (currentLanguage != null) {
                tabs.setLanguage(currentLanguage);
                if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                    return;
                }
            }
            ScreenView candidateWrapper = new ScreenView(getContext());
            candidateWrapper.setVerticalScrollBarEnabled(false);
            candidateWrapper.setClipChildren(false);
            candidateWrapper.setClipToPadding(false);

            // Sync Tabs internal top padding with Screen offsetY so the first
            // tab visually starts at offsetY from the screen top edge.
            tabs.setTopPadding(offsetY);
            if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                return;
            }

            this.tabsScrollView = candidateWrapper;
            candidateWrapper.addView(tabs);
            if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                return;
            }
            super.addView(candidateWrapper);
            if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                return;
            }

            tabs.addOnTabChangeListener(panelSelectionListener);
            if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                return;
            }
            tabs.setAnimationsEnabled(animationsEnabled);
            if (!isCurrentTabsOperation(operationGeneration, tabs)) {
                return;
            }
        }

        int selectedIndex = tabs != null ? tabs.getSelectedIndex() : -1;
        if (!isCurrentTabsOperation(operationGeneration, tabs)) {
            return;
        }
        setActivePanel(selectedIndex);
        if (!isCurrentTabsOperation(operationGeneration, tabs)) {
            return;
        }

        requestLayout();
    }

    private boolean isCurrentTabsOperation(long generation, @Nullable Tabs candidate) {
        return tabsGeneration == generation && tabs == candidate;
    }

    private void validateTabsParent(@Nullable Tabs candidate) {
        if (candidate == null || candidate.getParent() == null) {
            return;
        }
        boolean ownedByThisScreen = candidate == tabs
                && (candidate.getParent() == tabsScrollView || candidate.getParent() == this);
        if (!ownedByThisScreen) {
            throw new IllegalArgumentException("Tabs already has a foreign parent");
        }
    }

    private void syncActivePanelToTabs() {
        setActivePanel(tabs != null ? tabs.getSelectedIndex() : -1);
    }

    /**
     * Returns the current Tabs component.
     *
     * @return the Tabs component, or null if not set
     */
    public Tabs getTabs() {
        return tabs;
    }

    /**
     * Returns the ScrollView containing the Tabs component.
     *
     * @return the ScrollView containing tabs, or null if not set
     */
    public ScreenView getTabsScrollView() {
        return tabsScrollView;
    }

    /**
     * Returns the ScreenView wrapper around the panel at the given index, or
     * null if it has not been instantiated yet (panels are wrapped lazily on
     * first activation).
     */
    public ScreenView getPanelWrapper(int index) {
        if (panelWrappers == null || index < 0 || index >= panelWrappers.length) {
            return null;
        }
        return panelWrappers[index];
    }

    /**
     * Sets a defensively copied panel array. Repeating equal identity order is idempotent;
     * reordering preserves the active panel and its wrapper by identity. Removing the active
     * panel clears the selection.
     *
     * @param panels the array of unique, non-null Panel objects, or null to clear the panels
     * @throws IllegalArgumentException if an entry is null or the same Panel instance occurs more
     *     than once, or if an entry belongs to a parent not owned by this Screen
     */
    public void setPanels(Panel[] panels) {
        Panel[] newPanels = validateAndCopyPanels(panels);
        validatePanelParents(newPanels);
        if (panelsMutationInProgress) {
            pendingPanelsSnapshot = newPanels;
            hasPendingPanelsMutation = true;
            panelsGeneration++;
            return;
        }
        panelsMutationInProgress = true;
        try {
            applyPanelsMutation(newPanels);
            while (hasPendingPanelsMutation) {
                Panel[] next = pendingPanelsSnapshot;
                pendingPanelsSnapshot = null;
                hasPendingPanelsMutation = false;
                applyPanelsMutation(next);
            }
        } finally {
            panelsMutationInProgress = false;
            pendingPanelsSnapshot = null;
            hasPendingPanelsMutation = false;
        }
    }

    private void applyPanelsMutation(Panel[] newPanels) {
        validatePanelParents(newPanels);
        if (samePanelIdentityOrder(this.panels, newPanels)) {
            return;
        }
        long operationGeneration = ++panelsGeneration;
        Panel[] previousPanels = this.panels;
        ScreenView[] previousWrappers = this.panelWrappers;
        Panel activePanel = activePanelIndex >= 0
                && previousPanels != null
                && activePanelIndex < previousPanels.length
                ? previousPanels[activePanelIndex] : null;

        IdentityHashMap<Panel, Boolean> retainedPanels = new IdentityHashMap<>();
        if (previousPanels != null) {
            for (Panel panel : previousPanels) {
                retainedPanels.put(panel, Boolean.TRUE);
            }
        }
        if (newPanels != null) {
            for (Panel panel : newPanels) {
                if (!retainedPanels.containsKey(panel) && currentTheme != null) {
                    panel.setTheme(currentTheme);
                    if (panelsGeneration != operationGeneration) {
                        return;
                    }
                }
                if (!retainedPanels.containsKey(panel) && currentLanguage != null) {
                    panel.setLanguage(currentLanguage);
                    if (panelsGeneration != operationGeneration) {
                        return;
                    }
                }
            }
        }

        if (panelsGeneration != operationGeneration) {
            return;
        }

        cancelPanelTransition();
        if (panelsGeneration != operationGeneration) {
            return;
        }

        Map<Panel, ScreenView> reusableWrappers = new IdentityHashMap<>();
        if (previousPanels != null && previousWrappers != null) {
            for (int i = 0; i < previousPanels.length; i++) {
                ScreenView wrapper = previousWrappers[i];
                if (wrapper != null) {
                    if (wrapper.getParent() == this) {
                        super.removeView(wrapper);
                        if (panelsGeneration != operationGeneration) {
                            return;
                        }
                    }
                    reusableWrappers.put(previousPanels[i], wrapper);
                }
            }
        }

        ScreenView[] newWrappers = newPanels != null ? new ScreenView[newPanels.length] : null;
        if (newPanels != null) {
            for (int i = 0; i < newPanels.length; i++) {
                newWrappers[i] = reusableWrappers.remove(newPanels[i]);
            }
        }
        for (Map.Entry<Panel, ScreenView> entry : reusableWrappers.entrySet()) {
            ScreenView wrapper = entry.getValue();
            if (entry.getKey().getParent() == wrapper) {
                wrapper.removeView(entry.getKey());
                if (panelsGeneration != operationGeneration) {
                    return;
                }
            }
        }

        if (panelsGeneration != operationGeneration) {
            return;
        }

        this.panels = newPanels;
        this.panelWrappers = newWrappers;
        this.activePanelIndex = -1;

        // Preserve the previously active panel when it survives the replacement.
        // When it is gone (shrink/reorder dropped it) fall back to the current
        // Tabs selection if it points at a valid panel; otherwise clear.
        int targetIndex = indexOfPanelIdentity(newPanels, activePanel);
        if (targetIndex < 0 && tabs != null) {
            int tabsIndex = tabs.getSelectedIndex();
            if (panelsGeneration != operationGeneration) {
                return;
            }
            if (tabsIndex >= 0 && newPanels != null && tabsIndex < newPanels.length) {
                targetIndex = tabsIndex;
            }
        }
        setActivePanel(targetIndex);
        if (panelsGeneration != operationGeneration) {
            return;
        }
        requestLayout();
    }

    private void validatePanelParents(@Nullable Panel[] candidates) {
        if (candidates == null) {
            return;
        }
        IdentityHashMap<Panel, ScreenView> ownedWrappers = new IdentityHashMap<>();
        if (panels != null && panelWrappers != null) {
            for (int index = 0; index < panels.length; index++) {
                if (panelWrappers[index] != null) {
                    ownedWrappers.put(panels[index], panelWrappers[index]);
                }
            }
        }
        for (Panel panel : candidates) {
            if (panel.getParent() != null && panel.getParent() != ownedWrappers.get(panel)) {
                throw new IllegalArgumentException("Panel already has a foreign parent");
            }
        }
    }

    @Nullable
    private static Panel[] validateAndCopyPanels(@Nullable Panel[] panels) {
        if (panels == null) {
            return null;
        }

        Panel[] copy = Arrays.copyOf(panels, panels.length);
        IdentityHashMap<Panel, Boolean> identities = new IdentityHashMap<>();
        for (Panel panel : copy) {
            if (panel == null) {
                throw new IllegalArgumentException("Panel array cannot contain null elements");
            }
            if (identities.put(panel, Boolean.TRUE) != null) {
                throw new IllegalArgumentException(
                        "Panel array cannot contain the same instance more than once");
            }
        }

        return copy;
    }

    private static int indexOfPanelIdentity(@Nullable Panel[] panels, @Nullable Panel panel) {
        if (panels == null || panel == null) {
            return -1;
        }
        for (int i = 0; i < panels.length; i++) {
            if (panels[i] == panel) {
                return i;
            }
        }
        return -1;
    }

    private static boolean samePanelIdentityOrder(
            @Nullable Panel[] first, @Nullable Panel[] second) {
        if (first == second) {
            return true;
        }
        if (first == null || second == null || first.length != second.length) {
            return false;
        }
        for (int index = 0; index < first.length; index++) {
            if (first[index] != second[index]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Sets the active panel by index with slide animation.
     *
     * <p>Animation direction depends on relative position:
     * <ul>
     *   <li>If new index > old index: new panel slides UP from bottom, old slides UP and exits</li>
     *   <li>If new index < old index: new panel slides DOWN from top, old slides DOWN and exits</li>
     * </ul>
     *
     * <p>This matches the original Voyah implementation which uses 300ms vertical
     * translate animations (anim_slide_bottom_in/top_out and anim_slide_top_in/bottom_out).
     *
     * @param index the index of the panel to activate
     *              or an invalid index to clear logical and visible panel selection
     */
    public void setActivePanel(int index) {
        if (panels == null || index < 0 || index >= panels.length) {
            cancelPanelTransition();
            if (panelWrappers != null) {
                for (ScreenView wrapper : panelWrappers) {
                    if (wrapper != null && wrapper.getParent() == this) {
                        super.removeView(wrapper);
                    }
                    if (wrapper != null) {
                        wrapper.setTranslationY(0);
                    }
                }
            }
            animatingOutWrapper = null;
            activePanelIndex = -1;
            requestLayout();
            return;
        }

        if (activePanelIndex == index) {
            // Ensure wrapper is created and padding is fresh
            ScreenView activeWrapper = ensurePanelWrapper(index);
            if (activeWrapper.getParent() != this) {
                addView(activeWrapper);
                requestLayout();
            }
            return;
        }

        int oldIndex = activePanelIndex;
        ScreenView oldWrapper = (oldIndex >= 0 && panelWrappers != null
                && oldIndex < panelWrappers.length) ? panelWrappers[oldIndex] : null;

        // Cancel current animation if any
        cancelPanelTransition();

        // Lazy-create and attach the new wrapper
        ScreenView newWrapper = ensurePanelWrapper(index);
        if (newWrapper.getParent() != this) {
            addView(newWrapper);
        }
        activePanelIndex = index;

        // If no old wrapper (first call) - no animation
        if (oldWrapper == null || oldWrapper.getParent() != this) {
            requestLayout();
            return;
        }

        // Animations disabled (e.g. pixel tests): swap instantly
        if (!animationsEnabled) {
            super.removeView(oldWrapper);
            requestLayout();
            return;
        }

        // Determine animation direction
        boolean goingDown = index > oldIndex;

        // Remember outgoing wrapper for onMeasure/onLayout
        animatingOutWrapper = oldWrapper;

        // Need layout before animation for correct sizes
        requestLayout();

        // Animation distance: wrapper slides by its own height
        boolean activeCompact = isActiveCompact();
        int wrapperHeight = activeCompact ? getMeasuredHeight() : getMeasuredHeight() - offsetY;
        if (wrapperHeight <= 0) {
            wrapperHeight = activeCompact ? getHeight() : getHeight() - offsetY;
        }
        if (wrapperHeight <= 0) {
            super.removeView(oldWrapper);
            animatingOutWrapper = null;
            requestLayout();
            return;
        }

        // --- Animate old wrapper (exits) ---
        float oldEndY = goingDown ? -wrapperHeight : wrapperHeight;
        ObjectAnimator oldAnim = ObjectAnimator.ofFloat(
                oldWrapper, "translationY", 0, oldEndY);
        oldAnim.setDuration(ScreenTheme.PANEL_TRANSITION_DURATION);

        // --- Animate new wrapper (enters) ---
        float newStartY = goingDown ? wrapperHeight : -wrapperHeight;
        newWrapper.setTranslationY(newStartY);
        ObjectAnimator newAnim = ObjectAnimator.ofFloat(
                newWrapper, "translationY", newStartY, 0);
        newAnim.setDuration(ScreenTheme.PANEL_TRANSITION_DURATION);

        // --- Start both animations ---
        final ScreenView oldRef = oldWrapper;
        final ScreenView newRef = newWrapper;
        AnimatorSet transition = new AnimatorSet();
        currentPanelTransition = transition;
        transition.playTogether(oldAnim, newAnim);
        transition.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                finishPanelTransition(transition, oldRef, newRef);
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                finishPanelTransition(transition, oldRef, newRef);
            }
        });
        transition.start();
    }

    private void finishPanelTransition(
            @NonNull AnimatorSet transition,
            @Nullable ScreenView outgoingWrapper,
            @Nullable ScreenView incomingWrapper) {
        if (currentPanelTransition != transition) {
            return;
        }
        if (outgoingWrapper != null && outgoingWrapper.getParent() == this) {
            super.removeView(outgoingWrapper);
        }
        if (outgoingWrapper != null) {
            outgoingWrapper.setTranslationY(0);
        }
        if (incomingWrapper != null) {
            incomingWrapper.setTranslationY(0);
        }
        animatingOutWrapper = null;
        currentPanelTransition = null;
    }

    /**
     * Cancels any running panel transition animation.
     * The old panel is removed and translationY reset.
     */
    private void cancelPanelTransition() {
        AnimatorSet transition = currentPanelTransition;
        if (transition == null) {
            return;
        }

        transition.cancel();
        if (currentPanelTransition == transition) {
            ScreenView incomingWrapper =
                    panelWrappers != null
                                    && activePanelIndex >= 0
                                    && activePanelIndex < panelWrappers.length
                            ? panelWrappers[activePanelIndex]
                            : null;
            finishPanelTransition(transition, animatingOutWrapper, incomingWrapper);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (tabs != null) {
            tabs.addOnTabChangeListener(panelSelectionListener);
            syncActivePanelToTabs();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (tabs != null) {
            tabs.removeOnTabChangeListener(panelSelectionListener);
        }
        cancelPanelTransition();
        Toast toast = currentToast;
        currentToast = null;
        if (toast != null) {
            // Clear Screen's internal host observer so a late dismiss cannot re-enter
            // onHostedToastDismissed during teardown. The consumer callback is left intact.
            toast.setHostDismissObserver(null);
            toast.dismiss();
            if (toast.getParent() == this) {
                super.removeView(toast);
            }
        }
        super.onDetachedFromWindow();
    }

    /**
     * Returns the currently active panel.
     *
     * @return the active panel, or null if no panel is active
     */
    public Panel getActivePanel() {
        if (panels == null || activePanelIndex < 0 || activePanelIndex >= panels.length) {
            return null;
        }
        return panels[activePanelIndex];
    }

    /**
     * Returns a defensive copy of the panel array.
     *
     * @return the array of Panel objects
     */
    public Panel[] getPanels() {
        return panels != null ? Arrays.copyOf(panels, panels.length) : null;
    }

    /**
     * Sets the screen lift state.
     *
     * @param state the screen lift state (SCREEN_LOWERED or SCREEN_RAISED)
     * @throws IllegalArgumentException if state is invalid
     */
    public void onScreenLift(int state) {
        if (state != SCREEN_LOWERED && state != SCREEN_RAISED) {
            throw new IllegalArgumentException("Invalid screen lift state: " + state);
        }

        if (this.screenLiftState != state) {
            this.screenLiftState = state;

            // Notify listener if set
            if (onScreenLiftListener != null) {
                onScreenLiftListener.onScreenLift(state);
            }

            // Request layout to reflect state changes
            requestLayout();
        }
    }

    /**
     * Returns the current screen lift state.
     *
     * @return the screen lift state (SCREEN_LOWERED or SCREEN_RAISED)
     */
    public int getScreenLiftState() {
        return screenLiftState;
    }

    /**
     * Sets the screen lift listener.
     *
     * @param listener the listener to set
     */
    public void setOnScreenLiftListener(OnScreenLiftListener listener) {
        this.onScreenLiftListener = listener;
    }

    // ============================================================
    // TOAST MANAGEMENT
    // ============================================================

    /**
     * Shows a built, unattached Toast at the top of the screen.
     *
     * <p>The supplied Toast must not have a foreign parent. Screen validates that before any
     * mutation, deterministically dismisses the current toast, installs only Screen's
     * internal dismissal observer (preserving any consumer callback already set on the
     * Toast), attaches and shows the Toast through Screen, removes the View after dismissal,
     * and clears Screen ownership. Screen theme propagation continues to apply to a hosted
     * Toast.
     *
     * @param toast the built Toast to host (required, must be unattached)
     */
    public void showToast(@NonNull Toast toast) {
        if (toast == null) {
            throw new IllegalArgumentException("Toast cannot be null");
        }
        if (toast.getParent() != null) {
            throw new IllegalArgumentException("Toast already has a foreign parent");
        }

        // Deterministically dismiss the current toast before hosting the new one. The prior
        // toast's dismiss path removes its View and clears its host observer. Ownership of
        // currentToast is transferred to the new toast only after the prior one is torn down.
        Toast previous = currentToast;
        if (previous != null && previous != toast) {
            currentToast = null;
            previous.setHostDismissObserver(null);
            previous.dismiss();
            if (previous.getParent() == this) {
                removeToastView(previous);
            }
        }

        currentToast = toast;
        if (currentTheme != null) {
            toast.setTheme(currentTheme);
        }
        // Install only Screen's internal observer; preserve the consumer callback. The lambda
        // captures this specific Toast so dismissal removes the right View and clears the
        // right ownership slot.
        toast.setHostDismissObserver(() -> onHostedToastDismissed(toast));

        super.addView(toast);
        requestLayout();
        toast.show();
    }

    /**
     * Internal dismissal observer for a hosted Toast: removes the View after dismissal and
     * clears Screen ownership.
     *
     * @param toast the Toast that was dismissed
     */
    private void onHostedToastDismissed(@NonNull Toast toast) {
        if (toast.getParent() == this) {
            removeToastView(toast);
        }
        toast.setHostDismissObserver(null);
        if (currentToast == toast) {
            currentToast = null;
        }
    }

    /**
     * Shows a toast message at the top of the screen.
     *
     * @param text the message text
     * @param duration auto-dismiss duration in milliseconds (use ToastTheme.DURATION_SHORT or DURATION_LONG)
     */
    public void showToast(String text, long duration) {
        Toast toast = new Toast(getContext());
        toast.setContent(text);
        toast.setDuration(duration);
        showToast(toast);
    }

    /**
     * Dismisses the currently shown toast, if any.
     */
    public void dismissToast() {
        if (currentToast != null && currentToast.isShowing()) {
            currentToast.dismiss();
        }
    }

    /**
     * Returns the currently shown toast, or null.
     *
     * @return the current toast, or null if no toast is showing
     */
    public Toast getCurrentToast() {
        return currentToast;
    }

    /**
     * Private helper to remove toast view after dismiss animation completes.
     *
     * @param toast the toast to remove
     */
    private void removeToastView(Toast toast) {
        super.removeView(toast);
    }

    // ============================================================
    // THEME & LANGUAGE PROPAGATION
    // ============================================================

    /**
     * Applies the theme once to a snapshot of current logical tabs, panels, and toast.
     *
     * @param theme the theme to propagate
     */
    @Override
    public void propagateTheme(Theme theme) {
        if (theme == null) {
            return;
        }

        // Update tabs theme (setTheme will propagate to children)
        Tabs tabsSnapshot = tabs;
        Panel[] panelsSnapshot = panels != null ? panels.clone() : null;
        Toast toastSnapshot = currentToast;
        if (tabsSnapshot != null && tabs == tabsSnapshot) {
            tabsSnapshot.setTheme(theme);
        }

        // Update all panels theme (setTheme will propagate to children)
        if (panelsSnapshot != null) {
            for (Panel panel : panelsSnapshot) {
                if (containsPanelIdentity(panels, panel)) {
                    panel.setTheme(theme);
                }
            }
        }

        // Update toast theme
        if (toastSnapshot != null && currentToast == toastSnapshot) {
            toastSnapshot.setTheme(theme);
        }
    }

    /**
     * Applies the language once to a snapshot of current logical tabs and panels.
     *
     * @param language the language to propagate
     */
    @Override
    public void propagateLanguage(Language language) {
        if (language == null) {
            return;
        }

        // Update tabs language (setLanguage will propagate to children)
        Tabs tabsSnapshot = tabs;
        Panel[] panelsSnapshot = panels != null ? panels.clone() : null;
        if (tabsSnapshot != null && tabs == tabsSnapshot) {
            tabsSnapshot.setLanguage(language);
        }

        // Update all panels language (setLanguage will propagate to children)
        if (panelsSnapshot != null) {
            for (Panel panel : panelsSnapshot) {
                if (containsPanelIdentity(panels, panel)) {
                    panel.setLanguage(language);
                }
            }
        }
    }

    private static boolean containsPanelIdentity(
            @Nullable Panel[] candidates, @Nullable Panel target) {
        return indexOfPanelIdentity(candidates, target) >= 0;
    }

    // ============================================================
    // MEASUREMENT
    // ============================================================

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int availableHeight = getAvailableHeight();

        // Measure Tabs with AT_MOST to allow natural height
        if (tabs != null) {
            int tabsWidthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
            int tabsHeightSpec = MeasureSpec.makeMeasureSpec(availableHeight, MeasureSpec.AT_MOST);
            tabs.measure(tabsWidthSpec, tabsHeightSpec);
        }

        // Tabs ScreenView: full available height
        if (tabsScrollView != null) {
            int scrollViewWidthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
            int scrollViewHeightSpec = MeasureSpec.makeMeasureSpec(availableHeight, MeasureSpec.EXACTLY);
            tabsScrollView.measure(scrollViewWidthSpec, scrollViewHeightSpec);
        }

        int tabsWidth = (tabs != null) ? tabs.getMeasuredWidth() : 0;

        // Panel ScreenView: compact → availableHeight, wide → availableHeight - offsetY
        boolean activeCompact = isActiveCompact();
        int panelWidth = activeCompact ? ScreenTheme.PANEL_WIDTH : (width - offsetX - tabsWidth - gapX);
        int wrapperHeight = activeCompact ? availableHeight : availableHeight - offsetY;

        // Measure active panel-wrapper
        ScreenView activeWrapper = (panelWrappers != null && activePanelIndex >= 0
                && activePanelIndex < panelWrappers.length) ? panelWrappers[activePanelIndex] : null;
        if (activeWrapper != null) {
            int wSpec = MeasureSpec.makeMeasureSpec(panelWidth, MeasureSpec.EXACTLY);
            int hSpec = MeasureSpec.makeMeasureSpec(wrapperHeight, MeasureSpec.EXACTLY);
            activeWrapper.measure(wSpec, hSpec);
        }

        // Measure animating-out wrapper (during transition it's still a child)
        if (animatingOutWrapper != null && animatingOutWrapper.getParent() == this) {
            int wSpec = MeasureSpec.makeMeasureSpec(panelWidth, MeasureSpec.EXACTLY);
            int hSpec = MeasureSpec.makeMeasureSpec(wrapperHeight, MeasureSpec.EXACTLY);
            animatingOutWrapper.measure(wSpec, hSpec);
        }

        // Measure toast if visible
        if (currentToast != null && currentToast.getVisibility() == View.VISIBLE) {
            int toastWidthSpec = MeasureSpec.makeMeasureSpec(
                    ToastTheme.WIDTH, MeasureSpec.EXACTLY);
            int toastHeightSpec = MeasureSpec.makeMeasureSpec(
                    ToastTheme.HEIGHT, MeasureSpec.EXACTLY);
            currentToast.measure(toastWidthSpec, toastHeightSpec);
        }

        setMeasuredDimension(width, height);
    }

    // ============================================================
    // LAYOUT
    // ============================================================

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int width = right - left;
        int availableHeight = getAvailableHeight();
        int tabsWidth = 0;

        // Layout ScreenView for tabs at offsetX, full available height
        if (tabsScrollView != null) {
            int scrollViewLeft = offsetX;
            int scrollViewRight = scrollViewLeft + tabsScrollView.getMeasuredWidth();
            tabsScrollView.layout(scrollViewLeft, 0, scrollViewRight, availableHeight);

            tabsWidth = tabsScrollView.getMeasuredWidth();
        }

        // Layout active panel-wrapper: compact at Y=0, wide at Y=offsetY
        int panelTop = isActiveCompact() ? 0 : offsetY;
        ScreenView activeWrapper = (panelWrappers != null && activePanelIndex >= 0
                && activePanelIndex < panelWrappers.length) ? panelWrappers[activePanelIndex] : null;
        if (activeWrapper != null && activeWrapper.getParent() == this) {
            int panelLeft = offsetX + tabsWidth + gapX;
            int panelRight = panelLeft + activeWrapper.getMeasuredWidth();
            activeWrapper.layout(panelLeft, panelTop, panelRight, panelTop + activeWrapper.getMeasuredHeight());
        }

        // Layout animating-out wrapper at the same position
        if (animatingOutWrapper != null && animatingOutWrapper.getParent() == this) {
            int panelLeft = offsetX + tabsWidth + gapX;
            int panelRight = panelLeft + animatingOutWrapper.getMeasuredWidth();
            animatingOutWrapper.layout(panelLeft, panelTop, panelRight, panelTop + animatingOutWrapper.getMeasuredHeight());
        }

        // Layout toast at top center if visible
        if (currentToast != null && currentToast.getVisibility() == View.VISIBLE) {
            int toastWidth = currentToast.getMeasuredWidth();
            int toastHeight = currentToast.getMeasuredHeight();
            int toastLeft = (width - toastWidth) / 2;
            int toastTop = ToastTheme.TOP_OFFSET;
            currentToast.layout(toastLeft, toastTop,
                    toastLeft + toastWidth, toastTop + toastHeight);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        // Draw compact panel image BEFORE children so it appears behind the ScreenView.
        // Gaps between sections (margins) let the image show through.
        Panel activePanel = getActivePanel();
        if (activePanel != null && activePanel.getImage() != null) {
            float imageRight = getWidth() - activePanel.getImageMarginRight();
            float imageLeft = imageRight - activePanel.getImageWidth();
            canvas.drawBitmap(activePanel.getImage(), imageLeft, 0, imagePaint);
        }

        super.dispatchDraw(canvas);
    }

    // ============================================================
    // BUILDER API
    // ============================================================

    /**
     * Creates a new Builder for Screen.
     *
     * @param context the Android context
     * @param theme the theme to apply
     * @return a new Builder instance
     */
    @NonNull
    public static Builder create(@NonNull android.content.Context context,
                                 @NonNull Theme theme) {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        return new Builder(context, theme);
    }

    /**
     * Creates a new Builder for Screen with an explicit language.
     *
     * <p>This is the preferred parity entry point for the Kotlin two-phase DSL. The built
     * Screen has both theme and language applied.
     *
     * @param context  the Android context (required)
     * @param theme    the theme to apply (required)
     * @param language the language to apply (required)
     * @return a new Builder instance
     */
    @NonNull
    public static Builder create(@NonNull android.content.Context context,
                                 @NonNull Theme theme,
                                 @NonNull Language language) {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        if (language == null) {
            throw new IllegalArgumentException("Language cannot be null");
        }
        return new Builder(context, theme, language);
    }

    /**
     * Builder for creating Screen instances with a fluent API.
     */
    public static class Builder {
        private final android.content.Context context;
        private final Theme theme;
        private final Language language;
        private Integer backgroundColor;
        private Tabs tabs;
        private Panel[] panels;
        private OnScreenLiftListener onScreenLiftListener;
        private Integer offsetX;
        private Integer offsetY;
        private Integer gapX;
        private boolean animationsEnabled;
        private boolean animationsEnabledSet;

        private Builder(android.content.Context context, Theme theme) {
            this(context, theme, null);
        }

        private Builder(android.content.Context context, Theme theme, Language language) {
            this.context = context;
            this.theme = theme;
            this.language = language;
        }

        /**
         * Sets the background color for the screen.
         *
         * @param color the background color
         * @return this Builder instance
         */
        @NonNull
        public Builder backgroundColor(@NonNull int color) {
            this.backgroundColor = color;
            return this;
        }

        /**
         * Sets the background color for the screen from hex string.
         *
         * @param hexColor the hex color string (e.g. "#000000")
         * @return this Builder instance
         */
        @NonNull
        public Builder backgroundColorHex(@NonNull String hexColor) {
            this.backgroundColor = android.graphics.Color.parseColor(hexColor);
            return this;
        }

        /**
         * Sets the Screen content offsets and the horizontal Tabs/Panel gap in one call. All
         * three values MUST be non-negative; a negative value throws before any of the three
         * is applied.
         *
         * @param offsetX the X offset in pixels (must be non-negative)
         * @param offsetY the Y offset in pixels (must be non-negative)
         * @param gapX    the horizontal gap in pixels (must be non-negative)
         * @return this Builder instance
         * @throws IllegalArgumentException if any value is negative
         */
        @NonNull
        public Builder offsets(int offsetX, int offsetY, int gapX) {
            if (offsetX < 0 || offsetY < 0 || gapX < 0) {
                throw new IllegalArgumentException(
                        "offsets() values cannot be negative: "
                                + offsetX + ", " + offsetY + ", " + gapX);
            }
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.gapX = gapX;
            return this;
        }

        /**
         * Enables or disables panel transition animations on the built Screen. When unset the
         * Screen keeps its default enabled state.
         *
         * @param enabled true to enable animations, false to jump instantly
         * @return this Builder instance
         */
        @NonNull
        public Builder animationsEnabled(boolean enabled) {
            this.animationsEnabled = enabled;
            this.animationsEnabledSet = true;
            return this;
        }

        /**
         * Sets the Tabs component for the screen.
         *
         * @param tabs the Tabs component
         * @return this Builder instance
         */
        @NonNull
        public Builder tabs(@NonNull Tabs tabs) {
            this.tabs = tabs;
            return this;
        }

        /**
         * Sets the array of panels for the screen.
         *
         * @param panels the array of Panel objects
         * @return this Builder instance
         */
        @NonNull
        public Builder panels(@NonNull Panel[] panels) {
            this.panels = panels;
            return this;
        }

        /**
         * Sets the screen lift listener.
         *
         * @param listener the listener to set
         * @return this Builder instance
         */
        @NonNull
        public Builder onScreenLift(@Nullable OnScreenLiftListener listener) {
            this.onScreenLiftListener = listener;
            return this;
        }

        /**
         * Builds and returns the Screen instance.
         *
         * @return a new Screen instance
         */
        @NonNull
        public Screen build() {
            // Validate the aggregate BEFORE constructing any Screen state so a bad
            // configuration never leaves a partially built aggregate.
            if (tabs != null && panels != null && panels.length != tabs.getItems().size()) {
                throw new IllegalArgumentException(
                        "Panel count (" + panels.length + ") must equal tab count ("
                                + tabs.getItems().size() + ")");
            }
            Screen screen = new Screen(context);
            screen.setTheme(theme);
            if (language != null) {
                screen.setLanguage(language);
            }
            if (backgroundColor != null) {
                screen.setBackgroundColor(backgroundColor);
            }
            // Apply offsets BEFORE tabs/panels so the layout uses the configured values.
            if (offsetX != null) {
                screen.setOffsetX(offsetX);
            }
            if (offsetY != null) {
                screen.setOffsetY(offsetY);
            }
            if (gapX != null) {
                screen.setGapX(gapX);
            }
            if (animationsEnabledSet) {
                screen.setAnimationsEnabled(animationsEnabled);
            }
            // Set panels BEFORE tabs so setActivePanel() can find them
            if (panels != null) {
                screen.setPanels(panels);
            }
            if (tabs != null) {
                screen.setTabs(tabs);
            }
            if (onScreenLiftListener != null) {
                screen.setOnScreenLiftListener(onScreenLiftListener);
            }
            return screen;
        }
    }
}
