package poker.engine

import poker.model.*
import poker.view.*
import kotlin.test.*

/**
 * M4.5 WS4 — Integration Tests
 *
 * Multi-action, multi-street scenarios that exercise GameEngine + BettingEngine
 * + BettingRules + GameState invariants together.
 *
 * Default fixture (unless a test says otherwise):
 *   Alice (dealer, 1000), Bob (700), Charlie (800), minimumBet = 10
 *   Action order every street: Bob -> Charlie -> Alice
 *
 * Cards are dealt randomly. That is fine: no scenario compares hands
 * (showdown settlement is out of M4.5 scope); we only assert phase,
 * board size, pot, chips, contributions and the pending queue.
 *
 * Priority (most likely to find new bugs): IT-04, IT-07, IT-09, IT-11, IT-17.
 * Tests marked "Overlaps" are already partly covered in GameEngineTest; keep them short.
 */
class GameEngineIntegrationTest {

    // ============================================================
    // Group 1 — Normal play
    // ============================================================

    /*
     * IT-01 — Start simplified hand
     * Overlaps: GameEngineTest Part C TC01–TC03.
     *
     * Given: default 3-player fixture
     * When:  startGame()
     * Then:  phase = PREFLOP, board = 0, pot = 0
     *        queue = [Bob, Charlie, Alice] (dealer-left order, dealer last)
     *        currentBet = 0, every contribution = 0
     *        every player's chips unchanged (no blinds)
     */
    @Test
    fun it01_startSimplifiedHand() {
        val engine = startThreePlayerGame()
        val view = engine.view()

        assertEquals(GamePhase.PREFLOP, view.phase)
        assertEquals(0, view.communityCards.size)
        assertEquals(0, view.pot)
        assertEquals(listOf("Bob", "Charlie", "Alice"), view.pending())

        val round = assertNotNull(view.bettingRoundState)
        assertEquals(0, round.currentBet)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0), round.contributions)

        assertEquals(1000, view.chipsOf("Alice"))
        assertEquals(700, view.chipsOf("Bob"))
        assertEquals(800, view.chipsOf("Charlie"))
    }

    /*
     * IT-02 — CHECK around a street
     *
     * Given: default 3-player fixture, PREFLOP
     * When:  Bob checks, Charlie checks, Alice checks
     * Then:  queue is empty, phase is still PREFLOP, pot = 0
     * When:  advancePhase()
     * Then:  phase = FLOP, board = 3, queue = [Bob, Charlie, Alice] again
     */
    @Test
    fun it02_checkAroundStreet() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Check("Bob"))
        engine.applyAction("Charlie", BettingAction.Check("Charlie"))
        engine.applyAction("Alice", BettingAction.Check("Alice"))

        val endOfPreflop = engine.view()
        assertTrue(endOfPreflop.pending().isEmpty())
        assertEquals(GamePhase.PREFLOP, endOfPreflop.phase)
        assertEquals(0, endOfPreflop.pot)

        engine.advancePhase()

        val flop = engine.view()
        assertEquals(GamePhase.FLOP, flop.phase)
        assertEquals(3, flop.communityCards.size)
        assertEquals(listOf("Bob", "Charlie", "Alice"), flop.pending())
    }

    /*
     * IT-03 — BET -> CALL -> CALL
     *
     * Given: default 3-player fixture, PREFLOP
     * When:  Bob bets 50, Charlie calls, Alice calls
     * Then:  pot = 150
     *        chips: Alice 950, Bob 650, Charlie 750
     *        contributions: all 50, currentBet = 50
     *        queue is empty
     */
    @Test
    fun it03_betCallCall() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.applyAction("Alice", BettingAction.Call("Alice"))

        val view = engine.view()
        assertEquals(150, view.pot)
        assertEquals(950, view.chipsOf("Alice"))
        assertEquals(650, view.chipsOf("Bob"))
        assertEquals(750, view.chipsOf("Charlie"))

        val round = assertNotNull(view.bettingRoundState)
        assertEquals(50, round.currentBet)
        assertEquals(mapOf("Alice" to 50, "Bob" to 50, "Charlie" to 50), round.contributions)
        assertTrue(round.playersPendingAction.isEmpty())
    }

    /*
     * IT-04 — BET -> RAISE -> CALL(s)   [PRIORITY]
     *
     * Given: default 3-player fixture, PREFLOP
     * When:  Bob bets 50, Charlie raises to 150
     * Then:  queue = [Alice, Bob]  (exact order: next to act after Charlie, Bob last)
     *        currentBet = 150
     * When:  Alice calls (pays 150), Bob calls (pays 100 more)
     * Then:  pot = 450, every contribution = 150, queue empty
     *        chips: Alice 850, Bob 550, Charlie 650
     *
     */
    @Test
    fun it04_betRaiseCalls() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Raise(
            "Charlie",
            toAmount = 150
        ))

        val view = engine.view()
        val bettingRound = assertNotNull(view.bettingRoundState)
        assertEquals(150, bettingRound.currentBet)
        assertEquals(listOf("Alice", "Bob"), bettingRound.playersPendingAction)

        engine.applyAction("Alice", BettingAction.Call("Alice"))
        engine.applyAction("Bob", BettingAction.Call("Bob"))

        val afterView = engine.view()
        assertEquals(450, afterView.pot)
        assertEquals(850, afterView.chipsOf("Alice"))
        assertEquals(550, afterView.chipsOf("Bob"))
        assertEquals(650, afterView.chipsOf("Charlie"))
        val afterRound = assertNotNull(afterView.bettingRoundState)
        assertTrue(afterRound.playersPendingAction.isEmpty())
        afterRound.contributions.forEach { (playerId, amount) ->
            assertEquals(150, amount, "contribution of $playerId")
        }
    }

    // ============================================================
    // Group 2 — Folds
    // ============================================================

    /*
     * IT-05 — FOLD with money already invested
     *
     * Given: default 3-player fixture, PREFLOP
     * When:  Bob bets 50, Charlie calls, Alice raises to 150, Bob folds
     * Then:  Bob.hasFolded = true, Bob chips = 650 (his 50 is NOT refunded)
     *        Bob's contribution is still 50, pot = 250
     *        Bob is not in the queue; queue = [Charlie]
     * When:  Charlie calls, advancePhase()
     * Then:  FLOP queue = [Charlie, Alice] (Bob never gets another turn)
     */
    @Test
    fun it05_foldWithMoneyInvested() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.applyAction("Alice", BettingAction.Raise("Alice", toAmount = 150))
        engine.applyAction("Bob", BettingAction.Fold("Bob"))

        val afterFold = engine.view()
        assertTrue(afterFold.players.first { it.id == "Bob" }.hasFolded)
        assertEquals(650, afterFold.chipsOf("Bob")) // his 50 is not refunded
        assertEquals(50, assertNotNull(afterFold.bettingRoundState).contributions.getValue("Bob"))
        assertEquals(250, afterFold.pot)
        assertEquals(listOf("Charlie"), afterFold.pending())

        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.advancePhase()

        assertEquals(listOf("Charlie", "Alice"), engine.view().pending())
    }

    /*
     * IT-06 — Fold-to-one early finish
     * Overlaps: GameEngineTest Part D TC03 (heads-up version).
     *
     * Given: default 3-player fixture, PREFLOP
     * When:  Bob bets 50, Charlie folds, Alice folds
     * Then:  phase = HAND_COMPLETE, bettingRoundState = null
     *        board = 0 (no extra cards dealt)
     *        pot = 50 and Bob chips = 650 (no payout — out of M4.5 scope)
     */
    @Test
    fun it06_foldToOneEarlyFinish() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Fold("Charlie"))
        engine.applyAction("Alice", BettingAction.Fold("Alice"))

        val view = engine.view()
        assertEquals(GamePhase.HAND_COMPLETE, view.phase)
        assertNull(view.bettingRoundState)
        assertEquals(0, view.communityCards.size)
        assertEquals(50, view.pot)
        assertEquals(650, view.chipsOf("Bob")) // no payout in M4.5
    }

    /*
     * IT-18 — Fold before river
     * HAND_COMPLETE allows board size 0 / 3 / 4, not only 5.
     *
     * Case A (FLOP):
     *   Given: default 3-player fixture
     *   When:  all check PREFLOP, advancePhase() to FLOP,
     *          Bob bets 50, Charlie folds, Alice folds
     *   Then:  phase = HAND_COMPLETE, board = 3
     *
     * Case B (TURN):
     *   Same, but check through FLOP too and fold on TURN
     *   Then:  phase = HAND_COMPLETE, board = 4
     *
     */
    @Test
    fun it18_foldOnFlopCompletesWithThreeCards() {
        val engine = startThreePlayerGame()
        engine.checkAroundAndAdvance() // -> FLOP
        foldToBob(engine)

        val view = engine.view()
        assertEquals(GamePhase.HAND_COMPLETE, view.phase)
        assertEquals(3, view.communityCards.size)
    }

    @Test
    fun it18_foldOnTurnCompletesWithFourCards() {
        val engine = startThreePlayerGame()
        repeat(2) { engine.checkAroundAndAdvance() } // -> TURN
        foldToBob(engine)

        val view = engine.view()
        assertEquals(GamePhase.HAND_COMPLETE, view.phase)
        assertEquals(4, view.communityCards.size)
    }

    // ============================================================
    // Group 3 — Multiple streets
    // ============================================================

    /*
     * IT-07 — Multiple streets   [PRIORITY]
     *
     * Given: default 3-player fixture
     * When:  PREFLOP: Bob bets 50, Charlie calls, Alice calls; advancePhase()
     * Then:  FLOP: board = 3, pot = 150
     *        contributions all reset to 0, currentBet = 0
     * When:  FLOP: Bob bets 100, Charlie calls, Alice calls; advancePhase()
     * Then:  TURN: board = 4, pot = 450, contributions reset to 0
     * When:  TURN: all check; advancePhase()
     * Then:  RIVER: board = 5, pot = 450
     *        chips: Alice 850, Bob 550, Charlie 650
     */
    @Test
    fun it07_multipleStreets() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.applyAction("Alice", BettingAction.Call("Alice"))
        engine.advancePhase()

        checkFreshStreet(engine.view(), GamePhase.FLOP, 3, 150)

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 100))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.applyAction("Alice", BettingAction.Call("Alice"))
        engine.advancePhase()

        checkFreshStreet(engine.view(), GamePhase.TURN, 4, 450)

        engine.applyAction("Bob", BettingAction.Check("Bob"))
        engine.applyAction("Charlie", BettingAction.Check("Charlie"))
        engine.applyAction("Alice", BettingAction.Check("Alice"))
        engine.advancePhase()

        val riverView = engine.view()
        assertEquals(GamePhase.RIVER, riverView.phase)
        assertEquals(5, riverView.communityCards.size)
        assertEquals(450, riverView.pot)
        val riverBettingRound = assertNotNull(riverView.bettingRoundState)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0),
            riverBettingRound.contributions)
        assertEquals(850, riverView.chipsOf("Alice"))
        assertEquals(550, riverView.chipsOf("Bob"))
        assertEquals(650, riverView.chipsOf("Charlie"))
    }

    /*
     * IT-08 — River to showdown
     *
     * Given: reach RIVER (check every street, use checkAroundAndAdvance())
     * When:  all check on RIVER
     * Then:  queue empty, phase still RIVER (no auto-advance)
     * When:  advancePhase()
     * Then:  phase = SHOWDOWN, bettingRoundState = null, board = 5
     *        pot and all chips unchanged (no settlement)
     */
    @Test
    fun it08_riverToShowdown() {
        val engine = startThreePlayerGame()
        repeat(3) { engine.checkAroundAndAdvance() } // PREFLOP -> FLOP -> TURN -> RIVER

        engine.applyAction("Bob", BettingAction.Check("Bob"))
        engine.applyAction("Charlie", BettingAction.Check("Charlie"))
        engine.applyAction("Alice", BettingAction.Check("Alice"))

        val endOfRiver = engine.view()
        assertEquals(GamePhase.RIVER, endOfRiver.phase)
        assertTrue(endOfRiver.pending().isEmpty())

        engine.advancePhase()

        val showdown = engine.view()
        assertEquals(GamePhase.SHOWDOWN, showdown.phase)
        assertNull(showdown.bettingRoundState)
        assertEquals(5, showdown.communityCards.size)
        assertEquals(endOfRiver.pot, showdown.pot)
        assertEquals(endOfRiver.players.map { it.chips }, showdown.players.map { it.chips })
    }

    /*
     * IT-17 — Earlier-street money is never re-added   [PRIORITY]
     *
     * Given: default 3-player fixture
     * When:  PREFLOP: Bob bets 50, Charlie calls, Alice calls  (pot 150)
     *        advancePhase()
     * Then:  pot is still exactly 150 (transition must NOT add contributions again)
     * When:  FLOP: Bob bets 100, Charlie calls, Alice calls
     * Then:  pot = 450 (not 600)
     * When:  advancePhase()
     * Then:  pot still 450
     */
    @Test
    fun it17_earlierStreetMoneyNotReAdded() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.applyAction("Alice", BettingAction.Call("Alice"))
        engine.advancePhase()

        checkFreshStreet(engine.view(), GamePhase.FLOP, 3, 150)

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 100))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        engine.applyAction("Alice", BettingAction.Call("Alice"))

        val beforeAdvance = engine.view().pot

        engine.advancePhase()

        assertEquals(beforeAdvance, engine.view().pot)
    }

    // ============================================================
    // Group 4 — All-in / chip exhaustion
    // ============================================================

    /*
     * IT-09 — Exact-chip-exhaustion CALL   [PRIORITY]
     *
     * Given: Alice (dealer, 1000), Bob (700), Charlie (100)
     * When:  Bob bets 100, Charlie calls (now 0 chips)
     * Then:  Charlie chips = 0, Charlie not in queue
     * When:  Alice raises to 300
     * Then:  queue = [Bob] only — Charlie (all-in) is NOT re-queued
     * When:  Bob calls
     * Then:  queue empty, pot = 700
     * When:  advancePhase()
     * Then:  FLOP queue = [Bob, Alice] (Charlie excluded; still 2 eligible)
     *        Charlie.hasFolded = false (still in the hand for showdown)
     */
    @Test
    fun it09_exactChipExhaustionCall() {
        val engine = startThreePlayerGame(charlieChips = 100)

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 100))
        engine.applyAction("Charlie", BettingAction.Call("Charlie"))
        assertEquals(0, engine.view().chipsOf("Charlie"))
        val roundState = assertNotNull(engine.view().bettingRoundState)
        assertEquals(listOf("Alice"), engine.view().pending())

        engine.applyAction("Alice", BettingAction.Raise("Alice", 300))
        assertEquals(listOf("Bob"), engine.view().pending())

        engine.applyAction("Bob", BettingAction.Call("Bob"))
        assertEquals(emptyList(), engine.view().pending())
        assertEquals(700, engine.view().pot)

        engine.advancePhase()
        assertEquals(listOf("Bob", "Alice"), engine.view().pending())
        assertFalse(engine.view().players.first { it.id == "Charlie"}.hasFolded)
    }

    /*
     * IT-10 — Sole funded player, fully matched
     * Overlaps: GameEngineTest Part E TC04 (heads-up). This is the 3-player variant.
     *
     * Given: default 3-player fixture
     * When:  Bob bets 700 (all-in), Charlie folds, Alice calls
     * Then:  only Alice can act (Bob 0 chips, Charlie folded), queue empty
     * When:  advancePhase() x3 with no actions in between
     * Then:  FLOP / TURN / RIVER queues all empty; finally RIVER -> SHOWDOWN works
     */
    @Test
    fun it10_soleFundedPlayerFullyMatched() {
        val engine = startThreePlayerGame()

        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 700))
        engine.applyAction("Charlie", BettingAction.Fold("Charlie"))
        engine.applyAction("Alice", BettingAction.Call("Alice"))

        val endOfPreflop = engine.view()
        assertEquals(0, endOfPreflop.chipsOf("Bob"))
        assertTrue(endOfPreflop.pending().isEmpty())

        listOf(GamePhase.FLOP, GamePhase.TURN, GamePhase.RIVER).forEach { expectedPhase ->
            engine.advancePhase() // no actions in between
            val view = engine.view()
            assertEquals(expectedPhase, view.phase)
            assertTrue(view.pending().isEmpty())
        }

        engine.advancePhase()
        assertEquals(GamePhase.SHOWDOWN, engine.view().phase)
    }

    /*
     * IT-11 — Sole funded player with an outstanding call   [PRIORITY]
     *
     * Given: default 3-player fixture
     * When:  Bob bets 700 (all-in), Charlie folds
     * Then:  Alice is the only funded player, BUT she still owes 700
     *        queue = [Alice] (must NOT be cleared)
     *        advancePhase() throws IllegalStateException
     * When:  Alice calls
     * Then:  queue empty, pot = 1400
     * When:  advancePhase()
     * Then:  FLOP queue empty (now no outstanding wager)
     */
    @Test
    fun it11_soleFundedPlayerWithOutstandingCall() {
        val engine = startThreePlayerGame()
        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 700))
        engine.applyAction("Charlie", BettingAction.Fold("Charlie"))
        assertEquals(listOf("Alice"), engine.view().pending())

        assertRejectedUnchanged<IllegalStateException>(engine) { engine.advancePhase() }
        engine.applyAction("Alice", BettingAction.Call("Alice"))

        assertEquals(emptyList(), engine.view().pending())
        assertEquals(1400, engine.view().pot)

        engine.advancePhase()
        assertEquals(GamePhase.FLOP, engine.view().phase)
        assertTrue( engine.view().pending().isEmpty())
    }


    // ============================================================
    // Group 5 — Illegal operations (state must be unchanged)
    // ============================================================

    /*
     * IT-12 — Insufficient chips / illegal amount
     * Overlaps: GameEngineTest Part D TC11.
     *
     * For each case: snapshot view before, assertFailsWith<IllegalArgumentException>,
     * then assertEquals(beforeView, afterView).
     *   a) Bob (700) bets 800 -> not enough chips
     *   b) Bob bets 5        -> below minimumBet (10)
     *   c) Bob bets 50, Charlie raises to 60 -> below minimum raise-to (100)
     */
    @Test
    fun it12_insufficientChipsOrIllegalAmount() {
        val engine = startThreePlayerGame()

        // a) Bob (700) bets 800 -> not enough chips
        assertRejectedUnchanged<IllegalArgumentException>(engine) {
            engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 800))
        }

        // b) Bob bets 5 -> below minimumBet (10)
        assertRejectedUnchanged<IllegalArgumentException>(engine) {
            engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 5))
        }

        // c) Bob bets 50, Charlie raises to 60 -> below minimum raise-to (100)
        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        assertRejectedUnchanged<IllegalArgumentException>(engine) {
            engine.applyAction("Charlie", BettingAction.Raise("Charlie", toAmount = 60))
        }
    }

    /*
     * IT-13 — Wrong actor / folded actor / unknown ID
     * Overlaps: GameEngineTest Part D TC08–TC10.
     *
     * Given: default 3-player fixture
     *   a) Charlie acts on Bob's turn      -> IllegalArgumentException, state unchanged
     *   b) Bob folds, then Bob acts again  -> IllegalArgumentException, state unchanged
     *   c) "Dave" acts                     -> IllegalArgumentException, state unchanged
     */
    @Test
    fun it13_wrongFoldedOrUnknownActor() {
        val engine = startThreePlayerGame()

        // a) Charlie acts on Bob's turn
        assertRejectedUnchanged<IllegalArgumentException>(engine) {
            engine.applyAction("Charlie", BettingAction.Check("Charlie"))
        }

        // c) unknown player
        assertRejectedUnchanged<IllegalArgumentException>(engine) {
            engine.applyAction("Dave", BettingAction.Check("Dave"))
        }

        // b) Bob folds, then tries to act again
        engine.applyAction("Bob", BettingAction.Fold("Bob"))
        assertRejectedUnchanged<IllegalArgumentException>(engine) {
            engine.applyAction("Bob", BettingAction.Check("Bob"))
        }
    }

    /*
     * IT-14 — Advance while players are pending (mid-street)
     * Overlaps: GameEngineTest Part E TC01 (start of street). This is mid-street.
     *
     * Given: default 3-player fixture
     * When:  Bob bets 50 (Charlie and Alice still owe a response)
     * Then:  advancePhase() throws IllegalStateException
     *        view unchanged (phase PREFLOP, board 0, pot 50)
     */
    @Test
    fun it14_advanceWhilePending() {
        val engine = startThreePlayerGame()
        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))

        assertRejectedUnchanged<IllegalStateException>(engine) {
            engine.advancePhase()
        }

        val view = engine.view()
        assertEquals(GamePhase.PREFLOP, view.phase)
        assertEquals(0, view.communityCards.size)
        assertEquals(50, view.pot)
    }

    /*
     * IT-15 — Terminal phases reject everything
     *
     * SHOWDOWN: reach SHOWDOWN, then
     *   applyAction -> IllegalStateException
     *   advancePhase -> IllegalStateException
     * HAND_COMPLETE: Bob bets 50, Charlie folds, Alice folds, then
     *   applyAction -> IllegalStateException
     *   advancePhase -> IllegalStateException
     */
    @Test
    fun it15_terminalPhasesRejectEverything() {
        // SHOWDOWN
        val showdownEngine = startThreePlayerGame()
        repeat(4) { showdownEngine.checkAroundAndAdvance() }
        assertEquals(GamePhase.SHOWDOWN, showdownEngine.view().phase)

        assertRejectedUnchanged<IllegalStateException>(showdownEngine) {
            showdownEngine.applyAction("Bob", BettingAction.Check("Bob"))
        }
        assertRejectedUnchanged<IllegalStateException>(showdownEngine) {
            showdownEngine.advancePhase()
        }

        // HAND_COMPLETE
        val foldedEngine = startThreePlayerGame()
        foldedEngine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        foldedEngine.applyAction("Charlie", BettingAction.Fold("Charlie"))
        foldedEngine.applyAction("Alice", BettingAction.Fold("Alice"))
        assertEquals(GamePhase.HAND_COMPLETE, foldedEngine.view().phase)

        assertRejectedUnchanged<IllegalStateException>(foldedEngine) {
            foldedEngine.applyAction("Bob", BettingAction.Check("Bob"))
        }
        assertRejectedUnchanged<IllegalStateException>(foldedEngine) {
            foldedEngine.advancePhase()
        }
    }

    /*
     * IT-16 — GameState invariants
     * GameStateTest only covers the M3 invariants; these M4.5 ones were untested.
     *
     * Construct GameState directly (not via GameEngine); each should throw IllegalArgumentException:
     *   a) phase = PREFLOP with bettingRoundState = null
     *   b) phase = HAND_COMPLETE with a non-null bettingRoundState
     *   c) contributions contains an id that is not a player ("Dave")
     *   d) playersPendingAction contains a folded player
     *   e) playersPendingAction contains a player with 0 chips
     */
    @Test
    fun it16_gameStateInvariants() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700),
            PlayerState("Charlie", 800)
        )
        val validRound = BettingRoundState(
            currentBet = 0,
            contributions = mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0),
            playersPendingAction = listOf("Bob", "Charlie", "Alice"),
            lastRaiseSize = 0
        )
        fun state(
            phase: GamePhase = GamePhase.PREFLOP,
            players: List<PlayerState> = listOf(
                PlayerState("Alice", 1000),
                PlayerState("Bob", 700),
                PlayerState("Charlie", 800)
            ),
            round: BettingRoundState? = validRound
        ) = GameState(phase, players, emptyList(), pot = 0, dealerPlayerId = "Alice", bettingRoundState = round)

        // sanity: the baseline is valid
        state()

        // a) betting phase with no betting round
        assertFailsWith<IllegalArgumentException> { state(round = null) }

        // b) terminal phase with a betting round (HAND_COMPLETE allows 0 board cards)
        assertFailsWith<IllegalArgumentException> { state(phase = GamePhase.HAND_COMPLETE) }

        // c) contributions contain a non-player
        assertFailsWith<IllegalArgumentException> {
            state(round = validRound.copy(contributions = validRound.contributions + ("Dave" to 0)))
        }

        // d) a folded player is pending
        assertFailsWith<IllegalArgumentException> {
            state(players = players.map { if (it.id == "Bob") it.copy(hasFolded = true) else it })
        }

        // e) a zero-chip player is pending
        assertFailsWith<IllegalArgumentException> {
            state(players = players.map { if (it.id == "Bob") it.copy(chips = 0) else it })
        }
    }

    // ============================================================
    // Helpers
    // ============================================================

    /** Alice (dealer, 1000), Bob (700), Charlie (800). Order: Bob, Charlie, Alice. */
    private fun startThreePlayerGame(
        aliceChips: Int = 1000,
        bobChips: Int = 700,
        charlieChips: Int = 800
    ): GameEngine {
        val players = listOf(
            PlayerState("Alice", aliceChips),
            PlayerState("Bob", bobChips),
            PlayerState("Charlie", charlieChips)
        )
        return GameEngine(players, 10).also { it.startGame() }
    }

    private fun GameEngine.view(): GameView = getViewFor("Alice")

    private fun GameView.chipsOf(id: String): Int = players.first { it.id == id }.chips

    private fun GameView.pending(): List<String> =
        assertNotNull(bettingRoundState).playersPendingAction

    /** Bob bets 50, Charlie folds, Alice folds -> HAND_COMPLETE. Bob must be first to act. */
    private fun foldToBob(engine: GameEngine) {
        engine.applyAction("Bob", BettingAction.Bet("Bob", amount = 50))
        engine.applyAction("Charlie", BettingAction.Fold("Charlie"))
        engine.applyAction("Alice", BettingAction.Fold("Alice"))
    }

    /** Asserts [block] throws [T] and the engine's visible state is exactly the same afterwards. */
    private inline fun <reified T : Throwable> assertRejectedUnchanged(engine: GameEngine, block: () -> Unit) {
        val before = engine.view()
        assertFailsWith<T> { block() }
        assertEquals(before, engine.view())
    }

    /** Everyone still pending on the current street checks, then advances. */
    private fun GameEngine.checkAroundAndAdvance() {
        while (true) {
            val nextPlayer = view().bettingRoundState
                ?.playersPendingAction
                ?.firstOrNull() ?: break
            applyAction(nextPlayer, BettingAction.Check(nextPlayer))
        }
        advancePhase()
    }

    /** Check successful initialization of a fresh street. */
    private fun checkFreshStreet(view: GameView, phase: GamePhase, boardSize: Int, pot: Int){
        assertEquals(phase, view.phase)
        assertEquals(boardSize, view.communityCards.size)
        assertEquals(pot, view.pot)
        val bettingRound = assertNotNull(view.bettingRoundState)
        assertEquals(mapOf("Alice" to 0, "Bob" to 0, "Charlie" to 0),
            bettingRound.contributions)
        assertEquals(0, bettingRound.currentBet)
    }
}
