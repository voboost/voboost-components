package ru.voboost.components.popup;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import ru.voboost.components.theme.Theme;

/**
 * Popup — universal overlay container for Dialog, SelectPopup, SectionPopup.
 *
 * <p>
 * Provides gradient overlay (matching original Voyah dialog_window.xml),
 * rounded content panel, and scale+fade enter/exit animations.
 * Does not define its own content — consumers set the content view
 * via {@link #setPopupContentView(View)}.
 *
 * <p>
 * Used through aggregation:
 * <ul>
 * <li>Dialog — shows title, message, buttons</li>
 * <li>SelectPopup — shows wheel picker with Save/Cancel</li>
 * <li>SectionPopup — shows info text with close button</li>
 * </ul>
 */
public class Popup extends Dialog {
    private Theme currentTheme = null;
    private PopupColors colors;
    private FrameLayout contentContainer;
    private FrameLayout rootLayout;
    private boolean dismissOnTouchOutside = true;
    private DefaultLifecycleObserver lifecycleObserver;
    private LifecycleOwner observedOwner;
    private Runnable onDismissAction;
    private AnimatorSet currentAnimator;
    private boolean dismissRequested;
    private boolean showSessionActive;
    private int customAnimationDuration = -1; // -1 means use default

    public Popup(Context context) {
        super(context, android.R.style.Theme_Translucent_NoTitleBar);
        init();
    }

    private void init() {
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        // Root layout — full-screen overlay
        rootLayout = new FrameLayout(getContext());
        rootLayout.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        // Touch outside → dismiss
        rootLayout.setOnClickListener(v -> {
            if (dismissOnTouchOutside) {
                dismissWithAnimation();
            }
        });

        // Content container — centered panel
        contentContainer = new FrameLayout(getContext());
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                (int) PopupDimensions.PANEL_WIDTH_PX,
                (int) PopupDimensions.PANEL_HEIGHT_PX);
        panelParams.gravity = Gravity.CENTER;
        contentContainer.setLayoutParams(panelParams);

        // Prevent click-through to overlay
        contentContainer.setClickable(true);

        int padding = (int) PopupDimensions.PADDING_PX;
        contentContainer.setPadding(padding, padding, padding, padding);

        rootLayout.addView(contentContainer);

        super.setContentView(rootLayout);

        // Make window full-screen and transparent
        Window window = getWindow();
        if (window != null) {
            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            // Disable standard Android dim — overlay is drawn as gradient
            // (matches original QGVoyahDialog.setDimAmount(0.0f))
            window.setDimAmount(0.0f);
        }
    }

    /**
     * Sets the visual theme.
     */
    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        this.currentTheme = theme;
        this.colors = PopupTheme.getColors(theme);
        applyThemeColors();
    }

    public Theme getCurrentTheme() {
        return currentTheme;
    }

    private void applyThemeColors() {
        if (colors == null) return;

        View rootView = getRootView();
        if (rootView != null) {
            rootView.setBackground(PopupOverlayGradient.createOverlayDrawable());
        }

        if (colors.panelBackgroundDrawable != null) {
            contentContainer.setBackground(colors.panelBackgroundDrawable.getConstantState().newDrawable().mutate());
        } else {
            GradientDrawable panelBg = new GradientDrawable();
            panelBg.setColor(colors.panelBackground);
            panelBg.setCornerRadius(PopupDimensions.CORNER_RADIUS_PX);
            contentContainer.setBackground(panelBg);
        }
    }

    private View getRootView() {
        return rootLayout;
    }

    /**
     * Sets the content view inside the popup panel.
     * This is what Dialog, Select etc. use to inject their content.
     *
     * @param view the content view
     */
    public void setPopupContentView(View view) {
        contentContainer.removeAllViews();
        if (view != null) {
            contentContainer.addView(view);
        }
    }

    /**
     * Returns the content container for subclasses.
     */
    protected FrameLayout getContentContainer() {
        return contentContainer;
    }

    /**
     * Visible-for-testing accessor that returns the full overlay view
     * (scrim background + centered panel). Used by Robolectric visual tests
     * to composite the popup on top of the activity's screen bitmap.
     * Resets enter-animation state (alpha/scale) so the panel is fully
     * visible even though ObjectAnimator does not run synchronously in
     * Robolectric.
     */
    public View getOverlayViewForTest() {
        contentContainer.setAlpha(1f);
        contentContainer.setScaleX(1f);
        contentContainer.setScaleY(1f);
        return rootLayout;
    }

    /**
     * Sets whether popup dismisses on touch outside the panel.
     */
    public void setDismissOnTouchOutside(boolean dismiss) {
        this.dismissOnTouchOutside = dismiss;
        setCanceledOnTouchOutside(dismiss);
    }

    /**
     * Sets custom animation duration in milliseconds.
     * Enter uses the configured value; exit uses half of it. Use -1 to restore the default
     * 300ms enter / 150ms exit timing.
     *
     * @param durationMs Animation duration in milliseconds
     * @throws IllegalArgumentException if duration is zero or less than -1
     */
    public void setAnimationDuration(int durationMs) {
        if (durationMs != -1 && durationMs <= 0) {
            throw new IllegalArgumentException("Animation duration must be -1 or positive");
        }
        this.customAnimationDuration = durationMs;
    }

    /**
     * Sets an action invoked once when the current show session is dismissed.
     *
     * @param action callback invoked when the popup is dismissed, or null to clear
     */
    public void setOnDismissAction(Runnable action) {
        onDismissAction = action;
    }

    /** Clears the action installed by {@link #setOnDismissAction(Runnable)}. */
    public void clearOnDismissAction() {
        onDismissAction = null;
    }

    /**
     * Compatibility alias for {@link #setOnDismissAction(Runnable)}.
     *
     * @deprecated Use {@link #setOnDismissAction(Runnable)} and
     *     {@link #clearOnDismissAction()} so a Java {@code null} call is not ambiguous with
     *     {@link android.app.Dialog#setOnDismissListener(android.content.DialogInterface.OnDismissListener)}.
     */
    @Deprecated
    public void setOnDismissListener(Runnable listener) {
        setOnDismissAction(listener);
    }

    @Override
    public void show() {
        boolean wasShowing = isShowing();
        removeLifecycleObserver();
        cancelCurrentAnimation();
        dismissRequested = false;
        super.show();
        if (!wasShowing) {
            showSessionActive = true;
        }

        registerLifecycleObserver();

        animateIn();
    }

    /**
     * Dismiss with exit animation.
     */
    public void dismissWithAnimation() {
        if (!showSessionActive || dismissRequested) {
            return;
        }
        dismissRequested = true;
        removeLifecycleObserver();
        animateOut(() -> {
            if (isShowing()) {
                dismiss();
            }
        });
    }

    @Override
    public void dismiss() {
        boolean shouldNotify = showSessionActive;
        showSessionActive = false;
        dismissRequested = false;
        removeLifecycleObserver();
        cancelCurrentAnimation();
        if (isShowing()) {
            super.dismiss();
        }
        if (shouldNotify && onDismissAction != null) {
            onDismissAction.run();
        }
    }

    private void registerLifecycleObserver() {
        Activity activity = resolveActivity(getContext());
        if (!(activity instanceof LifecycleOwner)) {
            return;
        }
        observedOwner = (LifecycleOwner) activity;
        lifecycleObserver = new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(LifecycleOwner owner) {
                dismiss();
            }
        };
        observedOwner.getLifecycle().addObserver(lifecycleObserver);
    }

    private void removeLifecycleObserver() {
        if (observedOwner != null && lifecycleObserver != null) {
            observedOwner.getLifecycle().removeObserver(lifecycleObserver);
        }
        observedOwner = null;
        lifecycleObserver = null;
    }

    private static Activity resolveActivity(Context context) {
        Set<Context> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Context current = context;
        while (current != null && visited.add(current)) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            if (!(current instanceof ContextWrapper)) {
                return null;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }
        return null;
    }

    private void animateIn() {
        contentContainer.setScaleX(PopupDimensions.SCALE_FROM);
        contentContainer.setScaleY(PopupDimensions.SCALE_FROM);
        contentContainer.setAlpha(0f);

        int duration = customAnimationDuration > 0 ? customAnimationDuration : PopupDimensions.ANIMATION_DURATION;

        currentAnimator = new AnimatorSet();
        AnimatorSet enterAnimator = currentAnimator;
        enterAnimator.playTogether(
                ObjectAnimator.ofFloat(contentContainer, "scaleX",
                        PopupDimensions.SCALE_FROM, PopupDimensions.SCALE_TO),
                ObjectAnimator.ofFloat(contentContainer, "scaleY",
                        PopupDimensions.SCALE_FROM, PopupDimensions.SCALE_TO),
                ObjectAnimator.ofFloat(contentContainer, "alpha", 0f, 1f));
        enterAnimator.setDuration(duration);
        enterAnimator.setInterpolator(new OvershootInterpolator(0.8f));
        enterAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (currentAnimator == animation) {
                    currentAnimator = null;
                }
            }
        });
        enterAnimator.start();
    }

    private void animateOut(Runnable onEnd) {
        int duration = customAnimationDuration > 0
            ? customAnimationDuration / 2
            : PopupDimensions.ANIMATION_DURATION / 2;

        cancelCurrentAnimation();
        currentAnimator = new AnimatorSet();
        AnimatorSet exitAnimator = currentAnimator;
        exitAnimator.playTogether(
                ObjectAnimator.ofFloat(contentContainer, "scaleX",
                        PopupDimensions.SCALE_TO, PopupDimensions.SCALE_FROM),
                ObjectAnimator.ofFloat(contentContainer, "scaleY",
                        PopupDimensions.SCALE_TO, PopupDimensions.SCALE_FROM),
                ObjectAnimator.ofFloat(contentContainer, "alpha", 1f, 0f));
        exitAnimator.setDuration(duration);
        exitAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (currentAnimator == animation) {
                    currentAnimator = null;
                }
                if (onEnd != null) {
                    onEnd.run();
                }
            }
        });
        exitAnimator.start();
    }

    private void cancelCurrentAnimation() {
        AnimatorSet animator = currentAnimator;
        currentAnimator = null;
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
        }
    }

    int getEnterAnimationDurationForTest() {
        return customAnimationDuration > 0 ? customAnimationDuration : PopupDimensions.ANIMATION_DURATION;
    }

    int getExitAnimationDurationForTest() {
        return getEnterAnimationDurationForTest() / 2;
    }

    LifecycleOwner getObservedOwnerForTest() {
        return observedOwner;
    }

    boolean hasCurrentAnimatorForTest() {
        return currentAnimator != null;
    }
}
