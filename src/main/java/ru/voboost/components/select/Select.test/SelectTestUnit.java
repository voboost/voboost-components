package ru.voboost.components.select;

import static org.junit.Assert.*;

import android.app.Activity;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.popup.Popup;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for Select component.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33})
public class SelectTestUnit {

    private Context context;
    private Select select;
    private List<SelectOption> options;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        select = new Select(context);

        options = Arrays.asList(
                new SelectOption("auto", Map.of("en", "Automatic", "ru", "Авто")),
                new SelectOption("manual", Map.of("en", "Manual", "ru", "Ручной")),
                new SelectOption("eco", Map.of("en", "Eco", "ru", "Эко"))
        );
    }

    @Test
    public void testInitialization() {
        assertNotNull("Select should be initialized", select);
    }

    @Test
    public void testSetOptions() {
        select.setOptions(options);
        assertNotNull("Select accepts options", select);
    }

    @Test
    public void testSetTheme() {
        select.setTheme(Theme.FREE_DARK);
        assertEquals(Theme.FREE_DARK, select.getCurrentTheme());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullTheme() {
        select.setTheme(null);
    }

    @Test
    public void testSetLanguage() {
        select.setLanguage(Language.EN);
        assertEquals(Language.EN, select.getCurrentLanguage());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullLanguage() {
        select.setLanguage(null);
    }

    @Test
    public void testSetSelectedValue() {
        select.setOptions(options);
        select.setSelectedValue("manual");
        assertEquals("manual", select.getSelectedValue());
    }

    @Test
    public void testAllThemes() {
        select.setLanguage(Language.EN);
        for (Theme theme : Theme.values()) {
            select.setTheme(theme);
            assertEquals(theme, select.getCurrentTheme());
        }
    }

    @Test
    public void testSelectOptionEquals() {
        SelectOption a = new SelectOption("test", Map.of("en", "Test"));
        SelectOption b = new SelectOption("test", Map.of("en", "Test"));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void testSelectOptionGetText() {
        SelectOption opt = new SelectOption("val", Map.of("en", "English", "ru", "Русский"));
        assertEquals("English", opt.getText("en"));
        assertEquals("Русский", opt.getText("ru"));
        // Fallback to first available
        assertNotNull(opt.getText("zh"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSelectOptionBlankValue() {
        new SelectOption("", Map.of("en", "Test"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSelectOptionEmptyLabel() {
        new SelectOption("val", Map.of());
    }

    @Test
    public void testMeasurement() {
        select.setOptions(options);
        select.setLanguage(Language.EN);
        select.setTheme(Theme.FREE_DARK);
        select.setSelectedValue("auto");

        select.measure(
                View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.AT_MOST));
        assertTrue("Width should be positive", select.getMeasuredWidth() > 0);
        assertEquals("Height should be 70px", 70, select.getMeasuredHeight());
    }

    @Test
    public void testHardwareAcceleration() {
        assertEquals(View.LAYER_TYPE_HARDWARE, select.getLayerType());
    }

    @Test
    public void testSetMode() {
        select.setMode(Select.Mode.CURVED);
        select.setMode(Select.Mode.FLAT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSetNullMode() {
        select.setMode(null);
    }

    @Test
    public void testSetConfirmCancelText() {
        select.setConfirmText(Map.of("en", "OK"));
        select.setCancelText(Map.of("en", "Close"));
        select.setConfirmText(null);
        select.setCancelText(null);
    }

    @Test
    public void popupButtonTextSnapshotsInputAndSkipsNullFallback() throws Exception {
        SelectPrimitive primitive = new SelectPrimitive(context);
        primitive.setLanguage(Language.EN);
        LinkedHashMap<String, String> source = new LinkedHashMap<>();
        source.put("de", null);
        source.put("ru", "Captured");
        primitive.setConfirmText(source);

        source.put("ru", "Mutated");
        Method resolveText = SelectPrimitive.class.getDeclaredMethod("resolveText", Map.class);
        resolveText.setAccessible(true);
        Map<String, String> captured = getField(primitive, "confirmText", Map.class);

        assertEquals("Captured", resolveText.invoke(primitive, captured));
    }

    @Test
    public void testPopupConfirmCancelText() {
        SelectPopup popup = new SelectPopup(context);
        popup.setConfirmText("Confirm");
        popup.setCancelText("Cancel");
        popup.setTheme(Theme.FREE_DARK);
    }

    @Test
    public void testSelectWheelInitialization() {
        SelectWheel wheel = new SelectWheel(context);
        assertNotNull("WheelView should be initialized", wheel);
    }

    @Test
    public void testSelectWheelData() {
        SelectWheel wheel = new SelectWheel(context);
        wheel.setData(Arrays.asList("One", "Two", "Three"));
        assertEquals("One", wheel.getCurrentItem());
        assertEquals(0, wheel.getCurrentPosition());
    }

    @Test
    public void testSelectWheelSetPosition() {
        SelectWheel wheel = new SelectWheel(context);
        wheel.setData(Arrays.asList("One", "Two", "Three"), 2);
        assertEquals(2, wheel.getCurrentPosition());
        assertEquals("Three", wheel.getCurrentItem());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSelectOptionWithNullLanguageCode() {
        Map<String, String> labels = new java.util.HashMap<>();
        labels.put(null, "Text");
        new SelectOption("value", labels);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSelectOptionWithEmptyLanguageCode() {
        Map<String, String> labels = new java.util.HashMap<>();
        labels.put("", "Text");
        new SelectOption("value", labels);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSelectOptionWithNullLabelValue() {
        Map<String, String> labels = new java.util.HashMap<>();
        labels.put("en", null);
        new SelectOption("value", labels);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSelectOptionWithEmptyLabelValue() {
        Map<String, String> labels = new java.util.HashMap<>();
        labels.put("en", "");
        new SelectOption("value", labels);
    }

    @Test
    public void testSelectSetSelectedValueEmptyString() {
        select.setOptions(options);
        select.setSelectedValue("manual");
        assertEquals("manual", select.getSelectedValue());

        // Empty string should be ignored
        select.setSelectedValue("");
        assertEquals("manual", select.getSelectedValue());
    }

    @Test
    public void testSelectSetSelectedValueWhitespace() {
        select.setOptions(options);
        select.setSelectedValue("manual");
        assertEquals("manual", select.getSelectedValue());

        // Whitespace should be ignored
        select.setSelectedValue("   ");
        assertEquals("manual", select.getSelectedValue());
    }

    @Test
    public void testSelectWithEmptyOptions() {
        select.setTheme(Theme.FREE_DARK);
        select.setLanguage(Language.EN);
        select.setOptions(new java.util.ArrayList<>());

        // Should not crash, just show empty state
        assertEquals("", select.getSelectedValue());
    }

    @Test
    public void testSelectOptionGetTextNullLanguage() {
        SelectOption opt = new SelectOption("val", Map.of("en", "English", "ru", "Русский"));
        // Should fallback to first available when null is passed
        String text = opt.getText(null);
        assertNotNull(text);
        assertTrue(text.equals("English") || text.equals("Русский"));
    }

    @Test
    public void testWheelTapClicksExactlyOnceAndSecondGestureIsIndependent() {
        SelectWheel wheel = new SelectWheel(context);
        final int[] clicks = {0};
        wheel.setOnClickListener(view -> clicks[0]++);

        sendWheelTap(wheel, 10);
        sendWheelTap(wheel, 20);

        assertEquals(2, clicks[0]);
    }

    @Test
    public void testWheelDragAndCancelDoNotClick() {
        SelectWheel wheel = new SelectWheel(context);
        layoutWheel(wheel);
        final int[] clicks = {0};
        wheel.setOnClickListener(view -> clicks[0]++);

        send(wheel, MotionEvent.ACTION_DOWN, 10);
        send(wheel, MotionEvent.ACTION_MOVE, 100);
        send(wheel, MotionEvent.ACTION_UP, 100);
        send(wheel, MotionEvent.ACTION_DOWN, 10);
        send(wheel, MotionEvent.ACTION_CANCEL, 10);

        assertEquals(0, clicks[0]);
    }

    @Test
    public void testWheelSettleBeforeConfirmKeepsValidSelection() {
        SelectWheel wheel = new SelectWheel(context);
        wheel.setData(Arrays.asList("One", "Two", "Three"), 2);
        wheel.settleNow();

        assertEquals(2, wheel.getCurrentPosition());
        assertEquals("Three", wheel.getCurrentItem());
    }

    @Test
    public void testPopupConfirmUsesSessionValue() {
        SelectPopup popup = new SelectPopup(context);
        final String[] committed = {null};
        final int[] callbackCount = {0};
        popup.setData(Arrays.asList("One", "Two"), Arrays.asList("v1", "v2"), 1);
        popup.setOnSelectionListener((position, value) -> {
            committed[0] = value;
            callbackCount[0]++;
        });

        popup.confirmSelection();
        popup.confirmSelection();

        assertEquals("v2", committed[0]);
        assertEquals(1, callbackCount[0]);
    }

    @Test
    public void testWheelSettleRunsBeforePopupSelection() {
        SelectPopup popup = new SelectPopup(context);
        final int[] position = {-1};
        popup.setData(Arrays.asList("One", "Two", "Three"),
                Arrays.asList("v1", "v2", "v3"), 2);
        popup.setOnSelectionListener((selectedPosition, value) -> position[0] = selectedPosition);

        popup.confirmSelection();

        assertEquals(2, position[0]);
    }

    @Test
    public void testEqualConfigurationPreservesSessionButOptionsChangeInvalidatesIt() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SelectPrimitive primitive = createInitializedPrimitive(activity);
        final String[] committed = {null};
        final int[] callbackCount = {0};
        primitive.setOnValueChangeListener(value -> {
            committed[0] = value;
            callbackCount[0]++;
        });

        showPopup(primitive);
        SelectPopup popup = getField(primitive, "selectPopup", SelectPopup.class);
        assertTrue(popup.isShowing());
        getField(popup, "wheel", SelectWheel.class).setDefaultPosition(1);

        primitive.setOptions(Arrays.asList(
                new SelectOption("auto", Map.of("en", "Automatic", "ru", "Авто")),
                new SelectOption("manual", Map.of("en", "Manual", "ru", "Ручной")),
                new SelectOption("eco", Map.of("en", "Eco", "ru", "Эко"))));
        primitive.setLanguage(Language.EN);
        primitive.setTheme(Theme.FREE_DARK);
        primitive.setMode(Select.Mode.CURVED);
        primitive.setConfirmText(Map.of("en", "Confirm", "ru", "Подтвердить"));
        primitive.setCancelText(Map.of("en", "Cancel", "ru", "Отмена"));
        assertTrue(popup.isShowing());
        popup.confirmSelection();

        assertEquals("manual", committed[0]);
        assertEquals(1, callbackCount[0]);
        assertEquals("manual", primitive.getSelectedValue());

        showPopup(primitive);
        SelectPopup invalidatedSession = getField(primitive, "selectPopup", SelectPopup.class);
        assertTrue(invalidatedSession.isShowing());
        primitive.setOptions(Arrays.asList(options.get(2), options.get(1)));
        assertFalse(invalidatedSession.isShowing());
        invalidatedSession.confirmSelection();

        assertEquals("manual", primitive.getSelectedValue());
        assertEquals(1, callbackCount[0]);
        activity.finish();
    }

    @Test
    public void testSameSelectedValuePreservesSessionButChangedValueInvalidatesIt() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SelectPrimitive primitive = createInitializedPrimitive(activity);
        final int[] callbackCount = {0};
        primitive.setOnValueChangeListener(value -> callbackCount[0]++);

        showPopup(primitive);
        SelectPopup preservedSession = getField(primitive, "selectPopup", SelectPopup.class);
        getField(preservedSession, "wheel", SelectWheel.class).setDefaultPosition(1);
        primitive.setSelectedValue("auto");

        assertTrue(preservedSession.isShowing());
        preservedSession.confirmSelection();
        assertEquals("manual", primitive.getSelectedValue());
        assertEquals(1, callbackCount[0]);

        showPopup(primitive);
        SelectPopup invalidatedSession = getField(primitive, "selectPopup", SelectPopup.class);
        primitive.setSelectedValue("eco");

        assertFalse(invalidatedSession.isShowing());
        invalidatedSession.confirmSelection();
        assertEquals("eco", primitive.getSelectedValue());
        assertEquals(1, callbackCount[0]);
        activity.finish();
    }

    @Test
    public void testActualThemeModeAndButtonTextChangesInvalidateSessions() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();

        assertConfigurationChangeInvalidatesSession(
                activity, primitive -> primitive.setTheme(Theme.DREAMER_DARK));
        assertConfigurationChangeInvalidatesSession(
                activity, primitive -> primitive.setMode(Select.Mode.FLAT));
        assertConfigurationChangeInvalidatesSession(
                activity, primitive -> primitive.setConfirmText(Map.of("en", "Save")));
        assertConfigurationChangeInvalidatesSession(
                activity, primitive -> primitive.setCancelText(Map.of("en", "Close")));

        activity.finish();
    }

    @Test
    public void testLanguageChangeRequestsLayoutAndDismissesSession() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        TrackingSelectPrimitive primitive = new TrackingSelectPrimitive(activity);
        primitive.setOptions(options);
        primitive.setTheme(Theme.FREE_DARK);
        primitive.setLanguage(Language.EN);
        primitive.setSelectedValue("auto");
        primitive.requestLayoutCalls = 0;

        showPopup(primitive);
        SelectPopup popup = getField(primitive, "selectPopup", SelectPopup.class);
        primitive.setLanguage(Language.RU);
        popup.confirmSelection();

        assertEquals(1, primitive.requestLayoutCalls);
        assertFalse(popup.isShowing());
        assertEquals("auto", primitive.getSelectedValue());
        activity.finish();
    }

    @Test
    public void testPopupConfirmSettlesRealUnsnappedDragBeforeSnapshotCommit() {
        SelectPopup popup = new SelectPopup(context);
        final int[] committedPosition = {-1};
        final String[] committedValue = {null};
        popup.setData(Arrays.asList("One", "Two", "Three"),
                Arrays.asList("v1", "v2", "v3"), 0);
        popup.setOnSelectionListener((position, value) -> {
            committedPosition[0] = position;
            committedValue[0] = value;
        });
        SelectWheel wheel = getField(popup, "wheel", SelectWheel.class);
        layoutWheel(wheel);

        send(wheel, MotionEvent.ACTION_DOWN, 400);
        send(wheel, MotionEvent.ACTION_MOVE, 100);
        send(wheel, MotionEvent.ACTION_UP, 100);
        popup.confirmSelection();

        assertEquals(2, committedPosition[0]);
        assertEquals("v3", committedValue[0]);
        assertEquals(committedPosition[0], wheel.getCurrentPosition());
    }

    @Test
    public void testWheelCancelSettlesAlignedDragAndUpdatesCurrentPosition() {
        SelectWheel wheel = new SelectWheel(context);
        wheel.setData(Arrays.asList("One", "Two", "Three"));
        layoutWheel(wheel);

        send(wheel, MotionEvent.ACTION_DOWN, 400);
        send(wheel, MotionEvent.ACTION_MOVE, 68);
        send(wheel, MotionEvent.ACTION_CANCEL, 68);

        int itemHeight = getField(wheel, "itemHeight", Integer.class);
        int offset = getField(wheel, "scrollOffsetYCoordinate", Integer.class);
        assertTrue(itemHeight > 0);
        assertEquals(0, offset % itemHeight);
        assertEquals((-offset / itemHeight) % wheel.getData().size(), wheel.getCurrentPosition());
        assertEquals(2, wheel.getCurrentPosition());
        assertEquals("Three", wheel.getCurrentItem());
    }

    @Test
    public void testWheelDetachClearsTouchStateAndReenablesParentInterception() {
        TrackingFrameLayout parent = new TrackingFrameLayout(context);
        SelectWheel wheel = new SelectWheel(context);
        wheel.setData(Arrays.asList("One", "Two", "Three"));
        parent.addView(wheel);
        layoutWheel(wheel);

        send(wheel, MotionEvent.ACTION_DOWN, 300);
        assertTrue(parent.interceptionDisallowed);
        wheel.onDetachedFromWindow();

        assertFalse(parent.interceptionDisallowed);
        assertFalse(getField(wheel, "isClick", Boolean.class));
        assertFalse(getField(wheel, "isForceFinishScroll", Boolean.class));
        assertNull(getField(wheel, "tracker", Object.class));
    }

    @Test
    public void testDirectPopupDismissInvalidatesLateConfirm() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SelectPopup popup = new SelectPopup(activity);
        final int[] commits = {0};
        popup.setData(Arrays.asList("One", "Two"), Arrays.asList("v1", "v2"), 1);
        popup.setOnSelectionListener((position, value) -> commits[0]++);

        Popup directPopup = getField(popup, "popup", Popup.class);
        directPopup.show();
        directPopup.dismiss();
        popup.confirmSelection();

        assertEquals(0, commits[0]);
        activity.finish();
    }

    @Test
    public void testPrimitiveDetachInvalidatesSessionAndMakesLateConfirmInert() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SelectPrimitive primitive = createInitializedPrimitive(activity);
        final int[] callbackCount = {0};
        primitive.setOnValueChangeListener(value -> callbackCount[0]++);

        showPopup(primitive);
        SelectPopup popup = getField(primitive, "selectPopup", SelectPopup.class);
        getField(popup, "wheel", SelectWheel.class).setDefaultPosition(1);
        assertTrue(popup.isShowing());

        primitive.onDetachedFromWindow();
        popup.confirmSelection();

        assertFalse(popup.isShowing());
        assertNull(getField(primitive, "selectPopup", Object.class));
        assertEquals("auto", primitive.getSelectedValue());
        assertEquals(0, callbackCount[0]);
        activity.finish();
    }

    @Test
    public void testOutsidePopupDismissInvalidatesConfirmBeforeExitAnimationEnds() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SelectPopup popup = new SelectPopup(activity);
        final int[] commits = {0};
        popup.setData(Arrays.asList("One", "Two"), Arrays.asList("v1", "v2"), 1);
        popup.setOnSelectionListener((position, value) -> commits[0]++);

        Popup directPopup = getField(popup, "popup", Popup.class);
        directPopup.show();
        directPopup.getOverlayViewForTest().performClick();
        popup.confirmSelection();

        assertEquals(0, commits[0]);
        activity.finish();
    }

    private void sendWheelTap(SelectWheel wheel, float y) {
        layoutWheel(wheel);
        send(wheel, MotionEvent.ACTION_DOWN, y);
        send(wheel, MotionEvent.ACTION_UP, y);
    }

    private void send(SelectWheel wheel, int action, float y) {
        MotionEvent event = event(action, y);
        wheel.onTouchEvent(event);
        event.recycle();
    }

    private MotionEvent event(int action, float y) {
        return MotionEvent.obtain(0, 0, action, 10, y, 0);
    }

    private void layoutWheel(SelectWheel wheel) {
        int width = 500;
        int height = 500;
        wheel.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        wheel.layout(0, 0, width, height);
    }

    private SelectPrimitive createInitializedPrimitive(Context primitiveContext) {
        SelectPrimitive primitive = new SelectPrimitive(primitiveContext);
        primitive.setOptions(options);
        primitive.setTheme(Theme.FREE_DARK);
        primitive.setLanguage(Language.EN);
        primitive.setSelectedValue("auto");
        return primitive;
    }

    private void assertConfigurationChangeInvalidatesSession(
            Activity activity, Consumer<SelectPrimitive> configurationChange) {
        SelectPrimitive primitive = createInitializedPrimitive(activity);
        final int[] callbackCount = {0};
        primitive.setOnValueChangeListener(value -> callbackCount[0]++);
        showPopup(primitive);
        SelectPopup popup = getField(primitive, "selectPopup", SelectPopup.class);
        getField(popup, "wheel", SelectWheel.class).setDefaultPosition(1);
        assertTrue(popup.isShowing());

        configurationChange.accept(primitive);
        popup.confirmSelection();

        assertFalse(popup.isShowing());
        assertEquals("auto", primitive.getSelectedValue());
        assertEquals(0, callbackCount[0]);
        primitive.onDetachedFromWindow();
    }

    private void showPopup(SelectPrimitive primitive) {
        try {
            Method method = SelectPrimitive.class.getDeclaredMethod("showPopup");
            method.setAccessible(true);
            method.invoke(primitive);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private <T> T getField(Object target, String name, Class<T> type) {
        try {
            Class<?> currentClass = target.getClass();
            while (currentClass != null) {
                try {
                    Field field = currentClass.getDeclaredField(name);
                    field.setAccessible(true);
                    return type.cast(field.get(target));
                } catch (NoSuchFieldException ignored) {
                    currentClass = currentClass.getSuperclass();
                }
            }
            throw new NoSuchFieldException(name);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static class TrackingSelectPrimitive extends SelectPrimitive {
        int requestLayoutCalls;

        TrackingSelectPrimitive(Context context) {
            super(context);
        }

        @Override
        public void requestLayout() {
            requestLayoutCalls++;
            super.requestLayout();
        }
    }

    private static class TrackingFrameLayout extends FrameLayout {
        boolean interceptionDisallowed;

        TrackingFrameLayout(Context context) {
            super(context);
        }

        @Override
        public void requestDisallowInterceptTouchEvent(boolean disallowIntercept) {
            interceptionDisallowed = disallowIntercept;
            super.requestDisallowInterceptTouchEvent(disallowIntercept);
        }
    }
}
