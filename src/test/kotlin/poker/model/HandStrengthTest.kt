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
        val onePair1 = HandStrength(HandCategory.ONE_PAIR, listOf(14, 11, 9, 8))
        val onePair2 = HandStrength(HandCategory.ONE_PAIR, listOf(13, 11, 9, 8))
        assertTrue(onePair1 > onePair2)
        assertTrue(onePair2 < onePair1)
    }
}