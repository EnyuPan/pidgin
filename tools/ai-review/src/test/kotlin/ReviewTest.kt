import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ReviewTest {
    private fun diff(patch: String, old: String = "old.kt", new: String = "new.kt") =
        buildJsonObject {
            put("old_path", old)
            put("new_path", new)
            put("diff", patch)
        }

    @Test fun `anchors track added and deleted lines across hunks and renamed paths`() {
        val anchors =
            changedLines(
                diff(
                    "@@ -3,2 +3,3 @@\n context\n-removed\n+added\n+extra\n@@ -20 +21 @@\n-last\n+next\n"
                )
            )
        assertEquals(
            setOf(
                Anchor("old.kt", "new.kt", "old", 4),
                Anchor("old.kt", "new.kt", "new", 4),
                Anchor("old.kt", "new.kt", "new", 5),
                Anchor("old.kt", "new.kt", "old", 20),
                Anchor("old.kt", "new.kt", "new", 21)
            ),
            anchors
        )
    }

    @Test fun `new and deleted files support zero length hunks`() {
        assertEquals(
            setOf(Anchor("new.kt", "new.kt", "new", 1)),
            changedLines(diff("@@ -0,0 +1 @@\n+new\n", "new.kt", "new.kt"))
        )
        assertEquals(
            setOf(Anchor("old.kt", "old.kt", "old", 1)),
            changedLines(
                diff("@@ -1 +0,0 @@\n-old\n\\ No newline at end of file", "old.kt", "old.kt")
            )
        )
    }

    @Test fun `binary and metadata only diffs do not produce anchors`() {
        assertTrue(changedLines(diff("Binary files differ")).isEmpty())
        assertTrue(changedLines(diff("")).isEmpty())
    }

    @Test fun `context lines never produce inline anchors`() {
        assertTrue(changedLines(diff("@@ -1 +1 @@\n unchanged")).isEmpty())
    }

    @Test fun `parses a fenced review with no findings`() {
        assertEquals(
            Review("No actionable issues.", emptyList()),
            parseReview("```json\n{\"summary\":\"No actionable issues.\",\"findings\":[]}\n```")
        )
    }

    @Test fun `parses a finding`() {
        val raw = """
            {"summary":"Issue found","findings":[
                {"path":"a.kt","side":"old","line":3,"body":"[high] Removed guard"}
            ]}
        """.trimIndent()
        assertEquals(
            Finding("a.kt", "old", 3, "[high] Removed guard"),
            parseReview(raw).findings.single()
        )
    }

    @Test fun `rejects malformed model output before posting any comments`() {
        for (raw in listOf(
            "not JSON",
            """{"summary":"","findings":[]}""",
            """{"summary":"ok","findings":[{"path":"a","side":"both","line":1,"body":"bad"}]}""",
            """{"summary":"ok","findings":[{"path":"a","side":"new","line":0,"body":"bad"}]}"""
        )) {
            assertFails { parseReview(raw) }
        }
    }

    @Test fun `neutralizes mentions and quick actions in generated comments`() {
        assertEquals(
            "@\u200Bteam\n\u200B/close\n\u200B  /approve\nnormal",
            safeMarkdown("@team\n/close\n  /approve\nnormal")
        )
    }
}
