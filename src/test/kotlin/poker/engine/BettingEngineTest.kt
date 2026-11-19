package poker.engine

import poker.model.BettingRoundState
import kotlin.test.*

class BettingEngineTest {
    /**
     * applyCheck — TC01
     *
     * Given:
     * - Alice and Bob are waiting to act
     * - currentBet = 0
     * - Both players have contributed 0
     *
     * When:
     * - Alice checks
     *
     * Then:
     * - Bob becomes the current player
     * - Other betting fields remain unchanged
     * - Original state remains unchanged
     */
    @Test
    fun applyCheckAdvancesToNextPlayer() {
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        val updatedState = BettingEngine.applyCheck(state = state, playerId = "Alice")

        assertEquals("Bob", updatedState.currentPlayerId)
        assertEquals(
            listOf("Bob"),
            updatedState.playersPendingAction
        )
        assertEquals(state.currentBet, updatedState.currentBet)
        assertEquals(state.contributions, updatedState.contributions)
        assertEquals(state.lastRaiseSize, updatedState.lastRaiseSize)
        assertEquals("Alice", state.currentPlayerId)
    }


    /**
     * applyCheck — TC02
     *
     * Given:
     * - playersPendingAction = [Alice]
     * - currentBet = 0
     * - Alice contribution = 0
     *
     * When:
     * - Alice checks
     *
     * Then:
     * - playersPendingAction becomes empty
     * - currentPlayerId becomes null
     */
    @Test
    fun applyCheckCompletesPendingActions() {
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 0
        )

        val updatedState = BettingEngine.applyCheck(state, "Alice")
        assertEquals(emptyList(), updatedState.playersPendingAction)
        assertNull( updatedState.currentPlayerId)
    }


    /**
     * applyCheck — TC03
     *
     * Given:
     * - currentBet = 100
     * - Alice contribution = 0
     * - Bob contribution = 100
     * - Alice is the current player
     *
     * When:
     * - Alice attempts to CHECK
     *
     * Then:
     * - Throws IllegalArgumentException
     */
    @Test
    fun applyCheckRejectsWhenFacingBet() {
        val state = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 100
        )

        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyCheck(state, "Alice")
        }
    }


    /**
     * applyCheck — TC04
     *
     * Given:
     * - currentBet = 0
     * - Both players have contributed 0
     * - playersPendingAction = [Alice, Bob]
     *
     * When:
     * - Bob attempts to CHECK
     *
     * Then:
     * - Throws IllegalArgumentException
     */
    @Test
    fun applyCheckRejectsOutOfTurn() {
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyCheck(state, "Bob")
        }
    }


    /**
     * applyFold — TC01
     * Current player folds and is removed from the pending queue.
     */
    @Test
    fun applyFoldRemovesCurrentPlayer() {
        val state = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 100
        )

        val updatedState = BettingEngine.applyFold(state, "Alice")

        assertEquals(listOf("Bob"), updatedState.playersPendingAction)
        assertEquals("Bob", updatedState.currentPlayerId)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
    }

    /**
     * applyFold — TC02
     * Folding does not erase chips already contributed.
     */
    @Test
    fun applyFoldPreservesContributions() {
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        val updatedState = BettingEngine.applyFold(state, "Alice")

        assertEquals(100, updatedState.contributions["Alice"])
        assertEquals(state.contributions, updatedState.contributions)
        assertEquals(300, updatedState.currentBet)
        assertEquals(200, updatedState.lastRaiseSize)
        assertTrue(updatedState.playersPendingAction.isEmpty())
    }

    /**
     * applyFold — TC03
     * A player cannot fold out of turn.
     */
    @Test
    fun applyFoldRejectsOutOfTurn() {
        val state = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 100
        )

        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyFold(state, "Bob")
        }

        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
    }

    /**
     * applyFold — TC04
     * Folding is rejected when no player is waiting to act.
     */
    @Test
    fun applyFoldRejectsWhenNoPendingPlayer() {
        val state = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 100),
            playersPendingAction = emptyList(),
            lastRaiseSize = 100
        )

        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyFold(state, "Alice")
        }
    }

}