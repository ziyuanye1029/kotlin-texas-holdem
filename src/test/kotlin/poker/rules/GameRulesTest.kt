package poker.rules

import poker.model.*
import poker.rules.*
import kotlin.test.*

class GameRulesTest {

    /**
     * M3.5 — GameRules Test Cases
     *
     * PART A — canAdvance()
     *
     * TC01 — Can advance from PREFLOP:
     * Create a valid PREFLOP GameState.
     * Verify canAdvance() returns true.
     */
    @Test
    fun canAdvanceFromPreflop(){
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val gameState = GameState(
            phase = GamePhase.PREFLOP,
            players = players,
            communityCards = emptyList(),
            pot = 200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 0,
                contributions = mapOf("Alice" to 0, "Bob" to 0),
                playersPendingAction = listOf("Bob", "Alice"),
                lastRaiseSize = 0
            )
        )

        assertTrue(GameRules.canAdvance(gameState))
    }

    /** TC02 — Can advance from FLOP, TURN and RIVER:
     * Create valid GameStates for all three phases.
     * Verify canAdvance() returns true for each.
     */
    @Test
    fun canAdvanceFromFlopTurnRiver(){
        // flop
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.SEVEN)
        )
        val flopState = GameState(
            phase = GamePhase.FLOP,
            players = players,
            communityCards = cards,
            pot = 200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 0,
                contributions = mapOf("Alice" to 0, "Bob" to 0),
                playersPendingAction = emptyList(),
                lastRaiseSize = 0
            )
        )

        assertTrue(GameRules.canAdvance(flopState))

        // turn state
        val turnCards = cards + Card(Suit.CLUBS, Rank.ACE)
        val turnState = GameState(
            phase = GamePhase.TURN,
            players = players,
            communityCards = turnCards,
            pot = 200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 0,
                contributions = mapOf("Alice" to 0, "Bob" to 0),
                playersPendingAction = emptyList(),
                lastRaiseSize = 0
            )
        )

        assertTrue(GameRules.canAdvance(turnState))

        // river state
        val riverCards = turnCards + Card(Suit.CLUBS, Rank.JACK)
        val riverState = GameState(
            phase = GamePhase.RIVER,
            players = players,
            communityCards = riverCards,
            pot = 200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 0,
                contributions = mapOf("Alice" to 0, "Bob" to 0),
                playersPendingAction = emptyList(),
                lastRaiseSize = 0
            )
        )

        assertTrue(GameRules.canAdvance(riverState))
    }

     /** TC03 — Cannot advance from SHOWDOWN:
     * Create a valid SHOWDOWN GameState.
     * Verify canAdvance() returns false.
     */
    @Test
     fun cannotAdvanceFromShowdown() {
         val players = listOf(
             PlayerState("Alice", 1000),
             PlayerState("Bob", 1000)
         )
         val cards = listOf(
             Card(Suit.HEARTS, Rank.TWO),
             Card(Suit.SPADES, Rank.THREE),
             Card(Suit.DIAMONDS, Rank.SEVEN),
             Card(Suit.CLUBS, Rank.ACE),
             Card(Suit.CLUBS, Rank.JACK)
         )
         val showdownState = GameState(
             phase = GamePhase.SHOWDOWN,
             players = players,
             communityCards = cards,
             pot = 200,
             dealerPlayerId = "Alice",
             bettingRoundState = null
         )

         assertFalse(GameRules.canAdvance(showdownState))
     }

    /** TC03b — Cannot advance from HAND_COMPLETE:
     * Create a valid HAND_COMPLETE GameState.
     * Verify canAdvance() returns false.
     */
    @Test
    fun cannotAdvanceFromHandComplete() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val handCompleteState = GameState(
            phase = GamePhase.HAND_COMPLETE,
            players = players,
            communityCards = emptyList(),
            pot = 200,
            dealerPlayerId = "Alice",
            bettingRoundState = null
        )

        assertFalse(GameRules.canAdvance(handCompleteState))
    }

    /** PART B — nextPhase()
     *
     * TC04 — Valid phase transitions:
     * Verify the following mappings:
     * PREFLOP -> FLOP
     * FLOP -> TURN
     * TURN -> RIVER
     * RIVER -> SHOWDOWN
     */
    @Test
    fun validPhaseTransitions() {
        assertEquals(GamePhase.FLOP, GameRules.nextPhase(GamePhase.PREFLOP))
        assertEquals(GamePhase.TURN, GameRules.nextPhase(GamePhase.FLOP))
        assertEquals(GamePhase.RIVER, GameRules.nextPhase(GamePhase.TURN))
        assertEquals(GamePhase.SHOWDOWN, GameRules.nextPhase(GamePhase.RIVER))
    }

    /** TC05 — Cannot advance beyond SHOWDOWN:
     * Call nextPhase(SHOWDOWN).
     * Expect IllegalStateException.
     */
    @Test
    fun cannotAdvanceBeyondShowdown() {
        assertFailsWith<IllegalStateException> {
            GameRules.nextPhase(GamePhase.SHOWDOWN)
        }
    }

    /** PART C — calculateCommunityCardsNeeded()
     *
     * TC06 — FLOP requires three cards:
     * Verify calculateCommunityCardsNeeded(FLOP) == 3.
     */
    @Test
    fun flopRequiresThreeCards() {
        assertEquals(3, GameRules.calculateCommunityCardsNeeded(GamePhase.FLOP))
    }

    /** TC07 — TURN and RIVER require one card:
     * Verify both phases return 1.
     */
    @Test
    fun turnAndRiverRequireOneCard() {
        assertEquals(1, GameRules.calculateCommunityCardsNeeded(GamePhase.TURN))
        assertEquals(1, GameRules.calculateCommunityCardsNeeded(GamePhase.RIVER))
    }

}