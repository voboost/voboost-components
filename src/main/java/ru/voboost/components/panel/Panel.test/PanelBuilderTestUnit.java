package ru.voboost.components.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.FrameLayout;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ru.voboost.components.i18n.Language;
import ru.voboost.components.section.Section;
import ru.voboost.components.theme.Theme;

/**
 * Unit tests for {@link Panel.Builder} covering single-use ownership, identity-unique and
 * foreign-parent validation before attach, source-list immutability, ordering, and the
 * unattached result.
 */
@RunWith(RobolectricTestRunner.class)
public class PanelBuilderTestUnit {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    private Section newSection() {
        return new Section(context);
    }

    @Test
    public void testCreateRejectsNullContext() {
        try {
            Panel.create(null, Theme.FREE_DARK, Language.EN);
            fail("Expected IllegalArgumentException for null context");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCreateRejectsNullTheme() {
        try {
            Panel.create(context, null, Language.EN);
            fail("Expected IllegalArgumentException for null theme");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testCreateRejectsNullLanguage() {
        try {
            Panel.create(context, Theme.FREE_DARK, null);
            fail("Expected IllegalArgumentException for null language");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testBuildReturnsUnattachedConfiguredPanel() {
        Section a = newSection();
        Section b = newSection();
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .compact(true)
                .addSection(a)
                .addSection(b)
                .build();

        assertNull("Built Panel must not be attached to an external parent", panel.getParent());
        assertTrue("Compact mode must be applied", panel.isCompact());
        assertEquals("Theme must be inherited", Theme.FREE_DARK, panel.getCurrentTheme());
        assertEquals("Language must be inherited", Language.EN, panel.getCurrentLanguage());
        assertEquals(2, panel.getChildCount());
        assertSame(a, panel.getChildAt(0));
        assertSame(b, panel.getChildAt(1));
    }

    @Test
    public void testAddSectionAppendsInOrder() {
        Section a = newSection();
        Section b = newSection();
        Section c = newSection();
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .addSection(a)
                .addSection(b)
                .addSection(c)
                .build();

        assertSame(a, panel.getChildAt(0));
        assertSame(b, panel.getChildAt(1));
        assertSame(c, panel.getChildAt(2));
    }

    @Test
    public void testAddSectionRejectsNull() {
        try {
            Panel.create(context, Theme.FREE_DARK, Language.EN).addSection(null);
            fail("Expected IllegalArgumentException for null addSection");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testSectionsRejectsNullList() {
        try {
            Panel.create(context, Theme.FREE_DARK, Language.EN).sections(null);
            fail("Expected IllegalArgumentException for null sections list");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testSectionsRejectsNullElement() {
        List<Section> withNull = new ArrayList<>();
        withNull.add(newSection());
        withNull.add(null);
        try {
            Panel.create(context, Theme.FREE_DARK, Language.EN).sections(withNull);
            fail("Expected IllegalArgumentException for null section element");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testSectionsSnapshotsAndPreservesOrder() {
        Section a = newSection();
        Section b = newSection();
        List<Section> source = new ArrayList<>(Arrays.asList(a, b));

        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .sections(source)
                .build();

        assertSame(a, panel.getChildAt(0));
        assertSame(b, panel.getChildAt(1));

        // Mutating the source after sections() must not affect the built Panel.
        source.clear();
        source.add(newSection());
        assertEquals(2, panel.getChildCount());
        assertSame(a, panel.getChildAt(0));
        assertSame(b, panel.getChildAt(1));
    }

    @Test
    public void testSectionsReplacesAddSectionSnapshot() {
        Section a = newSection();
        Section b = newSection();
        Section c = newSection();
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .addSection(a)
                .sections(Arrays.asList(b, c))
                .build();

        assertEquals(2, panel.getChildCount());
        assertSame(b, panel.getChildAt(0));
        assertSame(c, panel.getChildAt(1));
    }

    @Test
    public void testBuilderIsSingleUse() {
        Panel.Builder builder = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .addSection(newSection());
        Panel first = builder.build();
        assertNotNull(first);
        try {
            builder.build();
            fail("Expected IllegalStateException on second build()");
        } catch (IllegalStateException expected) {
            // expected
        }
    }

    @Test
    public void testEmptyBuilderIsSingleUse() {
        Panel.Builder builder = Panel.create(context, Theme.FREE_DARK, Language.EN);
        Panel first = builder.build();
        assertNotNull(first);
        assertEquals(0, first.getChildCount());
        try {
            builder.build();
            fail("Expected IllegalStateException on second build() of empty Builder");
        } catch (IllegalStateException expected) {
            // expected
        }
    }

    @Test
    public void testDuplicateIdentityRejectedBeforeAttach() {
        Section duplicate = newSection();
        Panel.Builder builder = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .addSection(duplicate)
                .addSection(duplicate);
        try {
            builder.build();
            fail("Expected IllegalArgumentException for duplicate Section identity");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testForeignParentRejectedBeforeAttach() {
        Section foreign = newSection();
        // Attach the Section to a foreign ViewGroup.
        new FrameLayout(context).addView(foreign);

        Panel.Builder builder = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .addSection(foreign);
        try {
            builder.build();
            fail("Expected IllegalArgumentException for foreign-parent Section");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        // The Section must still be owned by its foreign parent (no partial attach).
        assertTrue(foreign.getParent() instanceof FrameLayout);
    }

    @Test
    public void testFailureLeavesNoPartiallyAttachedPrefix() {
        Section ok = newSection();
        Section duplicate = newSection();
        try {
            Panel.create(context, Theme.FREE_DARK, Language.EN)
                    .addSection(ok)
                    .addSection(duplicate)
                    .addSection(duplicate)
                    .build();
            fail("Expected IllegalArgumentException for duplicate Section identity");
        } catch (IllegalArgumentException expected) {
            // The valid prefix Section must NOT have been attached to a Panel.
            assertNull("Validation must run before any attach", ok.getParent());
        }
    }

    @Test
    public void testImagePropagatedWhenSet() {
        Bitmap bitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .image(bitmap)
                .build();
        assertSame(bitmap, panel.getImage());
    }

    @Test
    public void testImageClearsToNull() {
        Bitmap bitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .image(bitmap)
                .image(null)
                .build();
        assertNull(panel.getImage());
    }

    @Test
    public void testInheritedThemeAndLanguageAppliedToSections() {
        Section a = newSection();
        Section b = newSection();
        Panel panel = Panel.create(context, Theme.DREAMER_LIGHT, Language.RU)
                .addSection(a)
                .addSection(b)
                .build();

        assertEquals(Theme.DREAMER_LIGHT, a.getCurrentTheme());
        assertEquals(Language.RU, a.getCurrentLanguage());
        assertEquals(Theme.DREAMER_LIGHT, b.getCurrentTheme());
        assertEquals(Language.RU, b.getCurrentLanguage());
    }

    @Test
    public void testLastSectionDropsBottomMargin() {
        Section a = newSection();
        Section b = newSection();
        Section c = newSection();
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .addSection(a)
                .addSection(b)
                .addSection(c)
                .build();

        assertTrue(a.isIncludeBottomMargin());
        assertTrue(b.isIncludeBottomMargin());
        assertEquals("Only the last Section drops its bottom margin",
                false, c.isIncludeBottomMargin());
    }

    @Test
    public void testSectionsEmptyListBuildsEmptyPanel() {
        Panel panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
                .sections(Collections.<Section>emptyList())
                .build();
        assertEquals(0, panel.getChildCount());
    }
}
