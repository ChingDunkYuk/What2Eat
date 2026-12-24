package com.what2eat.domain.feedback

import com.what2eat.domain.model.CollectionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 吃后反馈闭环规划器单元测试。
 */
class MealFeedbackPlannerTest {

    @Test
    fun `frequent verdict removes want-to-try and avoided while keeping takeout`() {
        val before = setOf(CollectionType.WANT_TO_TRY, CollectionType.TAKEOUT)
        val after = MealFeedbackPlanner.nextCollections(before, MealFeedbackVerdict.FREQUENT)
        assertEquals(setOf(CollectionType.FREQUENT, CollectionType.TAKEOUT), after)
    }

    @Test
    fun `visited verdict transitions want-to-try to visited`() {
        val before = setOf(CollectionType.WANT_TO_TRY)
        val after = MealFeedbackPlanner.nextCollections(before, MealFeedbackVerdict.VISITED)
        assertEquals(setOf(CollectionType.VISITED), after)
    }

    @Test
    fun `avoided verdict clears positive status collections`() {
        val before = setOf(
            CollectionType.WANT_TO_TRY,
            CollectionType.FREQUENT,
            CollectionType.VISITED,
            CollectionType.TAKEOUT
        )
        val after = MealFeedbackPlanner.nextCollections(before, MealFeedbackVerdict.AVOIDED)
        assertEquals(setOf(CollectionType.AVOIDED, CollectionType.TAKEOUT), after)
    }

    @Test
    fun `keep verdict leaves collections untouched`() {
        val before = setOf(CollectionType.WANT_TO_TRY, CollectionType.HOME_COOK)
        assertEquals(before, MealFeedbackPlanner.nextCollections(before, MealFeedbackVerdict.KEEP))
    }

    @Test
    fun `appendFeedbackNote preserves existing notes and ignores blank input`() {
        assertNull(MealFeedbackPlanner.appendFeedbackNote(null, "   ", "12/18"))
        assertEquals("老备注", MealFeedbackPlanner.appendFeedbackNote("老备注", "", "12/18"))
        assertEquals(
            "【12/18 吃后感】吊龙很嫩",
            MealFeedbackPlanner.appendFeedbackNote(null, "  吊龙很嫩 ", "12/18")
        )
        assertEquals(
            "老备注\n【12/18 吃后感】周末要排队",
            MealFeedbackPlanner.appendFeedbackNote("老备注  ", "周末要排队", "12/18")
        )
    }

    @Test
    fun `shouldSuggestHomeCheckIn respects window, option presence, and dismissal`() {
        val now = 10_000_000_000L
        assertTrue(
            MealFeedbackPlanner.shouldSuggestHomeCheckIn("s1", "opt1", emptySet(), now - 3_600_000L, now)
        )
        assertFalse(
            MealFeedbackPlanner.shouldSuggestHomeCheckIn("s1", null, emptySet(), now - 3_600_000L, now)
        )
        assertFalse(
            MealFeedbackPlanner.shouldSuggestHomeCheckIn("s1", "opt1", setOf("s1"), now - 3_600_000L, now)
        )
        assertFalse(
            MealFeedbackPlanner.shouldSuggestHomeCheckIn(
                "s1",
                "opt1",
                emptySet(),
                now - MealFeedbackPlanner.HOME_PROMPT_WINDOW_MILLIS - 1L,
                now
            )
        )
    }
}
