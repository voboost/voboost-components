package ru.voboost.components.dialog;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

import ru.voboost.components.button.Button;
import ru.voboost.components.button.ButtonStyle;
import ru.voboost.components.font.Font;
import ru.voboost.components.popup.Popup;
import ru.voboost.components.theme.Theme;

/**
 * Dialog component — uses Popup as container, adds title, message, and buttons.
 *
 * <p>
 * Provides a standard confirmation dialog with customizable title,
 * message, and up to 2 action buttons (confirm + cancel).
 * Uses the Popup component for overlay and animations.
 */
public class Dialog {
    private final Popup popup;
    private final Context context;
    private Theme currentTheme = null;
    private DialogColors colors = DialogTheme.getColors(Theme.FREE_DARK);

    private String title;
    private String message;
    private String confirmText;
    private String cancelText;
    private Runnable onConfirm;
    private Runnable onCancel;
    private Runnable onDismiss;
    private Button confirmButtonView;
    private Button cancelButtonView;
    private ButtonStyle confirmButtonStyle = ButtonStyle.PRIMARY;
    private ButtonStyle cancelButtonStyle = ButtonStyle.SECONDARY;

    // Performance optimization: avoid rebuilding UI on every show()
    private boolean contentBuilt = false;

    public Dialog(Context context) {
        this.context = context;
        this.popup = new Popup(context);
        this.popup.setOnDismissAction(() -> {
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
    }

    // --- Public API ---

    @MainThread
    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        if (currentTheme == theme) {
            return;
        }
        this.currentTheme = theme;
        this.colors = DialogTheme.getColors(theme);
        this.popup.setTheme(theme);
        refreshVisibleContent();
    }

    @MainThread
    public Theme getCurrentTheme() {
        return currentTheme;
    }

    @MainThread
    public void setTitle(String title) {
        if (Objects.equals(this.title, title)) {
            return;
        }
        this.title = title;
        contentChanged();
    }

    public String getTitle() {
        return title;
    }

    @MainThread
    public void setMessage(String message) {
        if (Objects.equals(this.message, message)) {
            return;
        }
        this.message = message;
        contentChanged();
    }

    public String getMessage() {
        return message;
    }

    @MainThread
    public void setConfirmButton(String text, Runnable action) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Confirm button text cannot be null or empty");
        }
        if (Objects.equals(confirmText, text) && onConfirm == action) {
            return;
        }
        this.confirmText = text;
        this.onConfirm = action;
        contentChanged();
    }

    @MainThread
    public void setCancelButton(String text, Runnable action) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Cancel button text cannot be null or empty");
        }
        if (Objects.equals(cancelText, text) && onCancel == action) {
            return;
        }
        this.cancelText = text;
        this.onCancel = action;
        contentChanged();
    }

    /** Removes the confirm button and releases its callback. */
    @MainThread
    public void clearConfirmButton() {
        if (confirmText == null && onConfirm == null) {
            return;
        }
        confirmText = null;
        onConfirm = null;
        contentChanged();
    }

    /** Removes the cancel button and releases its callback. */
    @MainThread
    public void clearCancelButton() {
        if (cancelText == null && onCancel == null) {
            return;
        }
        cancelText = null;
        onCancel = null;
        contentChanged();
    }

    @MainThread
    public void setOnDismissListener(Runnable onDismiss) {
        this.onDismiss = onDismiss;
    }

    /**
     * Invalidates cached content. An open Dialog is rebuilt immediately by public setters;
     * this method is retained for callers that explicitly need the next show to rebuild.
     */
    public void rebuildContent() {
        contentBuilt = false;
    }

    /**
     * Resets the content build flag. Call this when any content property changes.
     * Content will be rebuilt on the next show() call.
     */
    private void resetContentBuild() {
        contentBuilt = false;
    }

    private void contentChanged() {
        resetContentBuild();
        refreshVisibleContent();
    }

    private void refreshVisibleContent() {
        if (popup.isShowing() && currentTheme != null) {
            buildContent();
            contentBuilt = true;
        }
    }

    /**
     * Sets the style for the confirm button.
     *
     * @param style Button style (PRIMARY or SECONDARY)
     */
    @MainThread
    public void setConfirmButtonStyle(ButtonStyle style) {
        if (style == null) {
            throw new IllegalArgumentException("Confirm button style cannot be null");
        }
        if (confirmButtonStyle == style) {
            return;
        }
        this.confirmButtonStyle = style;
        contentChanged();
    }

    /**
     * Sets the style for the cancel button.
     *
     * @param style Button style (PRIMARY or SECONDARY)
     */
    @MainThread
    public void setCancelButtonStyle(ButtonStyle style) {
        if (style == null) {
            throw new IllegalArgumentException("Cancel button style cannot be null");
        }
        if (cancelButtonStyle == style) {
            return;
        }
        this.cancelButtonStyle = style;
        contentChanged();
    }

    /**
     * Shows the dialog.
     *
     * <p>Content is cached while closed. Public setters rebuild an open Dialog immediately
     * and invalidate a closed Dialog for the next show. Manual rebuildContent() is available
     * but not normally required.
     *
     * @throws IllegalStateException if theme is not set
     */
    @MainThread
    public void show() {
        if (currentTheme == null) {
            throw new IllegalStateException("Theme must be set before show()");
        }

        // Only build content once for performance
        if (!contentBuilt) {
            buildContent();
            contentBuilt = true;
        }

        popup.show();
    }

    @MainThread
    public void dismiss() {
        popup.dismissWithAnimation();
    }

    @MainThread
    public boolean isShowing() {
        return popup.isShowing();
    }

    void dispose() {
        onConfirm = null;
        onCancel = null;
        onDismiss = null;
        clearButtonViewListeners();
        popup.clearOnDismissAction();
        popup.dismiss();
    }

    Popup getPopupForTest() {
        return popup;
    }

    // --- Content building ---

    private void buildContent() {
        clearButtonViewListeners();
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        // Title
        if (title != null && !title.isEmpty()) {
            TextView titleView = new TextView(context);
            titleView.setText(title);
            titleView.setTextSize(0, DialogDimensions.TITLE_TEXT_SIZE_PX);
            titleView.setTypeface(Font.getBold(context, title));
            titleView.setGravity(Gravity.CENTER);
            titleView.setTextColor(colors.titleText);

            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            titleParams.bottomMargin = (int) DialogDimensions.TITLE_BOTTOM_MARGIN_PX;
            titleView.setLayoutParams(titleParams);
            layout.addView(titleView);
        }

        // Message
        if (message != null && !message.isEmpty()) {
            TextView messageView = new TextView(context);
            messageView.setText(message);
            messageView.setTextSize(0, DialogDimensions.MESSAGE_TEXT_SIZE_PX);
            messageView.setTypeface(Font.getRegular(context));
            messageView.setGravity(Gravity.CENTER);
            messageView.setTextColor(colors.messageText);

            LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            messageParams.bottomMargin = (int) DialogDimensions.MESSAGE_BOTTOM_MARGIN_PX;
            messageView.setLayoutParams(messageParams);
            layout.addView(messageView);
        }

        // Buttons container (horizontal)
        if (cancelText != null || confirmText != null) {
            LinearLayout buttonContainer = new LinearLayout(context);
            buttonContainer.setOrientation(LinearLayout.HORIZONTAL);
            buttonContainer.setGravity(Gravity.CENTER);

            // Cancel button (SECONDARY, left)
            if (cancelText != null) {
                cancelButtonView = new Button(context);
                cancelButtonView.setTheme(currentTheme);
                cancelButtonView.setStyle(cancelButtonStyle);
                cancelButtonView.setText(cancelText);
                cancelButtonView.setOnClickListener(v -> {
                    if (onCancel != null) {
                        onCancel.run();
                    }
                    dismiss();
                });

                LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(
                        0, (int) DialogDimensions.BUTTON_HEIGHT_PX, 1f);
                if (confirmText != null) {
                    cancelParams.rightMargin = (int) (DialogDimensions.BUTTON_GAP_PX / 2);
                }
                cancelButtonView.setLayoutParams(cancelParams);
                buttonContainer.addView(cancelButtonView);
            }

            // Confirm button (PRIMARY, right)
            if (confirmText != null) {
                confirmButtonView = new Button(context);
                confirmButtonView.setTheme(currentTheme);
                confirmButtonView.setStyle(confirmButtonStyle);
                confirmButtonView.setText(confirmText);
                confirmButtonView.setOnClickListener(v -> {
                    if (onConfirm != null) {
                        onConfirm.run();
                    }
                    dismiss();
                });

                LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(
                        0, (int) DialogDimensions.BUTTON_HEIGHT_PX, 1f);
                if (cancelText != null) {
                    confirmParams.leftMargin = (int) (DialogDimensions.BUTTON_GAP_PX / 2);
                }
                confirmButtonView.setLayoutParams(confirmParams);
                buttonContainer.addView(confirmButtonView);
            }

            layout.addView(buttonContainer);
        }

        popup.setPopupContentView(layout);
    }

    private void clearButtonViewListeners() {
        if (confirmButtonView != null) {
            confirmButtonView.setOnClickListener(null);
            confirmButtonView = null;
        }
        if (cancelButtonView != null) {
            cancelButtonView.setOnClickListener(null);
            cancelButtonView = null;
        }
    }

    // ============================================================
    // BUILDER API
    // ============================================================

    /**
     * Creates a new Builder for a Dialog.
     *
     * @param context the Android context (required)
     * @param theme   the theme applied to the Dialog (required)
     * @return a new Builder instance
     */
    @NonNull
    public static Builder create(@NonNull Context context, @NonNull Theme theme) {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        return new Builder(context, theme);
    }

    /**
     * Builder for creating configured Dialog instances with a fluent API.
     *
     * <p>A button is absent until its {@code confirmButton}/{@code cancelButton} method is
     * called. Confirm defaults to {@link ButtonStyle#PRIMARY} and cancel to
     * {@link ButtonStyle#SECONDARY}. {@code build()} creates a configured Dialog but never
     * calls {@code show()}; the Builder may build multiple independent Dialogs and retains
     * its configured callbacks while it is retained.
     */
    public static final class Builder {
        private final Context context;
        private final Theme theme;
        private String title;
        private String message;
        private String confirmText;
        private Runnable onConfirm;
        private String cancelText;
        private Runnable onCancel;
        private ButtonStyle confirmButtonStyle = ButtonStyle.PRIMARY;
        private ButtonStyle cancelButtonStyle = ButtonStyle.SECONDARY;
        private boolean confirmConfigured;
        private boolean cancelConfigured;
        private Runnable onDismiss;

        private Builder(@NonNull Context context, @NonNull Theme theme) {
            this.context = context;
            this.theme = theme;
        }

        /**
         * Sets the dialog title. Pass null for no title.
         *
         * @param title the title, or null
         * @return this Builder
         */
        @NonNull
        public Builder title(@Nullable String title) {
            this.title = title;
            return this;
        }

        /**
         * Sets the dialog message. Pass null for no message.
         *
         * @param message the message, or null
         * @return this Builder
         */
        @NonNull
        public Builder message(@Nullable String message) {
            this.message = message;
            return this;
        }

        /**
         * Configures the confirm button with text and an optional click action. Until this is
         * called the built Dialog has no confirm button.
         *
         * @param text      non-null, non-empty button text
         * @param onConfirm optional click callback, or null
         * @return this Builder
         */
        @NonNull
        public Builder confirmButton(@NonNull String text, @Nullable Runnable onConfirm) {
            if (text == null) {
                throw new IllegalArgumentException("Confirm button text cannot be null");
            }
            this.confirmText = text;
            this.onConfirm = onConfirm;
            this.confirmConfigured = true;
            return this;
        }

        /**
         * Configures the cancel button with text and an optional click action. Until this is
         * called the built Dialog has no cancel button.
         *
         * @param text      non-null, non-empty button text
         * @param onCancel  optional click callback, or null
         * @return this Builder
         */
        @NonNull
        public Builder cancelButton(@NonNull String text, @Nullable Runnable onCancel) {
            if (text == null) {
                throw new IllegalArgumentException("Cancel button text cannot be null");
            }
            this.cancelText = text;
            this.onCancel = onCancel;
            this.cancelConfigured = true;
            return this;
        }

        /**
         * Sets the confirm button style. Confirm defaults to {@link ButtonStyle#PRIMARY}.
         *
         * @param style the style (required)
         * @return this Builder
         */
        @NonNull
        public Builder confirmButtonStyle(@NonNull ButtonStyle style) {
            if (style == null) {
                throw new IllegalArgumentException("Confirm button style cannot be null");
            }
            this.confirmButtonStyle = style;
            return this;
        }

        /**
         * Sets the cancel button style. Cancel defaults to {@link ButtonStyle#SECONDARY}.
         *
         * @param style the style (required)
         * @return this Builder
         */
        @NonNull
        public Builder cancelButtonStyle(@NonNull ButtonStyle style) {
            if (style == null) {
                throw new IllegalArgumentException("Cancel button style cannot be null");
            }
            this.cancelButtonStyle = style;
            return this;
        }

        /**
         * Sets the dismiss listener.
         *
         * @param onDismiss the dismiss listener, or null
         * @return this Builder
         */
        @NonNull
        public Builder onDismiss(@Nullable Runnable onDismiss) {
            this.onDismiss = onDismiss;
            return this;
        }

        /**
         * Builds and returns a configured Dialog. Does not call {@code show()}.
         *
         * @return a new Dialog instance
         */
        @NonNull
        public Dialog build() {
            Dialog dialog = new Dialog(context);
            dialog.setTheme(theme);
            dialog.setTitle(title);
            dialog.setMessage(message);
            dialog.setConfirmButtonStyle(confirmButtonStyle);
            dialog.setCancelButtonStyle(cancelButtonStyle);
            if (confirmConfigured) {
                dialog.setConfirmButton(confirmText, onConfirm);
            }
            if (cancelConfigured) {
                dialog.setCancelButton(cancelText, onCancel);
            }
            if (onDismiss != null) {
                dialog.setOnDismissListener(onDismiss);
            }
            return dialog;
        }
    }
}
