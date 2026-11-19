package poker.model

import kotlin.test.*

class BettingRoundStateTest {

    /**
     * M4.2 — BettingRoundState Tests
     *
     * TC01 — Valid initial betting round state
     *
     * Create a BettingRoundState with:
     * - currentBet = 0
     * - Alice contribution = 0
     * - Bob contribution = 0
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     *
     * Verify:
     * - currentBet is 0
     * - currentPlayerId is Alice
     * - contributions contain both players
     * - playersPendingAction preserves order
     * - lastRaiseSize is 0
     */
    @Test
    fun validInitialBettingRoundState() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertEquals(0, round.currentBet)
        assertEquals("Alice", round.currentPlayerId)
        assertTrue(round.contributions.containsKey("Alice"))
        assertTrue(round.contributions.containsKey("Bob"))
        assertEquals(0,round.lastRaiseSize)
        assertEquals(listOf("Alice", "Bob"), round.playersPendingAction)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0), round.contributions)
    }

    /**
     * TC02 — Empty pending action queue
     *
     * Create a BettingRoundState with:
     * - currentBet = 100
     * - contributions = Alice: 100, Bob: 100
     * - playersPendingAction = emptyList()
     * - lastRaiseSize = 100
     *
     * Verify:
     * - currentPlayerId is null.
     * - playersPendingAction is empty.
     * - State can be created successfully.
     */
    @Test
    fun emptyPendingActionQueue() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 100),
            playersPendingAction = emptyList(),
            lastRaiseSize = 100
        )

        assertNull(round.currentPlayerId)
        assertTrue(round.playersPendingAction.isEmpty())
    }


    /**
     * TC03 — Negative currentBet rejected
     *
     * 1. Attempt to create a BettingRoundState
     *    with currentBet = -100.
     * 2. Keep all other fields valid.
     *
     * Verify:
     * - Constructor throws IllegalArgumentException.
     */
    @Test
    fun negativeCurrentBetRejected() {
        assertFailsWith<IllegalArgumentException> {
            BettingRoundState(
                currentBet = -100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = emptyList(),
                lastRaiseSize = 100
            )
        }
    }


    /**
     * TC04 — Negative contribution rejected
     *
     * 1. Attempt to create a BettingRoundState.
     * 2. Set Alice's contribution to -50.
     * 3. Keep all other fields valid.
     *
     * Verify:
     * - Constructor throws IllegalArgumentException.
     */
    @Test
    fun negativeContributionRejected() {
        assertFailsWith<IllegalArgumentException> {
            BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to -50, "Bob" to 100),
                playersPendingAction = emptyList(),
                lastRaiseSize = 100
            )
        }
    }



    /**
     * TC05 — Blank player IDs rejected
     *
     * Scenario A:
     * - contributions contains a blank player ID.
     * - All other fields are valid.
     *
     * Scenario B:
     * - playersPendingAction contains a blank player ID.
     * - All other fields are valid.
     *
     * Verify:
     * - Both constructors throw IllegalArgumentException.
     */
    @Test
    fun blankPlayerIdsRejected() {
        assertFailsWith<IllegalArgumentException> {
            BettingRoundState(
                currentBet = 100,
                contributions = mapOf("  " to 100, "Bob" to 100),
                playersPendingAction = listOf("Alice"),
                lastRaiseSize = 100
            )
        }

        assertFailsWith<IllegalArgumentException> {
            BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = listOf("   "),
                lastRaiseSize = 100
            )
        }
    }


    /**
     * TC06 — Duplicate pending player IDs rejected
     *
     * 1. Create a BettingRoundState.
     * 2. Set playersPendingAction to:
     *    ["Alice", "Bob", "Alice"]
     * 3. Keep all other fields valid.
     *
     * Verify:
     * - Constructor throws IllegalArgumentException.
     */
    @Test
    fun duplicatePendingPlayerIdsRejected() {
        assertFailsWith<IllegalArgumentException> {
            BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = listOf("Alice", "Bob", "Alice"),
                lastRaiseSize = 100
            )
        }
    }


    /**
     * TC07 — Negative lastRaiseSize rejected
     *
     * 1. Attempt to create a BettingRoundState.
     * 2. Set lastRaiseSize = -100.
     * 3. Keep all other fields valid.
     *
     * Verify:
     * - Constructor throws IllegalArgumentException.
     */
    @Test
    fun negativeLastRaiseSizeRejected() {
        assertFailsWith<IllegalArgumentException> {
            BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = listOf("Alice", "Bob"),
                lastRaiseSize = -100
            )
        }
    }


    /**
     * TC08 — Data class equality and copy
     *
     * 1. Create a BettingRoundState (original).
     * 2. Create another BettingRoundState with identical values.
     * 3. Verify the two states are equal.
     *
     * 4. Use original.copy() to create a new state,
     *    changing only currentBet from 100 to 300.
     *
     * Verify:
     * - Original and identical state are equal.
     * - Copied state's currentBet is 300.
     * - Original state's currentBet remains 100.
     * - All other properties are unchanged.
     */
    @Test
    fun dataClassEqualityAndCopy() {
        val original = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        val reference = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        val copy = original.copy(currentBet = 300)

        assertEquals(original, reference)
        assertEquals(300, copy.currentBet)
        assertEquals(100, original.currentBet)
        assertEquals(original.contributions, copy.contributions)
        assertEquals(original.playersPendingAction, copy.playersPendingAction)
        assertEquals(original.lastRaiseSize, copy.lastRaiseSize)
    }
}