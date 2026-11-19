package poker.rules

import poker.model.BettingRoundState
import kotlin.test.*

class BettingRulesTest {

    /**
     * TC01 — Current player can check
     *
     * 1. Create a BettingRoundState:
     *    - currentBet = 0
     *    - Alice contribution = 0
     *    - Bob contribution = 0
     *    - playersPendingAction = [Alice, Bob]
     *    - lastRaiseSize = 0
     *
     * 2. Call BettingRules.canCheck(round, "Alice").
     *
     * Verify:
     * - The result is true.
     */
    @Test
    fun currentPlayerCanCheck() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertTrue(BettingRules.canCheck(state = round, playerId = "Alice"))
    }


    /**
     * TC02 — Cannot check out of turn
     *
     * 1. Create a BettingRoundState:
     *    - currentBet = 0
     *    - Alice contribution = 0
     *    - Bob contribution = 0
     *    - playersPendingAction = [Alice, Bob]
     *    - lastRaiseSize = 0
     *
     * 2. Call BettingRules.canCheck(round, "Bob").
     *
     * Verify:
     * - The result is false.
     */
    @Test
    fun cannotCheckOutOfTurn() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertFalse(BettingRules.canCheck(state = round, playerId = "Bob"))
    }


    /**
     * TC03 — Cannot check when facing a bet
     *
     * 1. Create a BettingRoundState:
     *    - currentBet = 100
     *    - Alice contribution = 0
     *    - Bob contribution = 100
     *    - playersPendingAction = [Alice]
     *    - lastRaiseSize = 100
     *
     * 2. Call BettingRules.canCheck(round, "Alice").
     *
     * Verify:
     * - The result is false.
     */
    @Test
    fun cannotCheckWhenFacingBet() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 100
        )
        assertFalse(BettingRules.canCheck(state = round, playerId = "Alice"))
    }


    /**
     * TC04 — Player missing from contributions
     *
     * 1. Create a BettingRoundState:
     *    - currentBet = 0
     *    - contributions = {"Bob": 0}
     *    - playersPendingAction = ["Alice", "Bob"]
     *    - lastRaiseSize = 0
     *
     * 2. Call BettingRules.canCheck(round, "Alice").
     *
     * Verify:
     * - The result is false.
     * - No exception is thrown.
     */
    @Test
    fun cannotCheckWhenPlayerMissingFromContributions() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )
        assertFalse(BettingRules.canCheck(state = round, playerId = "Alice"))
    }


    /**
     * TC05 — Cannot check when pending action queue is empty
     *
     * 1. Create a BettingRoundState:
     *    - currentBet = 100
     *    - Alice contribution = 100
     *    - Bob contribution = 100
     *    - playersPendingAction = emptyList()
     *    - lastRaiseSize = 100
     *
     * 2. Call BettingRules.canCheck(round, "Alice").
     *
     * Verify:
     * - currentPlayerId is null.
     * - canCheck() returns false.
     */
    @Test
    fun cannotCheckWhenPendingQueueIsEmpty() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 100),
            playersPendingAction = emptyList(),
            lastRaiseSize = 100
        )
        assertFalse(BettingRules.canCheck(state = round, playerId = "Alice"))
        assertNull(round.currentPlayerId)
    }


    /**
     * calculateCallAmount — TC01
     *
     * Given:
     * - currentBet = 300
     * - Alice contribution = 100
     * - Bob contribution = 300
     * - Alice is the current player
     *
     * When:
     * - calculateCallAmount(round, "Alice")
     *
     * Then:
     * - Returns 200
     */
    @Test
    fun calculateCallAmountWhenPlayerOwesChips() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 200
        )

        assertEquals(200, BettingRules.calculateCallAmount(round, "Alice"))
    }


    /**
     * TC02 — Player has already matched current bet
     *
     * Given:
     * - currentBet = 300
     * - Alice contribution = 300
     * - Bob contribution = 300
     * - lastRaiseSize = 200
     *
     * When:
     * - calculateCallAmount(round, "Alice")
     *
     * Then:
     * - Returns 0
     */
    @Test
    fun calculateCallAmountWhenAlreadyMatched() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 300, "Bob" to 300),
            playersPendingAction = emptyList(),
            lastRaiseSize = 200
        )

        assertEquals(0, BettingRules.calculateCallAmount(round, "Alice"))
    }


    /**
     * TC03 — No bet has been placed
     *
     * Given:
     * - currentBet = 0
     * - Alice contribution = 0
     * - Bob contribution = 0
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     *
     * When:
     * - calculateCallAmount(round, "Alice")
     *
     * Then:
     * - Returns 0
     */
    @Test
    fun calculateCallAmountWhenNoBetPlaced() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertEquals(0, BettingRules.calculateCallAmount(round, "Alice"))
    }


    /**
     * TC04 — Player not found in contributions
     *
     * Given:
     * - currentBet = 300
     * - contributions = {"Alice": 100, "Bob": 300}
     * - lastRaiseSize = 200
     *
     * When:
     * - calculateCallAmount(round, "Charlie")
     *
     * Then:
     * - Throws IllegalArgumentException.
     */
    @Test
    fun calculateCallAmountWhenPlayerNotFound() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )
        assertFailsWith<IllegalArgumentException> {
            BettingRules.calculateCallAmount(round, "Charlie")
        }
    }

}