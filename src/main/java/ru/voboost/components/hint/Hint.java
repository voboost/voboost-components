package ru.voboost.components.hint;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ru.voboost.components.font.Font;
import ru.voboost.components.i18n.ILocalizable;
import ru.voboost.components.i18n.Language;
import ru.voboost.components.theme.IThemable;
import ru.voboost.components.theme.Theme;

/**
 * Hint component - renders a muted text block for descriptions and contextual help.
 *
 * <p>Theme-aware and localizable. Text size 24px matches description style
 * in Checkbox and Radio components. Use alongside buttons, checkboxes, and
 * other components to provide explanatory text.
 *
 * <pre>
 * Hint hint = new Hint(context);
 * hint.setTheme(Theme.FREE_DARK);
 * hint.setLanguage(Language.EN);
 * hint.setText(Map.of("en", "Stop all apps", "ru", "Ostanovit"));
 * section.addView(hint);
 * </pre>
 */
public class Hint extends View implements IThemable, ILocalizable {

    // State
    private Map<String, String> textMap = Collections.emptyMap();
    private Theme currentTheme;
    private Language currentLanguage;

    // Rendering
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String displayText = "";
    private List<String> wrappedLines = Collections.emptyList();
    private int computedHeight = 0;

    public Hint(Context context) {
        super(context);
        init();
    }

    public Hint(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public Hint(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        textPaint.setTextSize(HintTheme.TEXT_SIZE_PX);
        textPaint.setColor(HintTheme.getTextColor(null));
    }

    // ============================================================
    // Public API
    // ============================================================

    /**
     * Sets the localized text map. Key is language code ("en", "ru").
     *
     * The map is defensively copied in iteration order. Null or empty input clears all text and
     * cached line layout.
     *
     * @param textMap localized text entries, or null to clear
     */
    public void setText(Map<String, String> textMap) {
        this.textMap = textMap == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(textMap));
        resolveText();
        invalidate();
        requestLayout();
    }

    // ============================================================
    // IThemable
    // ============================================================

    @Override
    public void setTheme(Theme theme) {
        this.currentTheme = theme;
        textPaint.setColor(HintTheme.getTextColor(theme));
        invalidate();
    }

    @Override
    public Theme getCurrentTheme() {
        return currentTheme;
    }

    @Override
    public void propagateTheme(Theme theme) {
        setTheme(theme);
    }

    // ============================================================
    // ILocalizable
    // ============================================================

    /** Sets the requested language and recomputes text; null is rejected. */
    @Override
    public void setLanguage(Language language) {
        if (language == null) {
            throw new IllegalArgumentException("Language cannot be null");
        }
        this.currentLanguage = language;
        resolveText();
        invalidate();
        requestLayout();
    }

    @Override
    public Language getCurrentLanguage() {
        return currentLanguage;
    }

    @Override
    public void propagateLanguage(Language language) {
        setLanguage(language);
    }

    // ============================================================
    // Internal
    // ============================================================

    private void resolveText() {
        if (textMap == null || textMap.isEmpty()) {
            displayText = "";
            wrappedLines = Collections.emptyList();
            return;
        }
        String langCode = currentLanguage != null ? currentLanguage.getCode() : null;
        displayText = langCode != null ? textMap.get(langCode) : null;
        if (displayText == null) {
            displayText = firstNonNull(textMap);
        }
        if (displayText == null) {
            displayText = "";
        }
        wrappedLines = Collections.emptyList();
        textPaint.setTypeface(Font.getRegular(getContext()));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0) {
            width = 1920;
        }

        if (displayText.isEmpty()) {
            wrappedLines = Collections.emptyList();
            computedHeight = 0;
        } else {
            float textWidth = width - getPaddingLeft() - getPaddingRight();
            if (textWidth < 0) {
                textWidth = width;
            }
            wrappedLines = wrapLines(displayText, textWidth);

            float lineHeight = HintTheme.TEXT_SIZE_PX * 1.3f;
            computedHeight = HintTheme.PADDING_TOP_PX
                    + (int) (wrappedLines.size() * lineHeight)
                    + HintTheme.PADDING_BOTTOM_PX;
        }

        setMeasuredDimension(width, computedHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (displayText.isEmpty()) {
            return;
        }

        float x = getPaddingLeft();
        float y = getFirstBaseline();

        float lineHeight = HintTheme.TEXT_SIZE_PX * 1.3f;

        for (String line : wrappedLines) {
            if (y >= getHeight()) {
                break;
            }
            canvas.drawText(line, x, y, textPaint);
            y += lineHeight;
        }
    }

    private List<String> wrapLines(String text, float maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] paragraphs = text.split("\\n", -1);
        for (String paragraph : paragraphs) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            String remaining = paragraph;
            while (!remaining.isEmpty()) {
                int breakIndex = maxWidth > 0
                        ? textPaint.breakText(remaining, true, maxWidth, null)
                        : remaining.length();
                if (breakIndex <= 0) {
                    breakIndex = 1;
                }
                if (breakIndex >= remaining.length()) {
                    lines.add(remaining);
                    break;
                }
                int lastSpace = remaining.lastIndexOf(' ', breakIndex - 1);
                if (lastSpace > 0) {
                    lines.add(remaining.substring(0, lastSpace));
                    remaining = trimLeadingWhitespace(remaining.substring(lastSpace + 1));
                } else {
                    lines.add(remaining.substring(0, breakIndex));
                    remaining = remaining.substring(breakIndex);
                }
            }
        }
        return Collections.unmodifiableList(lines);
    }

    private static String trimLeadingWhitespace(String value) {
        int index = 0;
        while (index < value.length() && Character.isWhitespace(value.charAt(index))) {
            index++;
        }
        return value.substring(index);
    }

    private static String firstNonNull(Map<String, String> values) {
        for (String value : values.values()) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    String getDisplayTextForTest() {
        return displayText;
    }

    List<String> getWrappedLinesForTest() {
        return wrappedLines;
    }

    float getFirstBaselineForTest() {
        return getFirstBaseline();
    }

    private static float getFirstBaseline() {
        return HintTheme.PADDING_TOP_PX + HintTheme.TEXT_SIZE_PX;
    }
}
