package ru.voboost.components.panel;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

import ru.voboost.components.i18n.ILocalizable;
import ru.voboost.components.i18n.Language;
import ru.voboost.components.section.Section;
import ru.voboost.components.theme.IThemable;
import ru.voboost.components.theme.Theme;

/** Vertical LinearLayout container for Section views. Scrolling is provided by surrounding ScreenView. */
public class Panel extends LinearLayout implements IThemable, ILocalizable {

    private Theme currentTheme;
    private Language currentLanguage;
    private Bitmap image;
    private boolean compact = false;

    /** Returns the compact panel background image, or null. */
    public Bitmap getImage() {
        return image;
    }

    /** Sets the compact panel background image drawn behind transparent gaps between sections. */
    public void setImage(Bitmap image) {
        this.image = image;
    }

    /** Returns the width (px) of the compact panel background image. */
    public int getImageWidth() {
        return PanelTheme.IMAGE_WIDTH;
    }

    /** Returns the right margin (px) of the compact panel background image. Negative = extends beyond edge. */
    public int getImageMarginRight() {
        return PanelTheme.IMAGE_MARGIN_RIGHT;
    }

    /** Returns whether this panel is in compact mode. */
    public boolean isCompact() {
        return compact;
    }

    /**
     * Enables/disables compact mode. In compact mode the Panel applies a top padding of
     * {@link PanelTheme#COMPACT_TOP_MARGIN}, so the wrapper above can reveal
     * the screen background image behind the gap.
     */
    public void setCompact(boolean compact) {
        this.compact = compact;
        setPadding(0, compact ? PanelTheme.COMPACT_TOP_MARGIN : 0, 0, PanelTheme.PADDING_BOTTOM);
    }

    public Panel(Context context) {
        super(context);
        init();
    }

    public Panel(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public Panel(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setPadding(0, 0, 0, PanelTheme.PADDING_BOTTOM);
    }

    @Override
    public void addView(View child, int index, ViewGroup.LayoutParams params) {
        super.addView(child, index, params);
        updateChildMargins();
    }

    @Override
    public void onViewAdded(View child) {
        super.onViewAdded(child);
        applyCurrentState(child);
    }

    @Override
    public void removeView(View view) {
        super.removeView(view);
        updateChildMargins();
    }

    @Override
    public void removeViewAt(int index) {
        super.removeViewAt(index);
        updateChildMargins();
    }

    @Override
    public void removeAllViews() {
        super.removeAllViews();
    }

    /** Updates includeBottomMargin flag on Section children: only the last Section omits it. */
    private void updateChildMargins() {
        int lastSectionIndex = -1;
        for (int i = getChildCount() - 1; i >= 0; i--) {
            if (getChildAt(i) instanceof Section) {
                lastSectionIndex = i;
                break;
            }
        }
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof Section) {
                ((Section) child).setIncludeBottomMargin(i != lastSectionIndex);
            }
        }
    }

    @Override
    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        this.currentTheme = theme;
        propagateTheme(theme);
    }

    public Theme getCurrentTheme() {
        return currentTheme;
    }

    @Override
    public void setLanguage(Language language) {
        if (language == null) {
            throw new IllegalArgumentException("Language cannot be null");
        }
        this.currentLanguage = language;
        propagateLanguage(language);
    }

    public Language getCurrentLanguage() {
        return currentLanguage;
    }

    @Override
    public void propagateTheme(Theme theme) {
        if (theme == null) {
            return;
        }
        for (View child : getChildrenSnapshot()) {
            if (child.getParent() == this && child instanceof IThemable) {
                ((IThemable) child).setTheme(theme);
            }
        }
    }

    @Override
    public void propagateLanguage(Language language) {
        if (language == null) {
            return;
        }
        for (View child : getChildrenSnapshot()) {
            if (child.getParent() == this && child instanceof ILocalizable) {
                ((ILocalizable) child).setLanguage(language);
            }
        }
    }

    private void applyCurrentState(View child) {
        // Apply parent state only where the child has no explicit state yet.
        // A child added via addSection/typed adder with an explicit theme/language
        // must keep it; the parent only fills in state that was never set.
        if (child.getParent() == this && currentTheme != null && child instanceof IThemable
                && ((IThemable) child).getCurrentTheme() == null) {
            ((IThemable) child).setTheme(currentTheme);
        }
        if (child.getParent() == this && currentLanguage != null && child instanceof ILocalizable
                && ((ILocalizable) child).getCurrentLanguage() == null) {
            ((ILocalizable) child).setLanguage(currentLanguage);
        }
    }

    private List<View> getChildrenSnapshot() {
        List<View> children = new ArrayList<>(getChildCount());
        for (int i = 0; i < getChildCount(); i++) {
            children.add(getChildAt(i));
        }
        return children;
    }

    // ============================================================
    // BUILDER API
    // ============================================================

    /**
     * Creates a new Builder for a Panel.
     *
     * @param context  the Android context (required)
     * @param theme    the theme applied to the Panel and inherited by Sections (required)
     * @param language the language applied to the Panel and inherited by Sections (required)
     * @return a new Builder instance
     */
    @NonNull
    public static Builder create(@NonNull Context context,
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
     * Builder for creating a Panel with a fluent API.
     *
     * <p>The Builder is single-use: a second {@link #build()} throws
     * {@link IllegalStateException}. On a successful build it takes ownership of the supplied
     * Section Views, applies the inherited theme/language and bottom-margin propagation, and
     * returns a Panel that is not attached to any external parent.
     */
    public static final class Builder {
        private final Context context;
        private final Theme theme;
        private final Language language;
        private final List<Section> sections = new ArrayList<>();
        private boolean compact;
        private Bitmap image;
        private boolean imageSet;
        private boolean built;

        private Builder(@NonNull Context context, @NonNull Theme theme,
                        @NonNull Language language) {
            this.context = context;
            this.theme = theme;
            this.language = language;
        }

        /**
         * Enables or disables compact mode on the built Panel.
         *
         * @param compact true for compact mode
         * @return this Builder
         */
        @NonNull
        public Builder compact(boolean compact) {
            this.compact = compact;
            return this;
        }

        /**
         * Sets the compact panel background image. Pass null to clear it.
         *
         * @param image the background bitmap, or null
         * @return this Builder
         */
        @NonNull
        public Builder image(@Nullable Bitmap image) {
            this.image = image;
            this.imageSet = true;
            return this;
        }

        /**
         * Appends a Section to the built Panel in call order.
         *
         * @param section the Section to add (required)
         * @return this Builder
         */
        @NonNull
        public Builder addSection(@NonNull Section section) {
            if (section == null) {
                throw new IllegalArgumentException("Section cannot be null");
            }
            this.sections.add(section);
            return this;
        }

        /**
         * Replaces the Builder-owned Section snapshot with a snapshot of the supplied list,
         * preserving iteration order.
         *
         * @param sections the Sections to set (required, elements required)
         * @return this Builder
         */
        @NonNull
        public Builder sections(@NonNull List<Section> sections) {
            if (sections == null) {
                throw new IllegalArgumentException("Sections list cannot be null");
            }
            List<Section> snapshot = new ArrayList<>(sections.size());
            for (Section section : sections) {
                if (section == null) {
                    throw new IllegalArgumentException("Sections list cannot contain null elements");
                }
                snapshot.add(section);
            }
            this.sections.clear();
            this.sections.addAll(snapshot);
            return this;
        }

        /**
         * Builds and returns a configured, unattached Panel.
         *
         * @return a new Panel instance
         * @throws IllegalStateException    if build() was already called on this Builder
         * @throws IllegalArgumentException if any Section is a duplicate by identity or has a
         *                                  foreign parent
         */
        @NonNull
        public Panel build() {
            if (built) {
                throw new IllegalStateException("Panel.Builder is single-use");
            }
            // Validate everything BEFORE mutating anything.
            IdentityHashMap<Section, Boolean> identities = new IdentityHashMap<>();
            for (Section section : sections) {
                // addSection/sections already reject null, but validate defensively.
                if (section == null) {
                    throw new IllegalArgumentException("Section cannot be null");
                }
                if (identities.put(section, Boolean.TRUE) != null) {
                    throw new IllegalArgumentException(
                            "Sections cannot contain the same instance more than once");
                }
                if (section.getParent() != null) {
                    throw new IllegalArgumentException("Section already has a foreign parent");
                }
            }

            // Mark single-use before any mutation so a reentrant build() cannot double-attach.
            built = true;

            Panel panel = new Panel(context);
            // Configuration order: theme/language, then compact/image, then child attachment.
            panel.setTheme(theme);
            panel.setLanguage(language);
            if (compact) {
                panel.setCompact(true);
            }
            if (imageSet) {
                panel.setImage(image);
            }
            for (Section section : sections) {
                panel.addView(section);
            }
            return panel;
        }
    }
}
