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

}