package ru.voboost.components.text;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.widget.TextView;
import androidx.annotation.Nullable;

import ru.voboost.components.font.Font;
import ru.voboost.components.i18n.ILocalizable;
import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.IThemable;
import ru.voboost.components.theme.Theme;

/**
 * Text component — simple themed text rendering with localization.
 *
 * <p>
 * Extends the platform TextView, integrating Voboost theme, language, and
 * role-driven sizing. On the target API levels (28-30) the platform TextView
 * already provides native autosizing, tinting and custom fonts, so no AppCompat
 * backport is needed.
 */
public class Text extends TextView implements IThemable, ILocalizable {

    private Map<Language, String> localizedText;
    private TextRole role = TextRole.CONTROL;
    private Theme theme;
    private Language language;
    private boolean isInitializing = true;
    private boolean applyingLocalizedText;

    public Text(Context context) {
        super(context);
        init();
    }

    public Text(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public Text(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        isInitializing = false;
        applyRole();
    }

    /**
     * Sets localized text.
     *
     * The map is defensively copied in iteration order. Missing languages use the first value;
     * null or empty input clears the rendered text. A later plain-text setter exits localized mode.
     *
     * @param localizedText map of Language to text string, or null to clear
     */
    public void setText(Map<Language, String> localizedText) {
        this.localizedText = localizedText == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(localizedText));
        updateCurrentText();
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        if (!isInitializing && !applyingLocalizedText) {
            localizedText = null;
        }
        super.setText(text, type);
        if (!isInitializing) {
            updateTypeface();
        }
    }

    public void setRole(TextRole role) {
        if (role == null) {
            throw new IllegalArgumentException("Role cannot be null");
        }
        this.role = role;
        applyRole();
        applyTheme();
    }

    public TextRole getRole() {
        return role;
    }

    @Override
    public void setTheme(Theme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme cannot be null");
        }
        this.theme = theme;
        applyTheme();
    }

    public Theme getTheme() {
        return theme;
    }

    @Override
    public Theme getCurrentTheme() {
        return theme;
    }

    @Override
    public void propagateTheme(Theme theme) {
        // Leaf component, no children
    }

    @Override
    public void setLanguage(Language language) {
        if (language == null) {
            throw new IllegalArgumentException("Language cannot be null");
        }
        this.language = language;
        updateCurrentText();
    }

    public Language getLanguage() {
        return language;
    }

    @Override
    public Language getCurrentLanguage() {
        return language;
    }

    @Override
    public void propagateLanguage(Language language) {
        // Leaf component, no children
    }

    private void applyRole() {
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, role.getSizePx());
        updateTypeface();
    }

    private void updateTypeface() {
        if (role == null)
            return;
        Typeface customTypeface;
        if (role.getWeight() >= 600) {
            String currentText = getText() != null ? getText().toString() : "";
            customTypeface = Font.getBold(getContext(), currentText);
        } else {
            customTypeface = Font.getRegular(getContext());
        }
        setTypeface(customTypeface);
    }

    private void applyTheme() {
        if (theme != null && role != null) {
            int color = TextTheme.getColor(role, theme);
            setTextColor(color);
        }
    }

    private void updateCurrentText() {
        if (localizedText == null) {
            return;
        }
        String resolved = "";
        if (!localizedText.isEmpty()) {
            String candidate = language != null ? localizedText.get(language) : null;
            if (candidate == null) {
                candidate = firstNonNull(localizedText);
            }
            resolved = candidate != null ? candidate : "";
        }
        applyingLocalizedText = true;
        try {
            super.setText(resolved, BufferType.NORMAL);
            updateTypeface();
        } finally {
            applyingLocalizedText = false;
        }
    }

    @Nullable
    private static String firstNonNull(Map<Language, String> values) {
        for (String value : values.values()) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}
