package poker.model

import kotlin.test.*

class HandStrengthTest {

    @Test
    fun testFlushBeatsStraight() {
        val flush = HandStrength(HandCategory.FLUSH, listOf(12, 11, 9, 4, 3))
        val straight = HandStrength(HandCategory.STRAIGHT, listOf(14))
        assertTrue(flush > straight)
    }

    @Test
    fun firstTieBreakerDiffers() {
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 9, 3, 2))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(13, 8, 7, 6))
        assertTrue(onePair1 > onePair2)
        assertTrue(onePair2 < onePair1)
    }

    @Test
    fun middleTieBreakerDiffers() {
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 9, 3, 2))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 8, 7, 6))
        assertTrue(onePair1 > onePair2)
        assertTrue(onePair2 < onePair1)
    }

    @Test
    fun lastTieBreakerDiffers() {
        // 一对 A，kickers K-Q-9 vs 一对 A，kickers K-Q-8。预期前者获胜。
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13, 12, 9))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13, 12, 8))
        assertTrue(onePair1 > onePair2)
        assertTrue(onePair2 < onePair1)
    }

    /*
        TC05 — Identical Strength
        两个相同的 `HandStrength`。预期 `compareTo() == 0`。
     */
    @Test
    fun identicalStrength(){
        val sameHS1 = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(14))
        val sameHS2 = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(14))

        assertEquals(0, sameHS2.compareTo(sameHS1))
        assertEquals(sameHS1, sameHS2)
    }

    /**
     * TC06 — Reverse Comparison
     *   如果 `a > b`，那么 `b < a`。
     */
    @Test
    fun reverseComparison() {
        // 如果 `a > b`，那么 `b < a`。
        val fullhouse1 = HandStrength(HandCategory.FULL_HOUSE, listOf(14, 8))
        val fullhouse2 = HandStrength(HandCategory.FULL_HOUSE, listOf(12, 11))
        assertTrue(fullhouse1 > fullhouse2)
        assertTrue(fullhouse2 < fullhouse1)
    }

    /**
     * TC07 — Equality Consistency
     *   两个独立创建、内容相同的 `HandStrength`。预期 `a == b` 且 `a.compareTo(b) == 0`。
     */
    @Test
    fun equalityConsistency() {
        val fullhouse1 = HandStrength(HandCategory.FULL_HOUSE, listOf(12, 11))
        val fullhouse2 = HandStrength(HandCategory.FULL_HOUSE, listOf(12, 11))
        assertTrue(fullhouse1 == fullhouse2)
        assertEquals(0, fullhouse2.compareTo(fullhouse1))
    }

    /**
     * TC08 — Different TieBreaker Lengths
     *   相同类别下 `[14, 13]` vs `[14, 13, 12]`。预期较长序列更大。属于防御性测试，输入并非规范化的合法牌型表示。
     */
    @Test
    fun differentTieBreakerLengths() {
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13, 12))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13))
        assertTrue(onePair1 > onePair2)
        assertTrue(onePair2 < onePair1)
    }

    /**
     * - TC09 — Transitivity
     *   如果 `A > B` 且 `B > C`，那么 `A > C`。
     *
     */
    @Test
    fun transitivity() {
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13, 12, 9))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13, 12, 8))
        val onePair3 = HandStrength(HandCategory.ONE_PAIR, listOf(12, 11, 10, 8))
        assertTrue(onePair1 > onePair2)
        assertTrue(onePair2 > onePair3)
        assertTrue(onePair1 > onePair3)
    }

    /**
     * TC10 — Equal Category, Different TieBreakers
     *   两个牌型类别相同、比较序列不同的结果，预期 `a != b` 且 `compareTo()` 不为 `0`。
     */
    @Test
    fun equalCategoryDiffTieBreakers() {
        val ffk1 = HandStrength(HandCategory.FOUR_OF_A_KIND, listOf(13, 9))
        val ffk2 = HandStrength(HandCategory.FOUR_OF_A_KIND, listOf(12, 8))
        assertTrue(ffk1 != ffk2)
        assertTrue(ffk2.compareTo(ffk1) != 0)
    }

    /**
     * TC11 — Category Takes Priority
     *   即使较弱类别拥有更大的 tie-breaker 数值，较强类别仍然获胜。
     */
    @Test
    fun categoryTakesPriority() {
        val straightFlush = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(13))
        val ffk = HandStrength(HandCategory.FOUR_OF_A_KIND, listOf(14, 8))
        assertTrue(straightFlush > ffk)
        assertTrue(ffk < straightFlush)
    }

    /**
     * TC12 — List Order Matters
     *   `[14, 13, 9]` 和 `[13, 14, 9]` 应当被视为不同的有序序列。此案例用于验证 `List.equals()`，不代表这两组序列都是同一牌型下的有效规范化结果。
     */
    @Test
    fun listOrderMatters() {
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 13, 9))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(13, 14, 9))
        assertTrue(onePair1 != onePair2)
        assertTrue(onePair2.compareTo(onePair1) != 0)
    }
}