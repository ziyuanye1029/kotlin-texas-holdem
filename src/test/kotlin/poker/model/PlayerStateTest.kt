package poker.model

import kotlin.test.*

class PlayerStateTest {

    /**
     * M3.2 — PlayerState Test Cases
     *
     * TC01 — Player before dealing:
     * Create a player with default arguments.
     * Verify holeCards is empty and hasFolded is false.
     */
    @Test
    fun playerBeforeDealing() {
        val playerState = PlayerState("Alice", 1000)

        assertTrue(playerState.holeCards.size == 0)
        assertFalse(playerState.hasFolded)
    }

     /** TC02 — Player with two valid hole cards:
     * Create a player with two distinct cards.
     * Verify both cards are stored correctly.
     */
     @Test
     fun playerWithTwoValidHoleCards() {
         val cards = listOf(
             Card(Suit.CLUBS, Rank.JACK),
             Card(Suit.HEARTS, Rank.NINE)
         )
         val playerState = PlayerState("Alice", 1000, cards)

         assertEquals(cards, playerState.holeCards)
     }


     /** TC03 — Negative chips:
     * Creating a player with negative chips
     * should throw IllegalArgumentException.
     */
     @Test
     fun negativeChips() {
         assertFailsWith<IllegalArgumentException> {
             PlayerState("Alice", -1000)
         }
     }

     /** TC04 — Only one hole card:
     * Creating a player with one hole card
     * should throw IllegalArgumentException.
     */
    @Test
     fun onlyOneHoleCard() {
         val cards = listOf(
             Card(Suit.CLUBS, Rank.JACK)
         )

         assertFailsWith<IllegalArgumentException> {
             PlayerState("Alice", 1000, cards)
         }
     }

     /** TC05 — More than two hole cards:
     * Creating a player with three hole cards
     * should throw IllegalArgumentException.
     */
    @Test
     fun moreThanTwoHoleCards() {
         val cards = listOf(
             Card(Suit.CLUBS, Rank.JACK),
             Card(Suit.SPADES, Rank.THREE),
             Card(Suit.HEARTS, Rank.TWO)
         )

         assertFailsWith<IllegalArgumentException> {
             PlayerState("Alice", 1000, cards)
         }
     }

     /** TC06 — Duplicate hole cards:
     * Creating a player with two identical Cards
     * should throw IllegalArgumentException.
     */
    @Test
     fun duplicateHoleCards() {
         val cards = listOf(
             Card(Suit.HEARTS, Rank.TWO),
             Card(Suit.HEARTS, Rank.TWO)
         )

         assertFailsWith<IllegalArgumentException> {
             PlayerState("Alice", 1000, cards)
         }
     }

     /** TC07 — Immutable state update using copy():
     * Create a player without hole cards.
     * Use copy() to create another PlayerState with two cards.
     * Verify the original player still has zero cards,
     * while the new player has exactly two cards.
     */
    @Test
     fun immutableStateUpdateUsingCopy() {
         val cards = listOf(
             Card(Suit.CLUBS, Rank.JACK),
             Card(Suit.HEARTS, Rank.NINE)
         )
         val playerState = PlayerState("Alice", 1000)

         val playerStateCopy = playerState.copy(holeCards = cards)

         assertTrue(playerState.holeCards.isEmpty())
         assertEquals(cards, playerStateCopy.holeCards)
     }

     /** TC08 — Blank player ID:
     * Creating a player with an empty or whitespace-only ID
     * should throw IllegalArgumentException.
     *
     * Note:
     * TC08 requires PlayerState to validate id.isNotBlank().
     */
    @Test
     fun blankPlayerId() {
        assertFailsWith<IllegalArgumentException> {
            PlayerState("", 1000)
        }
         assertFailsWith<IllegalArgumentException> {
             PlayerState("   ", 1000)
         }
     }

}