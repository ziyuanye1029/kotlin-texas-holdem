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
//    @Test
//    fun cannotCheckWhenPlayerMissingFromContributions() {
//        val round = BettingRoundState(
//            currentBet = 0,
//            contributions = mapOf("Bob" to 0),
//            playersPendingAction = listOf("Alice", "Bob"),
//            lastRaiseSize = 0
//        )
//        assertFalse(BettingRules.canCheck(state = round, playerId = "Alice"))
//    }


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


    /**
     * canCall — TC01
     *
     * Given:
     * - currentBet = 300
     * - Alice contribution = 100
     * - Bob contribution = 300
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     *
     * When:
     * - canCall(round, "Alice")
     *
     * Then:
     * - Returns true.
     */
    @Test
    fun currentPlayerCanCallWhenFacingBet() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        assertTrue(BettingRules.canCall(round, "Alice"))
    }


    /**
     * canCall — TC02
     *
     * Given:
     * - currentBet = 300
     * - Alice contribution = 300
     * - Bob contribution = 300
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 200
     *
     * When:
     * - canCall(round, "Alice")
     *
     * Then:
     * - Returns false.
     */
    @Test
    fun cannotCallWhenAlreadyMatched() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 300, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        assertFalse(BettingRules.canCall(round, "Alice"))
    }


    /**
     * canCall — TC03
     *
     * Given:
     * - currentBet = 300
     * - Alice contribution = 100
     * - Bob contribution = 100
     * - Charlie contribution = 300
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 200
     *
     * When:
     * - canCall(round, "Bob")
     *
     * Then:
     * - Returns false.
     */
    @Test
    fun cannotCallOutOfTurn() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 100, "Charlie" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 200
        )

        assertFalse(BettingRules.canCall(round, "Bob"))
    }


    /**
     * canCall — TC04
     *
     * Given:
     * - currentBet = 300
     * - contributions = {"Bob": 300}
     * - playersPendingAction = ["Alice"]
     * - lastRaiseSize = 200
     *
     * When:
     * - canCall(round, "Alice")
     *
     * Then:
     * - Returns false.
     * - No exception is thrown.
     */
//    @Test
//    fun cannotCallWhenPlayerMissingFromContributions() {
//        val round = BettingRoundState(
//            currentBet = 300,
//            contributions = mapOf("Bob" to 300),
//            playersPendingAction = listOf("Alice"),
//            lastRaiseSize = 200
//        )
//
//        assertFalse(BettingRules.canCall(round, "Alice"))
//    }

    /**
     * TC05 — Cannot call when pending action queue is empty
     *
     * Given:
     * - currentBet = 300
     * - Alice contribution = 300
     * - Bob contribution = 300
     * - playersPendingAction = emptyList()
     * - lastRaiseSize = 200
     *
     * When:
     * - canCall(round, "Alice")
     *
     * Then:
     * - Returns false.
     */
    @Test
    fun cannotCallWhenPendingQueueIsEmpty() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 300, "Bob" to 300),
            playersPendingAction = emptyList(),
            lastRaiseSize = 200
        )

        assertFalse(BettingRules.canCall(round, "Alice"))
    }

    /**
     * canBet — TC01
     *
     * Given:
     * - currentBet = 0
     * - Alice contribution = 0
     * - Bob contribution = 0
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     *
     * When:
     * - canBet(round, "Alice", amount = 100, minimumBet = 10)
     *
     * Then:
     * - Returns true.
     */
    @Test
    fun currentPlayerCanBetWhenNoExistingBet() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertTrue(BettingRules.canBet(round, "Alice", 100, 10))
    }


    /**
     * canBet — TC02
     *
     * Given:
     * - currentBet = 0
     * - Alice contribution = 0
     * - Bob contribution = 0
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     *
     * When:
     * - canBet(round, "Bob", amount = 100, minimumBet = 10)
     *
     * Then:
     * - Returns false.
     */
    @Test
    fun cannotBetOutOfTurn() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertFalse(BettingRules.canBet(round, "Bob", 100, 10))
    }


    /**
     * canBet — TC03
     *
     * Given:
     * - currentBet = 100
     * - Alice contribution = 0
     * - Bob contribution = 100
     * - playersPendingAction = [Alice]
     * - lastRaiseSize = 100
     *
     * When:
     * - canBet(round, "Alice", amount = 200, minimumBet = 10)
     *
     * Then:
     * - Returns false.
     */
    @Test
    fun cannotBetWhenBetAlreadyExists() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 100
        )

        assertFalse(BettingRules.canBet(round, "Alice", 200, 10))
    }


    /**
     * canBet — TC04
     *
     * Given:
     * - currentBet = 0
     * - Alice contribution = 0
     * - Bob contribution = 0
     * - playersPendingAction = [Alice, Bob]
     * - lastRaiseSize = 0
     *
     * When:
     * - canBet(round, "Alice", amount = 5, minimumBet = 10)
     *
     * Then:
     * - Returns false.
     */
    @Test
    fun cannotBetBelowMinimum() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 0
        )

        assertFalse(BettingRules.canBet(round, "Alice", 5, 10))
    }


    /**
     * canBet — TC05
     *
     * Given:
     * - A valid BettingRoundState
     * - Alice is the current player
     * - currentBet = 0
     *
     * When:
     * - canBet(round, "Alice", amount = 100, minimumBet = 0)
     * - canBet(round, "Alice", amount = 100, minimumBet = -10)
     *
     * Then:
     * - Both calls throw IllegalArgumentException.
     */
    @Test
    fun invalidMinimumBetRejected() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 0
        )

        assertFailsWith<IllegalArgumentException> {
            BettingRules.canBet(round, "Alice", 100, 0)
        }

        assertFailsWith<IllegalArgumentException> {
            BettingRules.canBet(round, "Alice", 100, -10)
        }
    }


    /**
     * calculateMinimumRaiseTo — TC01
     *
     * Given:
     * - currentBet = 300
     * - lastRaiseSize = 200
     *
     * When:
     * - calculateMinimumRaiseTo(round)
     *
     * Then:
     * - Returns 500
     */
    @Test
    fun calculateMinimumRaiseToReturnsCorrectAmount() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )
        assertEquals(500, BettingRules.calculateMinimumRaiseTo(round))
    }


    /**
     * calculateMinimumRaiseTo — TC02
     *
     * Given:
     * - currentBet = 100
     * - lastRaiseSize = 100
     * - Alice contribution = 100
     * - Bob contribution = 0
     * - playersPendingAction = [Bob]
     *
     * When:
     * - calculateMinimumRaiseTo(round)
     *
     * Then:
     * - Returns 200
     */
    @Test
    fun calculateMinimumRaiseToAfterInitialBet() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 0),
            playersPendingAction = listOf("Bob"),
            lastRaiseSize = 100
        )
        assertEquals(200, BettingRules.calculateMinimumRaiseTo(round))
    }


    /**
     * calculateMinimumRaiseTo — TC03
     *
     * Given:
     * - currentBet = 0
     * - lastRaiseSize = 0
     * - Alice contribution = 0
     * - Bob contribution = 0
     *
     * When:
     * - calculateMinimumRaiseTo(round)
     *
     * Then:
     * - Throws IllegalArgumentException
     */
    @Test
    fun cannotCalculateMinimumRaiseWithoutExistingBet() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 0
        )
        assertFailsWith<IllegalArgumentException> {
            BettingRules.calculateMinimumRaiseTo(round)
        }
    }


    /**
     * calculateMinimumRaiseTo — TC04
     *
     * Given:
     * - currentBet = 100
     * - lastRaiseSize = 0
     * - Alice contribution = 100
     * - Bob contribution = 0
     * - playersPendingAction = [Bob]
     *
     * When:
     * - calculateMinimumRaiseTo(round)
     *
     * Then:
     * - Throws IllegalArgumentException
     */
    @Test
    fun cannotCalculateMinimumRaiseWithoutLastRaiseSize() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 0),
            playersPendingAction = listOf("Bob"),
            lastRaiseSize = 0
        )
        assertFailsWith<IllegalArgumentException> {
            BettingRules.calculateMinimumRaiseTo(round)
        }
    }


    /**
     * canRaise — TC01
     *
     * Given:
     * - currentBet = 300
     * - lastRaiseSize = 200
     * - Alice is the current player
     *
     * When:
     * - canRaise(round, "Alice", toAmount = 500)
     *
     * Then:
     * - Returns true
     */
    @Test
    fun canRaiseToExactMinimum() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        assertTrue(BettingRules.canRaise(round, "Alice", 500))
    }


    /**
     * canRaise — TC02
     *
     * Given:
     * - currentBet = 300
     * - lastRaiseSize = 200
     * - Alice is the current player
     *
     * When:
     * - canRaise(round, "Alice", toAmount = 700)
     *
     * Then:
     * - Returns true
     */
    @Test
    fun canRaiseAboveMinimum() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 200
        )

        assertTrue(BettingRules.canRaise(round, "Alice", 700))
    }


    /**
     * canRaise — TC03
     *
     * Given:
     * - currentBet = 300
     * - lastRaiseSize = 200
     * - Alice is the current player
     * - Bob is waiting
     *
     * When:
     * - canRaise(round, "Bob", toAmount = 700)
     *
     * Then:
     * - Returns false
     */
    @Test
    fun cannotRaiseOutOfTurn() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 200
        )

        assertFalse(BettingRules.canRaise(round, "Bob", 700))
    }


    /**
     * canRaise — TC04
     *
     * Given:
     * - currentBet = 0
     * - lastRaiseSize = 0
     * - Alice is the current player
     *
     * When:
     * - canRaise(round, "Alice", toAmount = 500)
     *
     * Then:
     * - Returns false
     */
    @Test
    fun cannotRaiseWithoutExistingBet() {
        val round = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertFalse(BettingRules.canRaise(round, "Alice", 500))
    }

    /**
     * canRaise — TC05
     *
     * Given:
     * - currentBet = 300
     * - lastRaiseSize = 200
     * - Alice is the current player
     *
     * When:
     * - canRaise(round, "Alice", toAmount = 400)
     *
     * Then:
     * - Returns false
     */
    @Test
    fun cannotRaiseBelowMinimum() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 200
        )

        assertFalse(BettingRules.canRaise(round, "Alice", 400))
    }

    /**
     * canRaise — TC06
     *
     * Given:
     * - currentBet = 300
     * - lastRaiseSize = 0
     * - Alice is the current player
     *
     * When:
     * - canRaise(round, "Alice", toAmount = 500)
     *
     * Then:
     * - Throws IllegalArgumentException
     */
    @Test
    fun cannotRaiseWithoutLastRaiseSize() {
        val round = BettingRoundState(
            currentBet = 300,
            contributions = mapOf("Alice" to 100, "Bob" to 300),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 0
        )

        assertFailsWith<IllegalArgumentException>{
            BettingRules.canRaise(round, "Alice", 500)
        }
    }

    /**
     * canFold — TC01
     * Current player can fold when facing a bet.
     */
    @Test
    fun currentPlayerCanFold() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice"),
            lastRaiseSize = 100
        )

        assertTrue(BettingRules.canFold(round, "Alice"))
    }

    /**
     * canFold — TC02
     * Player cannot fold out of turn.
     */
    @Test
    fun cannotFoldOutOfTurn() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 0, "Bob" to 100),
            playersPendingAction = listOf("Alice", "Bob"),
            lastRaiseSize = 100
        )

        assertFalse(BettingRules.canFold(round, "Bob"))
    }

    /**
     * canFold — TC03
     * No player can fold when the action queue is empty.
     */
    @Test
    fun cannotFoldWhenNoPendingPlayer() {
        val round = BettingRoundState(
            currentBet = 100,
            contributions = mapOf("Alice" to 100, "Bob" to 100),
            playersPendingAction = emptyList(),
            lastRaiseSize = 100
        )

        assertFalse(BettingRules.canFold(round, "Alice"))
    }



}