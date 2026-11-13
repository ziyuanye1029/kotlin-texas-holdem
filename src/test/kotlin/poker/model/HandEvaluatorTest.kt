package poker.model

import kotlin.test.*

class HandEvaluatorTest {

    private val evaluator = HandEvaluator()

    // --- Core Hand Category Tests ---


    /**
     * TC01 — Royal Flush
     */
    @Test
    fun royalFlush(){
        val cards = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.KING),
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.SPADES, Rank.JACK),
            Card(Suit.SPADES, Rank.TEN)
        )

        val expected = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(14))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC02 - Ordinary Straight Flush
     */
    @Test
    fun ordinaryStraightFlush() {
        val cards = listOf(
            Card(Suit.HEARTS, Rank.SIX),
            Card(Suit.HEARTS, Rank.SEVEN),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.HEARTS, Rank.NINE)
        )

        val expected = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(10))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC03: Four of a Kind → [fourRank, kicker]
     */
    @Test
    fun fourOfAKind() {
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.TEN),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.DIAMONDS, Rank.TEN)
        )

        val expected = HandStrength(HandCategory.FOUR_OF_A_KIND, listOf(10, 14))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC04: Full House → [threeRank, pairRank]
     */
    @Test
    fun fullHouse() {
        val cards = listOf(
            Card(Suit.HEARTS, Rank.NINE),
            Card(Suit.SPADES, Rank.SIX),
            Card(Suit.SPADES, Rank.NINE),
            Card(Suit.CLUBS, Rank.NINE),
            Card(Suit.CLUBS, Rank.SIX)
        )

        val expected = HandStrength(HandCategory.FULL_HOUSE, listOf(9, 6))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC05: Flush → five ranks descending
     */
    @Test
    fun flush() {
        val cards = listOf(
            Card(Suit.CLUBS, Rank.TWO),
            Card(Suit.CLUBS, Rank.JACK),
            Card(Suit.CLUBS, Rank.NINE),
            Card(Suit.CLUBS, Rank.KING),
            Card(Suit.CLUBS, Rank.ACE)
        )

        val expected = HandStrength(HandCategory.FLUSH, listOf(14, 13, 11, 9, 2))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC06: Ordinary Straight → [highestStraightRank]
     */
    @Test
    fun ordinaryStraight() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.SEVEN),
            Card(Suit.DIAMONDS, Rank.JACK),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.DIAMONDS, Rank.EIGHT),
            Card(Suit.DIAMONDS, Rank.NINE)
        )

        val expected = HandStrength(HandCategory.STRAIGHT, listOf(11))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC07: Three of a Kind → [threeRank, higherKicker, lowerKicker]
     */
    @Test
    fun threeOfAKind() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.SEVEN),
            Card(Suit.HEARTS, Rank.SEVEN),
            Card(Suit.CLUBS, Rank.SEVEN),
            Card(Suit.SPADES, Rank.EIGHT),
            Card(Suit.DIAMONDS, Rank.NINE)
        )

        val expected = HandStrength(HandCategory.THREE_OF_A_KIND, listOf(7, 9, 8))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC08: Two Pair → [higherPair, lowerPair, kicker]
     */
    @Test
    fun twoPair() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.EIGHT),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.THREE),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.NINE)
        )

        val expected = HandStrength(HandCategory.TWO_PAIR, listOf(8, 3, 9))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC09: One Pair → [pairRank, kicker1, kicker2, kicker3]
     */
    @Test
    fun onePair() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.EIGHT),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.THREE),
            Card(Suit.SPADES, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.NINE)
        )

        val expected = HandStrength(HandCategory.ONE_PAIR, listOf(8, 9, 3, 2))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC10: High Card → five ranks descending
     */
    @Test
    fun highCard() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.EIGHT),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.CLUBS, Rank.THREE),
            Card(Suit.SPADES, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.NINE)
        )

        val expected = HandStrength(HandCategory.HIGH_CARD, listOf(14, 9, 8, 3, 2))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    // --- Edge cases and validation ---

    /**
     * TC11: Wheel Straight `A-2-3-4-5` → `STRAIGHT`, `[5]`
     */
    @Test
    fun wheelStraight() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.CLUBS, Rank.FIVE),
            Card(Suit.SPADES, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.THREE)
        )

        val expected = HandStrength(HandCategory.STRAIGHT, listOf(5))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC12: Wheel Straight Flush `A-2-3-4-5` → `STRAIGHT_FLUSH`, `[5]`
     */
    @Test
    fun wheelStraightFlush() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.DIAMONDS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.DIAMONDS, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.THREE)
        )

        val expected = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(5))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC13: Duplicate ranks with `maxRank - minRank == 4` must not be classified as a straight
     */
    @Test
    fun duplicateRanksMustNotBeClassifiedAsStraight() {
        val cards = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.SIX),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.TWO)
        )

        val expected = HandStrength(HandCategory.ONE_PAIR, listOf(2, 6, 5, 4))
        val actual = evaluator.evaluate(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC14-1: Fewer or more than five cards → `IllegalArgumentException`
     */
    @Test
    fun fewerThanFiveCards() {
        val fewerCards = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.HEARTS, Rank.TWO)
        )

        assertFailsWith<IllegalArgumentException> {
            evaluator.evaluate(fewerCards)
        }
    }

    /**
     * TC14-2: Fewer or more than five cards → `IllegalArgumentException`
     */
    @Test
    fun moreThanFiveCards() {
        val moreCards = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.HEARTS, Rank.JACK)
        )

        assertFailsWith<IllegalArgumentException> {
            evaluator.evaluate(moreCards)
        }
    }

    /**
     * TC15: Duplicate `Card` instances → `IllegalArgumentException`
     */
    @Test
    fun duplicateCards() {
        val duplicateCards = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.SPADES, Rank.ACE)
        )

        assertFailsWith<IllegalArgumentException> {
            evaluator.evaluate(duplicateCards)
        }
    }

    /**
     * TC16: Same cards in a different order → identical `HandStrength`
     */
    @Test
    fun sameCardsInADiffOrder(){
        val cards1 = listOf(
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.DIAMONDS, Rank.JACK),
            Card(Suit.SPADES, Rank.ACE)
        )

        val cards2 = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.DIAMONDS, Rank.JACK),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.FIVE)
        )

        assertEquals(evaluator.evaluate(cards1), evaluator.evaluate(cards2))
    }
}