package poker.model

import kotlin.test.*

class BestHandFinderTest {
    private val bhFinder = BestHandFinder()

    /**
     * TC01 — Straight Flush beats distractions:
     * seven cards include a five-card straight flush plus two off-suit cards; verify its category and tie-breaker.
     */
    @Test
    fun findStraightFlush() {
        val cards = listOf(
            Card(Suit.HEARTS, Rank.SIX),
            Card(Suit.HEARTS, Rank.SEVEN),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.HEARTS, Rank.NINE),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.CLUBS, Rank.TWO)
        )

        val expected = HandStrength(HandCategory.STRAIGHT_FLUSH, listOf(10))
        val actual = bhFinder.findBestHand(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC02 — Select the best Full House:
     * seven cards allow competing triples/pairs; verify the strongest full house wins.
     */
    @Test
    fun bestFullHouse() {
        val cards = listOf(
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.QUEEN),
            Card(Suit.HEARTS, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.CLUBS, Rank.ACE)
        )

        val expected = HandStrength(HandCategory.FULL_HOUSE, listOf(14, 12))
        val actual = bhFinder.findBestHand(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC03 — Best hand is not the first five cards:
     * construct a seven-card input where later indexes are necessary for the winning hand.
     */
    @Test
    fun bestHandIsNotTheFirstFiveCards(){
        val cards = listOf(
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.KING),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.JACK),
            Card(Suit.CLUBS, Rank.ACE)
        )

        val expected = HandStrength(HandCategory.STRAIGHT, listOf(14))
        val actual = bhFinder.findBestHand(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC04 — Tie-breakers matter:
     * multiple five-card candidates have the same category; verify the stronger tie-breakers are chosen.
     */
    @Test
    fun tieBreakersMatter(){
        val cards = listOf(
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.QUEEN),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.CLUBS, Rank.ACE)
        )

        val expected = HandStrength(HandCategory.TWO_PAIR, listOf(14, 12, 10))
        val actual = bhFinder.findBestHand(cards)

        assertEquals(expected, actual)
    }

    /**
     * TC05-1 — Input validation: fewer than seven cards throw `IllegalArgumentException` (consider separate test methods).
     */
    @Test
    fun fewerThanSevenCards(){
        val cards = listOf(
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.QUEEN),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.SPADES, Rank.ACE)
        )

        assertFailsWith<IllegalArgumentException>{
            bhFinder.findBestHand(cards)
        }
    }

    /**
     * TC05-2 — Input validation: more than seven cards throw `IllegalArgumentException` (consider separate test methods).
     */
    @Test
    fun moreThanSevenCards(){
        val cards = listOf(
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.QUEEN),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.HEARTS, Rank.SEVEN),
        )

        assertFailsWith<IllegalArgumentException>{
            bhFinder.findBestHand(cards)
        }
    }

    /**
     * TC05-3 — Input validation: a duplicate Card throw `IllegalArgumentException` (consider separate test methods).
     */
    @Test
    fun duplicateCards(){
        val cards = listOf(
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.CLUBS, Rank.QUEEN),
            Card(Suit.HEARTS, Rank.EIGHT),
            Card(Suit.CLUBS, Rank.TEN),
            Card(Suit.HEARTS, Rank.TEN),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.ACE)
        )

        assertFailsWith<IllegalArgumentException>{
            bhFinder.findBestHand(cards)
        }
    }
}