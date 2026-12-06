package ru.voboost.components.checkbox;

import static org.junit.Assert.*;

import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import ru.voboost.components.i18n.Language;

/** Host accessibility semantics; pixel and emulator acceptance are separate gates. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {28, 33})
public class CheckboxAccessibilityTestUnit {
    private Checkbox checkbox;

    @Before
    public void setUp() {
        checkbox = new Checkbox(RuntimeEnvironment.getApplication());
        checkbox.setLabel(Map.of("en", "English keyboard", "ru", "Keyboard RU"));
    }

    private AccessibilityNodeInfo observe() {
        AccessibilityNodeInfo node = AccessibilityNodeInfo.obtain();
        checkbox.onInitializeAccessibilityNodeInfo(node);
        return node;
    }

    @Test
    public void currentStateAndLocalizedLabelAreObservableWithoutMutation() {
        int[] calls = {0};
        checkbox.setOnCheckedChangeListener(value -> calls[0]++);
        AccessibilityNodeInfo initial = observe();
        assertTrue(initial.isCheckable());
        assertFalse(initial.isChecked());
        assertTrue(initial.isEnabled());
        assertEquals("English keyboard", initial.getText());
        assertEquals("android.widget.CheckBox", initial.getClassName());
        initial.recycle();
        checkbox.setChecked(true);
        assertTrue(observe().isChecked());
        checkbox.setCheckedAnimated(false);
        assertFalse(observe().isChecked());
        checkbox.setLanguage(Language.RU);
        assertEquals("Keyboard RU", observe().getText());
        checkbox.setEnabled(false);
        assertFalse(observe().isEnabled());
        assertEquals(0, calls[0]);
    }

    @Test
    public void oneAccessibleToggleUsesExistingClickAndCallbackOnce() {
        int[] calls = {0};
        checkbox.setOnCheckedChangeListener(value -> calls[0]++);
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_YES, checkbox.getImportantForAccessibility());
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, checkbox.getChildAt(0).getImportantForAccessibility());
        android.view.ViewGroup text = (android.view.ViewGroup) checkbox.getChildAt(1);
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, text.getChildAt(0).getImportantForAccessibility());
        assertTrue(checkbox.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null));
        assertTrue(checkbox.isChecked());
        assertTrue(observe().isChecked());
        assertEquals(1, calls[0]);
        assertTrue(checkbox.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null));
        assertFalse(checkbox.isChecked());
        assertEquals(2, calls[0]);
    }

    @Test
    public void disabledAccessibilityClickDoesNotToggleOrCallBack() {
        int[] calls = {0};
        checkbox.setOnCheckedChangeListener(value -> calls[0]++);
        checkbox.setChecked(true);
        checkbox.setEnabled(false);
        checkbox.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null);
        assertTrue(checkbox.isChecked());
        assertFalse(observe().isEnabled());
        assertEquals(0, calls[0]);
    }
}
