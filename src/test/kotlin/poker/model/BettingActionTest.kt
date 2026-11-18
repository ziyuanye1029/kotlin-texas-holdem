package poker.model

import kotlin.test.*

class BettingActionTest {

    /**
     * M4.1 — BettingAction Unit Tests
     *
     * TC01 — Valid actions can be created
     * Verify Check, Fold, Call, Bet and Raise
     * can be constructed with valid arguments.
     */
    @Test
    fun validActionsCanBeCreated() {
        val check = BettingAction.Check("Alice")
        val fold = BettingAction.Fold("Alice")
        val call = BettingAction.Call("Alice")
        val bet = BettingAction.Bet("Alice", 500)
        val raise = BettingAction.Raise("Alice", 1000)

        assertEquals("Alice", check.playerId)
        assertEquals("Alice", fold.playerId)
        assertEquals("Alice", call.playerId)
        assertEquals("Alice", bet.playerId)
        assertEquals("Alice", raise.playerId)
        assertEquals(500, bet.amount)
        assertEquals(1000, raise.toAmount)
    }

    /** TC02 — Blank player ID is rejected
     * Verify every action rejects blank playerId.
     */
    @Test
    fun blankPlayerIdIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Check(playerId = " ")
        }
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Fold(playerId = "  ")
        }
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Call(playerId = "     ")
        }
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Bet(playerId = "", amount = 100)
        }
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Raise(playerId = "       ", toAmount = 500)
        }
    }

    /** TC03 — Bet amount must be positive
     * Verify Bet rejects zero and negative amounts.
     */
    @Test
    fun betAmountMustBePositive() {
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Bet(playerId = "Bob", amount = -10)
        }
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Bet(playerId = "Bob", amount = 0)
        }
    }

    /** TC04 — Raise toAmount must be positive
     * Verify Raise rejects zero and negative amounts.
     */
    @Test
    fun raiseToAmountMustBePositive() {
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Raise(playerId = "Bob", toAmount = -60)
        }
        assertFailsWith<IllegalArgumentException> {
            BettingAction.Raise(playerId = "Bob", toAmount = 0)
        }
    }

    /** TC05 — Data class equality
     * Verify two BettingAction.Bet instances
     * with the same playerId and amount are equal.
     */
    @Test
    fun dataClassEquality() {
        assertEquals(BettingAction.Bet(playerId = "Charlie", amount = 100), BettingAction.Bet(playerId = "Charlie", amount = 100))
    }

}