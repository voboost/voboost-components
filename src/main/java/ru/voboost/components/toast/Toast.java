package ru.voboost.components.toast;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import ru.voboost.components.font.Font;
import ru.voboost.components.theme.IThemable;
import ru.voboost.components.theme.Theme;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Toast component — notification message that appears at the top of the screen.
 *
 * <p>
 * Features:
 * <ul>
 *   <li>Slide-in animation from top with fade effect</li>
 *   <li>Auto-dismiss after configurable duration</li>
 *   <li>Optional close button</li>
 *   <li>Theme support (FREE_DARK, FREE_LIGHT, DREAMER_DARK, DREAMER_LIGHT)</li>
 * </ul>
 *
 * <p>
 * Usage:
 * <pre>
 * FrameLayout host = findViewById(R.id.overlay_host);
 * Toast toast = new Toast(host.getContext());
 * toast.setTheme(Theme.FREE_DARK);
 * toast.setContent("Settings saved");
 * toast.setDuration(ToastTheme.DURATION_SHORT);
 * host.addView(toast);
 * toast.show();
 * </pre>
 */
public class Toast extends View implements IThemable {

    // Theme
    private Theme currentTheme;

    // Content
    private String text = "";

    // State
    private volatile boolean showing = false;
    private boolean showCloseButton = false;
    private long duration = ToastAnimation.DURATION_SHORT;
    private final AtomicBoolean dismissInProgress = new AtomicBoolean(false);

    // Animation
    private AnimatorSet currentAnimator;
    private Handler autoDismissHandler;
    private Runnable autoDismissRunnable;
    private boolean animateDismissInTests;

    // Drawing
    private Paint backgroundPaint;
    private TextPaint textPaint;
    private Paint closeIconPaint;
    private RectF backgroundRect;

    // Callback
    private OnDismissListener onDismissListener;
    private OnDismissListener hostDismissObserver;
    private DefaultLifecycleObserver lifecycleObserver;
    private LifecycleOwner observedOwner;

    /**
     * Callback interface for toast dismissal events.
     */
    public interface OnDismissListener {
        void onDismiss();
    }

    public Toast(Context context) {
        super(context);
        init(context);
    }

    public Toast(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public Toast(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    public Toast(Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init(context);
    }

    private void init(Context context) {
        // Hardware acceleration for smooth animation
        setLayerType(LAYER_TYPE_HARDWARE, null);

        // Paints
        backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setTextSize(ToastDimensions.TEXT_SIZE);
        textPaint.setTextAlign(Paint.Align.CENTER);

        closeIconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        closeIconPaint.setStyle(Paint.Style.STROKE);
        closeIconPaint.setStrokeWidth(ToastDimensions.CLOSE_ICON_STROKE_WIDTH);
        closeIconPaint.setStrokeCap(Paint.Cap.ROUND);

        backgroundRect = new RectF();

        // Standalone instances are always drawable before explicit theme configuration.
        currentTheme = Theme.FREE_DARK;
        updateColors();

        // Handler for auto-dismiss
        autoDismissHandler = new Handler(Looper.getMainLooper());

        // Initially invisible
        setVisibility(View.GONE);
        setAlpha(0f);
    }

    // --- Theme ---

    @Override
    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        if (currentTheme == theme) {
            return;
        }
        this.currentTheme = theme;
        updateColors();
        invalidate();
    }

    public Theme getCurrentTheme() {
        return currentTheme;
    }

    @Override
    public void propagateTheme(Theme theme) {
        // Leaf component — no children
    }

    // --- Content ---

    /**
     * Sets the text content of the toast.
     *
     * @param text the message text (null will be converted to empty string)
     */
    public void setContent(String text) {
        String nextText = text != null ? text : "";
        if (this.text.equals(nextText)) {
            return;
        }
        this.text = nextText;
        // Update font: ASCII or Unicode
        textPaint.setTypeface(Font.getBold(getContext(), this.text));
        invalidate();
    }

    public String getContent() {
        return text;
    }

    // --- Settings ---

    /**
     * Sets the auto-dismiss duration in milliseconds.
     * Use 0 to disable auto-dismiss.
     *
     * @param millis duration in milliseconds (must be >= 0)
     * @throws IllegalArgumentException if duration is negative
     */
    public void setDuration(long millis) {
        if (millis < 0) {
            throw new IllegalArgumentException("Duration cannot be negative: " + millis);
        }
        if (duration == millis) {
            return;
        }
        this.duration = millis;
        if (showing && !dismissInProgress.get()) {
            scheduleAutoDismiss();
        }
    }

    public long getDuration() {
        return duration;
    }

    /**
     * Sets whether to show the close button.
     *
     * @param show true to show close button, false to hide
     */
    public void setShowCloseButton(boolean show) {
        if (showCloseButton == show) {
            return;
        }
        this.showCloseButton = show;
        invalidate();
    }

    public boolean isShowCloseButton() {
        return showCloseButton;
    }

    // --- Callback ---

    /**
     * Sets the listener to be called when the toast is dismissed.
     *
     * @param listener the dismiss listener
     */
    public void setOnDismissListener(OnDismissListener listener) {
        this.onDismissListener = listener;
    }

    /**
     * Returns the consumer dismiss listener, or null.
     *
     * @return the consumer dismiss listener, or null
     */
    public OnDismissListener getOnDismissListener() {
        return onDismissListener;
    }

    /**
     * Sets the internal host dismiss observer. This is a separate slot from the consumer
     * {@link #setOnDismissListener(OnDismissListener)} so a host (such as {@code Screen})
     * can observe dismissal for View removal and ownership cleanup without disturbing the
     * consumer callback. Both slots fire on dismissal.
     *
     * @param observer the host observer, or null to clear
     */
    public void setHostDismissObserver(@Nullable OnDismissListener observer) {
        this.hostDismissObserver = observer;
    }

    /**
     * Returns the internal host dismiss observer, or null.
     *
     * @return the host dismiss observer, or null
     */
    public OnDismissListener getHostDismissObserver() {
        return hostDismissObserver;
    }

    // --- State ---

    /**
     * Returns whether the toast is currently showing.
     *
     * @return true if showing, false otherwise
     */
    public boolean isShowing() {
        return showing;
    }

    // --- Show/Dismiss ---

    /**
     * Shows this already-hosted view with slide-in animation from top.
     * If already showing, this call is ignored.
     * Callers using the native API must add the Toast to a ViewGroup before calling this
     * method; the Compose wrapper provides that host automatically.
     */
    @MainThread
    public void show() {
        if (showing) {
            return; // already showing
        }
        showing = true;

        registerLifecycleObserver();

        // Cancel current animation if any
        cancelCurrentAnimation();

        // Make visible
        setVisibility(View.VISIBLE);

        // Start entrance animation:
        // translationY: -height → 0 (slide down from top)
        // alpha: 0 → 1 (fade in)
        ObjectAnimator slideIn = ObjectAnimator.ofFloat(this, "translationY",
                -ToastDimensions.HEIGHT, 0);
        slideIn.setDuration(ToastAnimation.SLIDE_DURATION);

        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(this, "alpha", 0f, 1f);
        fadeIn.setDuration(ToastAnimation.FADE_DURATION);

        currentAnimator = new AnimatorSet();
        AnimatorSet enterAnimator = currentAnimator;
        enterAnimator.playTogether(slideIn, fadeIn);
        enterAnimator.setInterpolator(new DecelerateInterpolator(ToastAnimation.DECELERATE_FACTOR));
        enterAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (currentAnimator == animation) {
                    currentAnimator = null;
                }
            }
        });
        enterAnimator.start();

        // Schedule auto-dismiss
        scheduleAutoDismiss();
    }

    /**
     * Dismisses the toast with slide-out animation to top.
     * If not showing, this call is ignored.
     */
    @MainThread
    public void dismiss() {
        if (!showing) {
            return; // already hidden
        }

        // Prevent multiple dismiss calls
        if (!dismissInProgress.compareAndSet(false, true)) {
            return; // dismiss already in progress
        }

        removeLifecycleObserver();

        // Cancel auto-dismiss
        autoDismissHandler.removeCallbacksAndMessages(null);
        autoDismissRunnable = null;

        // Cancel current animation if any
        cancelCurrentAnimation();

        // In Robolectric, animations don't work properly, so dismiss immediately
        if (isRobolectric() && !animateDismissInTests) {
            showing = false;
            dismissInProgress.set(false);
            setVisibility(View.GONE);
            dispatchDismiss();
            return;
        }

        // Start exit animation:
        // translationY: 0 → -height (slide up to top)
        // alpha: 1 → 0 (fade out)
        ObjectAnimator slideOut = ObjectAnimator.ofFloat(this, "translationY",
                0, -ToastDimensions.HEIGHT);
        slideOut.setDuration(ToastAnimation.SLIDE_DURATION);

        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(this, "alpha", 1f, 0f);
        fadeOut.setDuration(ToastAnimation.FADE_DURATION);

        currentAnimator = new AnimatorSet();
        currentAnimator.playTogether(slideOut, fadeOut);
        currentAnimator.setInterpolator(new DecelerateInterpolator(ToastAnimation.DECELERATE_FACTOR));
        currentAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (currentAnimator != animation) {
                    return;
                }
                currentAnimator = null;
                autoDismissHandler.removeCallbacksAndMessages(null);
                autoDismissRunnable = null;
                showing = false;
                dismissInProgress.set(false);
                setVisibility(View.GONE);
                dispatchDismiss();
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                if (currentAnimator == animation) {
                    currentAnimator = null;
                    dismissInProgress.set(false);
                }
            }
        });
        currentAnimator.start();
    }

    private void scheduleAutoDismiss() {
        autoDismissHandler.removeCallbacksAndMessages(null);
        autoDismissRunnable = null;
        if (duration > 0) {
            // Create new runnable
            autoDismissRunnable = () -> {
                autoDismissRunnable = null;
                dismiss();
            };
            autoDismissHandler.postDelayed(autoDismissRunnable, duration);
        }
    }

    private void cancelCurrentAnimation() {
        AnimatorSet animator = currentAnimator;
        currentAnimator = null;
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
        }
    }

    private boolean isRobolectric() {
        return "robolectric".equals(android.os.Build.FINGERPRINT);
    }

    private Activity findActivity() {
        Set<Context> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Context context = getContext();
        while (context != null && visited.add(context)) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            if (!(context instanceof ContextWrapper)) {
                return null;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    private void registerLifecycleObserver() {
        removeLifecycleObserver();
        Activity activity = findActivity();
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

    private void dispatchDismiss() {
        OnDismissListener host = hostDismissObserver;
        OnDismissListener consumer = onDismissListener;
        if (host != null) {
            host.onDismiss();
        }
        if (consumer != null) {
            consumer.onDismiss();
        }
    }

    // --- Drawing ---

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Fixed dimensions
        setMeasuredDimension(ToastDimensions.WIDTH, ToastDimensions.HEIGHT);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // 1. Background — rounded rectangle
        backgroundRect.set(0, 0, getWidth(), getHeight());
        canvas.drawRoundRect(backgroundRect,
                ToastDimensions.CORNER_RADIUS, ToastDimensions.CORNER_RADIUS,
                backgroundPaint);

        // 2. Close button (if enabled) — cross icon on the left
        if (showCloseButton) {
            drawCloseButton(canvas);
        }

        // 3. Text — centered
        drawText(canvas);
    }

    private void drawText(Canvas canvas) {
        if (TextUtils.isEmpty(text)) {
            return;
        }

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;

        // Vertical centering of text
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = centerY - (fm.ascent + fm.descent) / 2f;

        // If text is long — truncate with ellipsis
        float maxTextWidth = getWidth() - ToastDimensions.PADDING_HORIZONTAL * 2;
        if (showCloseButton) {
            // Account for close button space
            maxTextWidth -= (ToastDimensions.CLOSE_BUTTON_MARGIN + ToastDimensions.CLOSE_BUTTON_SIZE);
        }

        CharSequence ellipsized = TextUtils.ellipsize(
                text, textPaint, maxTextWidth, TextUtils.TruncateAt.END);

        canvas.drawText(ellipsized.toString(), centerX, textY, textPaint);
    }

    private void drawCloseButton(Canvas canvas) {
        // Button position — left side, vertically centered
        float cx = ToastDimensions.CLOSE_BUTTON_MARGIN + ToastDimensions.CLOSE_BUTTON_SIZE / 2f;
        float cy = getHeight() / 2f;
        float halfSize = ToastDimensions.CLOSE_ICON_SIZE / 2f;

        // Draw cross (×) with two lines
        canvas.drawLine(cx - halfSize, cy - halfSize,
                cx + halfSize, cy + halfSize, closeIconPaint);
        canvas.drawLine(cx + halfSize, cy - halfSize,
                cx - halfSize, cy + halfSize, closeIconPaint);
    }

    // --- Touch handling (for close button) ---

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!showCloseButton) {
            return super.onTouchEvent(event);
        }

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                // Check if touch is within close button bounds
                return isInCloseButtonBounds(event.getX(), event.getY());
            case MotionEvent.ACTION_UP:
                if (isInCloseButtonBounds(event.getX(), event.getY())) {
                    dismiss();
                    return true;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                // Touch canceled - no state to reset (button press handled by primitive)
                break;
        }
        return super.onTouchEvent(event);
    }

    private boolean isInCloseButtonBounds(float x, float y) {
        float buttonCenterX = ToastDimensions.CLOSE_BUTTON_MARGIN + ToastDimensions.CLOSE_BUTTON_SIZE / 2f;
        float buttonCenterY = getHeight() / 2f;
        float halfTouchArea = ToastDimensions.CLOSE_BUTTON_SIZE / 2f;

        return Math.abs(x - buttonCenterX) <= halfTouchArea
                && Math.abs(y - buttonCenterY) <= halfTouchArea;
    }

    // --- Color updates ---

    private void updateColors() {
        if (currentTheme == null) {
            // Return early if theme not set - use default colors
            backgroundPaint.setColor(ToastColorSchemes.get(Theme.FREE_DARK).background);
            textPaint.setColor(ToastColorSchemes.get(Theme.FREE_DARK).text);
            closeIconPaint.setColor(ToastColorSchemes.get(Theme.FREE_DARK).closeIcon);
            return;
        }
        ToastColors colors = ToastTheme.getColors(currentTheme);
        backgroundPaint.setColor(colors.background);
        textPaint.setColor(colors.text);
        closeIconPaint.setColor(colors.closeIcon);
    }

    // --- Resource cleanup ---

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();

        release();
    }

    void releaseFromCompose() {
        release();
    }

    private void release() {

        // Cancel any running animation
        cancelCurrentAnimation();

        // Remove all handler callbacks
        autoDismissHandler.removeCallbacksAndMessages(null);
        autoDismissRunnable = null;

        removeLifecycleObserver();

        showing = false;
        dismissInProgress.set(false);
        setVisibility(View.GONE);
        setAlpha(0f);
        setTranslationY(-ToastDimensions.HEIGHT);

        // Clear dismiss listener to prevent memory leak
        onDismissListener = null;
        hostDismissObserver = null;
    }

    LifecycleOwner getObservedOwnerForTest() {
        return observedOwner;
    }

    boolean hasPendingAutoDismissForTest() {
        return autoDismissRunnable != null;
    }

    boolean hasCurrentAnimatorForTest() {
        return currentAnimator != null;
    }

    void setAnimateDismissInTests(boolean animate) {
        animateDismissInTests = animate;
    }

    AnimatorSet getCurrentAnimatorForTest() {
        return currentAnimator;
    }

    // ============================================================
    // BUILDER API
    // ============================================================

    /**
     * Creates a new Builder for a Toast.
     *
     * @param context the Android context (required)
     * @param theme   the theme applied to the Toast (required)
     * @param text    the message text (required)
     * @return a new Builder instance
     */
    @NonNull
    public static Builder create(@NonNull Context context,
                                 @NonNull Theme theme,
                                 @NonNull String text) {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        if (text == null) {
            throw new IllegalArgumentException("Text cannot be null");
        }
        return new Builder(context, theme, text);
    }

    /**
     * Builder for creating configured Toast instances with a fluent API.
     *
     * <p>Default duration is {@link ToastAnimation#DURATION_SHORT} and the close button
     * defaults to false. {@code build()} returns a hidden, unattached Toast and never shows
     * it; the Builder may build multiple independent Toasts and retains its configuration
     * while it is retained. The consumer {@link OnDismissListener} installed via
     * {@link #onDismiss(OnDismissListener)} is preserved by the Screen host.
     */
    public static final class Builder {
        private final Context context;
        private final Theme theme;
        private final String text;
        private long duration = ToastAnimation.DURATION_SHORT;
        private boolean showCloseButton;
        private OnDismissListener onDismiss;

        private Builder(@NonNull Context context, @NonNull Theme theme, @NonNull String text) {
            this.context = context;
            this.theme = theme;
            this.text = text;
        }

        /**
         * Sets the auto-dismiss duration in milliseconds. Use {@code 0} to disable
         * auto-dismiss. Defaults to {@link ToastAnimation#DURATION_SHORT}.
         *
         * @param millis duration in milliseconds (must be >= 0)
         * @return this Builder
         * @throws IllegalArgumentException if millis is negative
         */
        @NonNull
        public Builder duration(long millis) {
            if (millis < 0) {
                throw new IllegalArgumentException("Duration cannot be negative: " + millis);
            }
            this.duration = millis;
            return this;
        }

        /**
         * Sets whether the close button is shown. Defaults to false.
         *
         * @param show true to show the close button
         * @return this Builder
         */
        @NonNull
        public Builder showCloseButton(boolean show) {
            this.showCloseButton = show;
            return this;
        }

        /**
         * Sets the consumer dismissal listener. This is the consumer callback preserved by
         * the Screen host; Screen installs its own internal observer separately.
         *
         * @param listener the dismiss listener, or null
         * @return this Builder
         */
        @NonNull
        public Builder onDismiss(@Nullable OnDismissListener listener) {
            this.onDismiss = listener;
            return this;
        }

        /**
         * Builds and returns a hidden, unattached Toast. Does not show it.
         *
         * @return a new Toast instance
         */
        @NonNull
        public Toast build() {
            Toast toast = new Toast(context);
            toast.setTheme(theme);
            toast.setContent(text);
            toast.setDuration(duration);
            toast.setShowCloseButton(showCloseButton);
            toast.setOnDismissListener(onDismiss);
            return toast;
        }
    }
}
