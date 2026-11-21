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


    /**
     * applyCall — TC01: Valid CALL updates contribution and advances turn
     *
     * Case:
     * - Alice has contributed 100 chips.
     * - The current highest bet is 300 chips.
     * - Alice calls to match the current bet.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 200
     *
     * When:
     * - BettingEngine.applyCall(state, "Alice")
     *
     * Then (Expected Output):
     * - Alice contribution = 300
     * - Bob contribution = 300 (unchanged)
     * - currentBet = 300 (unchanged)
     * - lastRaiseSize = 200 (unchanged)
     * - playersPendingAction = [Bob]
     * - currentPlayerId = "Bob"
     * - Original state remains unchanged
     */
    @Test
    fun applyCallUpdatesContributionAndAdvancesTurn() {
        // Arrange: Create the initial betting round state
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 200
        )
        // Act: Alice calls the current bet
        val updatedState = BettingEngine.applyCall(state = state, playerId = "Alice")

        // Assert: Verify the updated state and original state
        assertEquals(300, updatedState.contributions["Alice"])
        assertEquals(300, updatedState.contributions["Bob"])
        assertEquals(listOf("Bob"), updatedState.playersPendingAction)
        assertEquals("Bob", updatedState.currentPlayerId)
        assertEquals(200, updatedState.lastRaiseSize)
        assertEquals(300, updatedState.currentBet)
        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }


    /**
     * applyCall — TC02: Last pending player calls
     *
     * Case:
     * - Alice is the last player waiting to act.
     * - Alice calls to match the current highest bet.
     * - The betting round has no remaining pending actions.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     *
     * When:
     * - BettingEngine.applyCall(state, "Alice")
     *
     * Then (Expected Output):
     * - Alice contribution = 300
     * - Bob contribution = 300 (unchanged)
     * - playersPendingAction = []
     * - currentPlayerId = null
     * - currentBet = 300 (unchanged)
     * - lastRaiseSize = 200 (unchanged)
     */
    @Test
    fun applyCallCompletesPendingActions() {
        // Arrange: Create a state with only Alice pending
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )
        // Act: Alice calls the remaining 200 chips
        val updatedState = BettingEngine.applyCall(state = state, playerId = "Alice")

        // Assert: Verify contributions and the empty action queue
        assertEquals(300, updatedState.contributions["Alice"])
        assertEquals(300, updatedState.contributions["Bob"])
        assertEquals(emptyList(), updatedState.playersPendingAction)
        assertNull( updatedState.currentPlayerId)
        assertEquals(200, updatedState.lastRaiseSize)
        assertEquals(300, updatedState.currentBet)
    }


    /**
     * applyCall — TC03: Reject CALL when contribution already matches current bet
     *
     * Case:
     * - Alice has already matched the highest bet.
     * - Alice attempts to CALL instead of CHECK.
     * - The engine must reject the invalid action.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=300, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     *
     * When:
     * - BettingEngine.applyCall(state, "Alice")
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original BettingRoundState remains unchanged
     */
    @Test
    fun applyCallRejectsWhenAlreadyMatched() {
        // Arrange: Create a state where Alice has matched the current bet
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 300, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        // Act & Assert: CALL must be rejected
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyCall(state = state, playerId = "Alice")
        }

        // Assert: Original state remains unchanged
        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 300, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }


    /**
     * applyCall — TC04: Reject CALL when it is not the player's turn
     *
     * Case:
     * - Bob needs to call the current bet.
     * - Alice is the current player.
     * - Bob attempts to CALL out of turn.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=100, Charlie=300}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 200
     *
     * When:
     * - BettingEngine.applyCall(state, "Bob")
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original BettingRoundState remains unchanged
     */
    @Test
    fun applyCallRejectsOutOfTurn() {
        // Arrange: Create a betting round where Alice acts before Bob
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 100, "Charlie" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 200
        )
        // Act & Assert: Bob cannot call out of turn
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyCall(state = state, playerId = "Bob")
        }

        // Assert: Original state remains unchanged
        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 100, "Charlie" to 300), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)


        /**
         * applyBet — TC01: BET after a previous CHECK
         *
         * Case:
         * - Alice checks first.
         * - Bob bets 100 chips.
         * - Charlie and David have not acted yet.
         * - Alice must get another turn to respond to Bob's bet.
         *
         * Given (Input):
         * - currentBet = 0
         * - contributions = {Alice=0, Bob=0, Charlie=0, David=0}
         * - playersPendingAction = [Bob, Charlie, David]
         * - lastRaiseSize = 0
         * - activePlayerIdsInOrder = [Alice, Bob, Charlie, David]
         * - minimumBet = 10
         *
         * When:
         * - BettingEngine.applyBet(state, "Bob", 100, 10, activePlayerIdsInOrder)
         *
         * Then (Expected Output):
         * - currentBet = 100
         * - contributions["Bob"] = 100
         * - Other contributions remain 0
         * - lastRaiseSize = 100
         * - playersPendingAction = [Charlie, David, Alice]
         * - currentPlayerId = "Charlie"
         * - Original state remains unchanged
         */
        @Test
        fun applyBetReopensActionForPreviousCheckers() {
            // Arrange: Create the state after Alice checks
            val state = BettingRoundState(
                currentBet = 0,
                contributions = mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 0),
                playersPendingAction = listOf("Bob", "Charlie", "David"),
                lastRaiseSize = 0
            )

            val activePlayersInOrder = listOf("Alice", "Bob", "Charlie", "David")
            // Act: Bob bets 100 chips
            val updatedState = BettingEngine.applyBet(state = state, playerId = "Bob", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)

            // Assert: Verify contributions, bet amount,
            //         action order, and original state
            assertEquals(100, updatedState.currentBet)
            assertEquals(100, updatedState.contributions["Bob"])
            assertEquals(100, updatedState.lastRaiseSize)
            assertEquals(listOf("Charlie", "David", "Alice"), updatedState.playersPendingAction)
            assertEquals("Charlie", updatedState.currentPlayerId)
            assertEquals(
                mapOf("Alice" to 0, "Bob" to 100, "Charlie" to 0, "David" to 0),
                updatedState.contributions
            )
            assertEquals(0, state.currentBet)
            assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 0), state.contributions)
            assertEquals(listOf("Bob", "Charlie", "David"), state.playersPendingAction)
            assertEquals(0, state.lastRaiseSize)
        }

    }


    /**
     * applyBet — TC02: First player bets immediately
     *
     * Case:
     * - Alice is the first player to act.
     * - Alice bets 100 chips without any previous CHECK.
     * - Bob, Charlie, and David must respond in order.
     *
     * Given (Input):
     * - currentBet = 0
     * - contributions = {Alice=0, Bob=0, Charlie=0, David=0}
     * - playersPendingAction = [Alice, Bob, Charlie, David]
     * - lastRaiseSize = 0
     * - activePlayerIdsInOrder = [Alice, Bob, Charlie, David]
     * - minimumBet = 10
     *
     * When:
     * - BettingEngine.applyBet(state, "Alice", 100, 10, activePlayerIdsInOrder)
     *
     * Then (Expected Output):
     * - currentBet = 100
     * - contributions = {Alice=100, Bob=0, Charlie=0, David=0}
     * - lastRaiseSize = 100
     * - playersPendingAction = [Bob, Charlie, David]
     * - currentPlayerId = "Bob"
     * - Original state remains unchanged
     */
    @Test
    fun applyBetByFirstPlayerPreservesActionOrder() {
        // Arrange: Create the initial betting round state
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 0),
            playersPendingAction = listOf("Alice", "Bob", "Charlie", "David"),
            lastRaiseSize = 0
        )

        // Act: Alice bets 100 chips
        val activePlayersInOrder = listOf("Alice", "Bob", "Charlie", "David")
        val updatedState = BettingEngine.applyBet(state = state, playerId = "Alice", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)

        // Assert: Verify the updated state and original state
        assertEquals(100, updatedState.currentBet)
        assertEquals(100, updatedState.contributions["Alice"])
        assertEquals(100, updatedState.lastRaiseSize)
        assertEquals(listOf("Bob", "Charlie", "David"), updatedState.playersPendingAction)
        assertEquals("Bob", updatedState.currentPlayerId)
        assertEquals(
            mapOf("Alice" to 100, "Bob" to 0, "Charlie" to 0, "David" to 0),
            updatedState.contributions
        )

        assertEquals(0, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 0), state.contributions)
        assertEquals(listOf("Alice", "Bob", "Charlie", "David"), state.playersPendingAction)
        assertEquals(0, state.lastRaiseSize)
    }



    /**
     * applyBet — TC03: Last player bets after everyone else checks
     *
     * Case:
     * - Alice, Bob, and Charlie have already checked.
     * - David is the last player to act.
     * - David bets 100 chips.
     * - Action must wrap around to Alice.
     *
     * Given (Input):
     * - currentBet = 0
     * - contributions = {Alice=0, Bob=0, Charlie=0, David=0}
     * - playersPendingAction = [David]
     * - lastRaiseSize = 0
     * - activePlayerIdsInOrder = [Alice, Bob, Charlie, David]
     * - minimumBet = 10
     *
     * When:
     * - BettingEngine.applyBet(state, "David", 100, 10, activePlayerIdsInOrder)
     *
     * Then (Expected Output):
     * - currentBet = 100
     * - contributions = {Alice=0, Bob=0, Charlie=0, David=100}
     * - lastRaiseSize = 100
     * - playersPendingAction = [Alice, Bob, Charlie]
     * - currentPlayerId = "Alice"
     * - Original state remains unchanged
     */
    @Test
    fun applyBetByLastPlayerWrapsActionOrder() {
        // Arrange: Create the state after three players check
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 0),
            playersPendingAction = listOf("David"),
            lastRaiseSize = 0
        )

        // Act: David bets 100 chips
        val activePlayersInOrder = listOf("Alice", "Bob", "Charlie", "David")
        val updatedState = BettingEngine.applyBet(state = state, playerId = "David", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)

        // Assert: Verify the updated state and original state
        assertEquals(100, updatedState.currentBet)
        assertEquals(100, updatedState.contributions["David"])
        assertEquals(100, updatedState.lastRaiseSize)
        assertEquals(listOf("Alice","Bob", "Charlie"), updatedState.playersPendingAction)
        assertEquals("Alice", updatedState.currentPlayerId)
        assertEquals(
            mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 100),
            updatedState.contributions
        )

        assertEquals(0, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0, "David" to 0), state.contributions)
        assertEquals(listOf("David"), state.playersPendingAction)
        assertEquals(0, state.lastRaiseSize)
    }

    /**
     * applyBet — TC04: Reject a bet below the minimum amount
     *
     * Case:
     * - Alice is the current player.
     * - No player has placed a bet in this round.
     * - Alice attempts to bet 5 chips.
     * - The minimum allowed bet is 10 chips.
     *
     * Given (Input):
     * - currentBet = 0
     * - contributions = {Alice=0, Bob=0}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     * - activePlayerIdsInOrder = [Alice, Bob]
     * - amount = 5
     * - minimumBet = 10
     *
     * When:
     * - BettingEngine.applyBet(state, "Alice", 5, 10, activePlayerIdsInOrder)
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original state remains unchanged:
     *   - currentBet = 0
     *   - contributions = {Alice=0, Bob=0}
     *   - playersPendingAction = [Alice, Bob]
     *   - lastRaiseSize = 0
     */
    @Test
    fun applyBetRejectsBelowMinimum() {
        // Arrange: Create a valid betting round with no existing bet
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )
        // Act & Assert: Attempt to bet below the minimum
        val activePlayersInOrder = listOf("Alice", "Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyBet(state = state, playerId = "Alice", amount = 5, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Assert: Original state remains unchanged
        assertEquals(0, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(0, state.lastRaiseSize)
    }


    /**
     * applyBet — TC05: Reject BET out of turn
     *
     * Case:
     * - Alice is the current player.
     * - Bob is waiting for his turn.
     * - Bob attempts to BET 100 chips.
     * - The bet amount satisfies the minimum requirement.
     *
     * Given (Input):
     * - currentBet = 0
     * - contributions = {Alice=0, Bob=0}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     * - activePlayerIdsInOrder = [Alice, Bob]
     * - amount = 100
     * - minimumBet = 10
     *
     * When:
     * - BettingEngine.applyBet(state, "Bob", 100, 10, activePlayerIdsInOrder)
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original state remains unchanged:
     *   - currentBet = 0
     *   - contributions = {Alice=0, Bob=0}
     *   - playersPendingAction = [Alice, Bob]
     *   - lastRaiseSize = 0
     */
    @Test
    fun applyBetRejectsOutOfTurn() {
        // Arrange: Create a betting round where Alice acts first
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        // Act & Assert: Bob attempts to bet out of turn
        val activePlayersInOrder = listOf("Alice", "Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyBet(state = state, playerId = "Bob", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Assert: Original state remains unchanged
        assertEquals(0, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(0, state.lastRaiseSize)
    }

    /**
     * applyBet — TC06: Reject duplicate active player IDs
     *
     * Case:
     * - Alice is the current player.
     * - Alice attempts a valid BET of 100 chips.
     * - The active player list contains Bob twice.
     * - The engine must reject the invalid player list.
     *
     * Given (Input):
     * - currentBet = 0
     * - contributions = {Alice=0, Bob=0}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     * - activePlayerIdsInOrder = [Alice, Bob, Bob]
     * - amount = 100
     * - minimumBet = 10
     *
     * When:
     * - BettingEngine.applyBet(state, "Alice", 100, 10, activePlayerIdsInOrder)
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original state remains unchanged
     */
    @Test
    fun applyBetRejectsDuplicateActivePlayers() {
        // Arrange: Create a valid betting round
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        // Act & Assert: Attempt BET with duplicate player IDs
        val activePlayersInOrder = listOf("Alice", "Bob", "Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyBet(state = state, playerId = "Alice", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Assert: Original state remains unchanged
        assertEquals(0, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(0, state.lastRaiseSize)
    }


    /**
     * applyBet — TC07: Reject invalid active player lists
     *
     * Case:
     * - Alice is the current player and attempts a valid BET.
     * - Scenario A: The active player list excludes Alice.
     * - Scenario B: The active player list contains an unknown player.
     *
     * Given (Input):
     * - currentBet = 0
     * - contributions = {Alice=0, Bob=0}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     * - amount = 100
     * - minimumBet = 10
     *
     * Scenario A:
     * - activePlayerIdsInOrder = [Bob]
     *
     * Scenario B:
     * - activePlayerIdsInOrder = [Alice, Bob, Charlie]
     *
     * When:
     * - BettingEngine.applyBet(state, "Alice", 100, 10, activePlayerIdsInOrder)
     *
     * Then (Expected Output):
     * - Both scenarios throw IllegalArgumentException
     * - Original BettingRoundState remains unchanged
     */
    @Test
    fun applyBetRejectsInvalidActivePlayerLists() {
        // Arrange: Create a valid betting round
        val state = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        // Act & Assert A: Reject a list missing the current player
        val activePlayersInOrder = listOf("Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyBet(state = state, playerId = "Alice", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Act & Assert B: Reject a list containing an unknown player
        val activePlayersInOrder2 = listOf("Alice", "Bob", "Charlie")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyBet(state = state, playerId = "Alice", amount = 100, minimumBet = 10, activePlayerIdsInOrder = activePlayersInOrder2)
        }

        // Assert: Original state remains unchanged
        assertEquals(0, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(0, state.lastRaiseSize)
    }


    /**
     * applyRaise — TC01: Valid minimum RAISE updates betting state
     *
     * Case:
     * - Alice previously bet 100 chips.
     * - Bob raised to 300 chips.
     * - Alice raises to 500 chips.
     * - Bob must respond to Alice's raise.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     * - activePlayerIdsInOrder = [Alice, Bob]
     * - toAmount = 500
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "Alice", 500, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - currentBet = 500
     * - contributions = {Alice=500, Bob=300}
     * - lastRaiseSize = 200
     * - playersPendingAction = [Bob]
     * - currentPlayerId = "Bob"
     * - Original state remains unchanged
     */
    @Test
    fun applyRaiseUpdatesBetAndReopensAction() {
        // Arrange: Create a state where Alice can raise
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        // Act: Alice raises to 500
        val activePlayersInOrder = listOf("Alice", "Bob")
        val updatedState = BettingEngine.applyRaise(state = state, playerId = "Alice", toAmount = 500, activePlayerIdsInOrder = activePlayersInOrder)

        // Assert: Verify new contribution, raise size,
        //         action queue, and original state
        assertEquals(500, updatedState.currentBet)
        assertEquals(mapOf("Alice" to 500, "Bob" to 300), updatedState.contributions)
        assertEquals(listOf("Bob"), updatedState.playersPendingAction)
        assertEquals(200, updatedState.lastRaiseSize)
        assertEquals("Bob", updatedState.currentPlayerId)

        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }


    /**
     * applyRaise — TC02: RAISE above minimum updates lastRaiseSize
     *
     * Case:
     * - Alice previously bet 100 chips.
     * - Bob raised to 300 chips.
     * - Alice raises to 700 chips, above the minimum raise-to amount of 500.
     * - Bob must respond to Alice's raise.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     * - activePlayerIdsInOrder = [Alice, Bob]
     * - toAmount = 700
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "Alice", 700, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - currentBet = 700
     * - contributions = {Alice=700, Bob=300}
     * - lastRaiseSize = 400 (700 - 300)
     * - playersPendingAction = [Bob]
     * - currentPlayerId = "Bob"
     * - Original state remains unchanged
     */
    @Test
    fun applyRaiseAboveMinimumUpdatesLastRaiseSize() {
        // Arrange: Create a state where Alice can raise
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        // Act: Alice raises to 700
        val activePlayersInOrder = listOf("Alice", "Bob")
        val updatedState = BettingEngine.applyRaise(state = state, playerId = "Alice", toAmount = 700, activePlayerIdsInOrder = activePlayersInOrder)

        // Assert: Verify bet amount, contribution,
        //         lastRaiseSize, action queue, and immutability
        assertEquals(700, updatedState.currentBet)
        assertEquals(mapOf("Alice" to 700, "Bob" to 300), updatedState.contributions)
        assertEquals(listOf("Bob"), updatedState.playersPendingAction)
        assertEquals(400, updatedState.lastRaiseSize)
        assertEquals("Bob", updatedState.currentPlayerId)

        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }


    /**
     * applyRaise — TC03: Last player raises and action wraps around
     *
     * Case:
     * - Charlie bets 100 chips.
     * - Alice and Bob have already called 100.
     * - David is the last player waiting to act.
     * - David raises to 300 chips.
     * - Charlie, Alice, and Bob must respond to the raise.
     *
     * Given (Input):
     * - currentBet = 100
     * - contributions = {Alice=100, Bob=100, Charlie=100, David=0}
     * - playersPendingAction = [David]
     * - lastRaiseSize = 100
     * - activePlayerIdsInOrder = [Alice, Bob, Charlie, David]
     * - toAmount = 300
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "David", 300, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=100, Charlie=100, David=300}
     * - lastRaiseSize = 200
     * - playersPendingAction = [Alice, Bob, Charlie]
     * - currentPlayerId = "Alice"
     * - Original state remains unchanged
     */
    @Test
    fun applyRaiseByLastPlayerWrapsActionOrder() {
        // Arrange: Create a state where David is the last pending player
        val state = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 100, "Charlie" to 100, "David" to 0),
            playersPendingAction = listOf("David"),
            lastRaiseSize = 100
        )

        // Act: David raises to 300
        val activePlayersInOrder = listOf("Alice", "Bob", "Charlie", "David")
        val updatedState = BettingEngine.applyRaise(state = state, playerId = "David", toAmount = 300, activePlayerIdsInOrder = activePlayersInOrder)


        // Assert: Verify the updated state, circular action order,
        //         and original state
        assertEquals(300, updatedState.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 100, "Charlie" to 100, "David" to 300), updatedState.contributions)
        assertEquals(listOf("Alice", "Bob", "Charlie"), updatedState.playersPendingAction)
        assertEquals(200, updatedState.lastRaiseSize)
        assertEquals("Alice", updatedState.currentPlayerId)

        assertEquals(100, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 100, "Charlie" to 100, "David" to 0), state.contributions)
        assertEquals(listOf("David"), state.playersPendingAction)
        assertEquals(100, state.lastRaiseSize)
    }


    /**
     * applyRaise — TC04: Reject a raise below the minimum
     *
     * Case:
     * - Alice previously bet 100 chips.
     * - Bob raised to 300 chips.
     * - Alice attempts to raise to 400 chips.
     * - The minimum legal raise-to amount is 500.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     * - activePlayerIdsInOrder = [Alice, Bob]
     * - toAmount = 400
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "Alice", 400, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original BettingRoundState remains unchanged:
     *   - currentBet = 300
     *   - contributions = {Alice=100, Bob=300}
     *   - playersPendingAction = [Alice]
     *   - lastRaiseSize = 200
     */
    @Test
    fun applyRaiseRejectsBelowMinimum() {
        // Arrange: Create a state where minimum raise-to is 500
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        // Act & Assert: Attempt to raise to only 400
        val activePlayersInOrder = listOf("Alice", "Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyRaise(state = state, playerId = "Alice", toAmount = 400, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Assert: Original state remains unchanged
        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }

    /**
     * applyRaise — TC05: Reject RAISE out of turn
     *
     * Case:
     * - Charlie previously bet 100 chips.
     * - Alice and Bob both need to respond.
     * - Alice is the current player.
     * - Bob attempts to RAISE TO 300 before Alice acts.
     *
     * Given (Input):
     * - currentBet = 100
     * - contributions = {Alice=0, Bob=0, Charlie=100}
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 100
     * - activePlayerIdsInOrder = [Alice, Bob, Charlie]
     * - toAmount = 300
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "Bob", 300, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original BettingRoundState remains unchanged
     */
    @Test
    fun applyRaiseRejectsOutOfTurn() {
        // Arrange: Create a state where Alice must act before Bob
        val state = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 100),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 100
        )

        // Act & Assert: Bob attempts to raise out of turn
        val activePlayersInOrder = listOf("Alice", "Bob", "Charlie")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyRaise(state = state, playerId = "Bob", toAmount = 300, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Assert: Original state remains unchanged
        assertEquals(100, state.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 100), state.contributions)
        assertEquals(listOf("Alice", "Bob"), state.playersPendingAction)
        assertEquals(100, state.lastRaiseSize)
    }


    /**
     * applyRaise — TC06: Reject duplicate active player IDs
     *
     * Case:
     * - Alice is the current player.
     * - Bob has already raised to 300 chips.
     * - Alice attempts a legal RAISE TO 500.
     * - The active player list incorrectly contains Bob twice.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     * - activePlayerIdsInOrder = [Alice, Bob, Bob]
     * - toAmount = 500
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "Alice", 500, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - Throws IllegalArgumentException
     * - Original BettingRoundState remains unchanged
     */
    @Test
    fun applyRaiseRejectsDuplicateActivePlayers() {
        // Arrange: Create a state where Alice can legally raise
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        // Act & Assert: Raise with duplicate active player IDs
        val activePlayersInOrder = listOf("Alice", "Bob", "Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyRaise(state = state, playerId = "Alice", toAmount = 500, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Assert: Original state remains unchanged
        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }


    /**
     * applyRaise — TC07: Reject invalid active player lists
     *
     * Case:
     * - Alice is the current player.
     * - Bob has already raised to 300 chips.
     * - Alice attempts a legal RAISE TO 500.
     * - The active player list is invalid.
     *
     * Given (Input):
     * - currentBet = 300
     * - contributions = {Alice=100, Bob=300}
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     * - toAmount = 500
     *
     * Scenario A:
     * - activePlayerIdsInOrder = [Bob]
     * - Alice is missing from the active player list.
     *
     * Scenario B:
     * - activePlayerIdsInOrder = [Alice, Bob, Charlie]
     * - Charlie does not exist in contributions.
     *
     * When:
     * - BettingEngine.applyRaise(
     *       state, "Alice", 500, activePlayerIdsInOrder
     *   )
     *
     * Then (Expected Output):
     * - Both scenarios throw IllegalArgumentException.
     * - Original BettingRoundState remains unchanged.
     */
    @Test
    fun applyRaiseRejectsInvalidActivePlayerLists() {
        // Arrange: Create a valid betting round
        val state = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        // Act & Assert A: Reject list missing the current player
        val activePlayersInOrder = listOf("Bob")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyRaise(state = state, playerId = "Alice", toAmount = 500, activePlayerIdsInOrder = activePlayersInOrder)
        }

        // Act & Assert B: Reject list containing an unknown player
        val activePlayersInOrder2 = listOf("Alice", "Bob", "Charlie")
        assertFailsWith<IllegalArgumentException> {
            BettingEngine.applyRaise(state = state, playerId = "Alice", toAmount = 500, activePlayerIdsInOrder = activePlayersInOrder2)
        }

        // Assert: Original state remains unchanged
        assertEquals(300, state.currentBet)
        assertEquals(mapOf("Alice" to 100, "Bob" to 300), state.contributions)
        assertEquals(listOf("Alice"), state.playersPendingAction)
        assertEquals(200, state.lastRaiseSize)
    }

}