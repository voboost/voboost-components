package ru.voboost.components.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.voboost.components.button.ButtonStyle
import ru.voboost.components.screen.compose.buildScreenDescription
import ru.voboost.components.screen.compose.validate
import ru.voboost.components.tabs.TabItem

/**
 * Pure-unit coverage of the keyed Compose description validator (handoff §5.5, §11.2).
 *
 * Every failure throws [IllegalArgumentException] reporting the parent path and offending key, and
 * the throw happens before any native View is created or mutated. Testing the validator directly
 * (instead of through a live Compose composition) keeps the failure-before-mutation contract
 * observable without throwing inside an `AndroidView.update`, which would corrupt the composition.
 */
class ScreenContentValidatorTestUnit {
    @Test
    fun unknownSelectedPanelKeyThrowsBeforeAnyMutation() {
        val description =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("s1", mapOf("en" to "Section")) {
                        button("b1", "Click", onClick = {})
                    }
                }
            }
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                description.validate("missing")
            }
        assertTrue(e.message!!.contains("selectedPanelKey"))
        assertTrue(e.message!!.contains("missing"))
        assertTrue(e.message!!.contains("one"))
    }

    @Test
    fun duplicateChildKeyThrowsWithSectionPath() {
        val description =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("s1", mapOf("en" to "Section")) {
                        button("dup", "First", onClick = {})
                        button("dup", "Second", onClick = {})
                    }
                }
            }
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                description.validate("one")
            }
        assertTrue(e.message!!.contains("Duplicate child key 'dup'"))
        assertTrue(e.message!!.contains("panel[one].section[s1]"))
    }

    @Test
    fun duplicateSectionKeyThrowsWithPanelPath() {
        val description =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("dup", mapOf("en" to "First")) {}
                    section("dup", mapOf("en" to "Second")) {}
                }
            }
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                description.validate("one")
            }
        assertTrue("message was: ${e.message}", e.message!!.contains("Duplicate section key 'dup'"))
        assertTrue(e.message!!.contains("panel[one]"))
    }

    @Test
    fun duplicatePanelKeyThrowsWithPanelIndex() {
        val description =
            buildScreenDescription {
                panel(TabItem("shared", mapOf("en" to "One"))) {}
                panel(TabItem("shared", mapOf("en" to "Two"))) {}
            }
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                description.validate("shared")
            }
        assertTrue(e.message!!.contains("Duplicate panel key 'shared'"))
    }

    @Test
    fun emptyPanelKeyIsRejectedAtTabItemConstruction() {
        // TabItem itself forbids an empty value, so the keyed API cannot receive an empty panel
        // key; the validator's empty-key branch is defense-in-depth. Assert the TabItem guard.
        assertThrows(IllegalArgumentException::class.java) {
            TabItem("", mapOf("en" to "Empty"))
        }
    }

    @Test
    fun noPanelsThrows() {
        val description = buildScreenDescription {}
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                description.validate("one")
            }
        assertTrue(e.message!!.contains("at least one panel"))
    }

    @Test
    fun duplicateRowButtonKeyThrowsWithRowPath() {
        val description =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("s1", mapOf("en" to "Section")) {
                        horizontalRow("row") {
                            button("rb", "A", height = 40, onClick = {})
                            button("rb", "B", height = 40, onClick = {})
                        }
                    }
                }
            }
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                description.validate("one")
            }
        assertTrue(
            "message was: ${e.message}",
            e.message!!.contains("Duplicate row button key 'rb'"),
        )
        assertTrue(e.message!!.contains("horizontalRow[row]"))
    }

    @Test
    fun validTreePassesValidationAndExposesPanelKeys() {
        val description =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("s1", mapOf("en" to "Section")) {
                        button("b1", "Click", style = ButtonStyle.PRIMARY, onClick = {})
                    }
                }
                panel(TabItem("two", mapOf("en" to "Two"))) {}
            }
        // Does not throw.
        description.validate("two")
        assertEquals(listOf("one", "two"), description.panelKeys)
    }

    @Test
    fun contentLambdaIsNonComposableAndProducesAFreshTreeEachCall() {
        var label = "first"
        val first =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("s1", mapOf("en" to "Section")) {
                        button("b1", label, onClick = {})
                    }
                }
            }
        label = "second"
        val second =
            buildScreenDescription {
                panel(TabItem("one", mapOf("en" to "One"))) {
                    section("s1", mapOf("en" to "Section")) {
                        button("b1", label, onClick = {})
                    }
                }
            }
        // Each call rebuilds from current caller state; the tree is immutable once handed off.
        val firstText =
            (
                first.panels[0].sections[0].children[0]
                    as ru.voboost.components.screen.compose.ChildDescription.ButtonNode
            ).text
        val secondText =
            (
                second.panels[0].sections[0].children[0]
                    as ru.voboost.components.screen.compose.ChildDescription.ButtonNode
            ).text
        assertEquals("first", firstText)
        assertEquals("second", secondText)
    }
}
