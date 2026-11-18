package poker.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeckTest{

    @Test
    fun `new deck should contain 52 cards`(){
        val deck = Deck()

        assertEquals(52, deck.remaining())
    }

    @Test
    fun `new deck should have 52 distinct cards`(){
        val deck = Deck()
        val cards = deck.draw(52)

        assertEquals(52, cards.toSet().size)
    }

    @Test
    fun `deck size minus 1 after draw()`(){
        val deck = Deck()
        deck.draw()

        assertEquals(51, deck.remaining())
    }

    @Test
    fun `deck size minus 5 after draw(5)`(){
        val deck = Deck()
        val cards = deck.draw(5)

        assertEquals(5, cards.size)
        assertEquals(47, deck.remaining())
    }

    /*
    draw(53) 抛出异常且牌组保持不变
     */
    @Test
    fun `cannot draw more cards than remaining`(){
        val deck = Deck()

        assertFailsWith<IllegalArgumentException> {
            deck.draw(53)
        }

        assertEquals(52, deck.remaining())
    }


    /*
     发完 52 张后，再 draw() 应抛出异常
     */
    @Test
    fun `cannot draw from empty deck`(){
        val deck = Deck()
        deck.draw(52)

        val exception = assertFailsWith<IllegalStateException>{
            deck.draw()
        }

        assertEquals("Deck is empty!", exception.message)
        assertEquals(0, deck.remaining())
    }


    /**
     * M3.5 — Deck.copy() Test Cases
     *
     * TC01 — Copy preserves remaining cards and order:
     * Create a Deck and shuffle it.
     * Draw 5 cards from the original Deck.
     * Create a copy.
     * Verify both Decks have 47 remaining cards.
     * Draw all remaining cards from both Decks.
     * Verify the two drawn sequences are identical.
     */
    @Test
    fun copyPreservesRemainingCardsAndOrder(){
        val deck = Deck()
        deck.shuffle()
        deck.draw(5)

        val deckCopy = deck.copy()
        assertEquals(47, deck.remaining())
        assertEquals(deck.remaining(), deckCopy.remaining())

        assertEquals(deck.draw(deck.remaining()), deckCopy.draw(deckCopy.remaining()))
        assertEquals(0, deck.remaining())
        assertEquals(0, deckCopy.remaining())
    }

    /** TC02 — Copy is independent:
     * Create a Deck and make a copy.
     * Draw 3 cards from the copy.
     * Verify the original Deck still has 52 cards.
     * Verify the copy has 49 cards.
     */
    @Test
    fun copyIsIndependent() {
        val deck = Deck()
        val deckCopy = deck.copy()
        deckCopy.draw(3)

        assertEquals(52, deck.remaining())
        assertEquals(49, deckCopy.remaining())
    }


    /** TC03 — Original and copy can be modified independently:
     * Create a Deck and make a copy.
     * Shuffle the copy.
     * Verify the original Deck's card order is unchanged.
     * Draw 2 cards from the original Deck.
     * Verify the copy's remaining count is still 52.
     */
    @Test
    fun originalAndCopyCanBeModifiedIndependently() {
        val deck = Deck()
        val deckCopy = deck.copy()
        val reference = deck.copy()

        deckCopy.shuffle()
        val cardSet = deck.draw(2)
        assertEquals(52, deckCopy.remaining())
        assertEquals(cardSet + deck.draw(deck.remaining()), reference.draw(52))
    }
}