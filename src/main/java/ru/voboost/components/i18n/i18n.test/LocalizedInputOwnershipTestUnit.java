package ru.voboost.components.i18n;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import ru.voboost.components.button.Button;
import ru.voboost.components.button.ButtonStyle;
import ru.voboost.components.buttons.Buttons;
import ru.voboost.components.checkbox.Checkbox;
import ru.voboost.components.radio.Radio;
import ru.voboost.components.radio.RadioButton;
import ru.voboost.components.select.Select;
import ru.voboost.components.select.SelectOption;
import ru.voboost.components.theme.Theme;

/** Regression coverage for ownership and stable fallback of caller-supplied localization maps. */
@RunWith(RobolectricTestRunner.class)
public class LocalizedInputOwnershipTestUnit {

    @Test
    public void localizedComponentSettersSnapshotAndSkipNullFallbacks() {
        Context context = RuntimeEnvironment.getApplication();
        LinkedHashMap<String, String> source = nullFirstLabels();

        Button button = new Button(context);
        button.setLanguage(Language.EN);
        button.setTitle(source);

        Buttons buttons = new Buttons(context);
        buttons.setLanguage(Language.EN);
        buttons.setTitle(source);

        Checkbox checkbox = new Checkbox(context);
        checkbox.setLanguage(Language.EN);
        checkbox.setLabel(source);

        Radio radio = new Radio(context);
        radio.setLanguage(Language.EN);
        radio.setTitle(source);

        Select select = new Select(context);
        select.setLanguage(Language.EN);
        select.setTitle(source);

        assertText("Captured", button, "titleView");
        assertText("Captured", buttons, "titleView");
        assertText("Captured", checkbox, "labelView");
        assertText("Captured", radio, "titleView");
        assertText("Captured", select, "titleView");

        source.put("ru", "Mutated");
        button.setLanguage(Language.RU);
        buttons.setLanguage(Language.RU);
        checkbox.setLanguage(Language.RU);
        radio.setLanguage(Language.RU);
        select.setLanguage(Language.RU);

        assertText("Captured", button, "titleView");
        assertText("Captured", buttons, "titleView");
        assertText("Captured", checkbox, "labelView");
        assertText("Captured", radio, "titleView");
        assertText("Captured", select, "titleView");
    }

    @Test
    public void radioButtonPreservesOrderAndProtectsCapturedLabels() {
        LinkedHashMap<String, String> source = nullFirstLabels();
        RadioButton option = new RadioButton("internal-id", source);

        assertEquals("Captured", option.getText("en"));
        source.put("ru", "Mutated");
        assertEquals("Captured", option.getText("ru"));

        Map<String, String> returned = option.getLabel();
        returned.put("ru", "Returned-map mutation");
        assertEquals("Captured", option.getText("ru"));
    }

    @Test
    public void selectOptionPreservesOrderAndProtectsCapturedLabels() {
        LinkedHashMap<String, String> source = new LinkedHashMap<>();
        source.put("de", "First");
        source.put("ru", "Second");
        SelectOption option = new SelectOption("internal-id", source);

        assertEquals("First", option.getText("en"));
        source.put("de", "Mutated");
        assertEquals("First", option.getText("en"));

        Map<String, String> returned = option.getLabel();
        returned.put("de", "Returned-map mutation");
        assertEquals("First", option.getText("en"));
    }

    @Test
    public void builderSnapshotsLocalizedMapAtConfigurationCall() {
        Context context = RuntimeEnvironment.getApplication();
        LinkedHashMap<String, String> source = new LinkedHashMap<>();
        source.put("en", "Captured");
        Button.Builder builder =
                Button.create(context, Theme.FREE_LIGHT, Language.EN, "Action", ButtonStyle.PRIMARY)
                        .title(source);

        source.put("en", "Mutated before build");
        Button button = builder.build();

        assertText("Captured", button, "titleView");
    }

    private static LinkedHashMap<String, String> nullFirstLabels() {
        LinkedHashMap<String, String> labels = new LinkedHashMap<>();
        labels.put("de", null);
        labels.put("ru", "Captured");
        return labels;
    }

    private static void assertText(String expected, Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            assertEquals(expected, ((TextView) field.get(target)).getText().toString());
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
