package poker.engine

import poker.model.*
import poker.view.*
import kotlin.test.*

class GameEngineTest {

    /**
     * M3.4 — GameEngine Test Cases
     *
     * PART A — Game Initialization & Dealing
     *
     * TC01 — Start a valid two-player game:
     * Create an engine with Alice and Bob.
     * Call startGame().
     * Verify the game enters PREFLOP with zero community cards
     * and pot = 0.
     */
    @Test
    fun startAValidTwoPlayerGame() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 800)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val gameView = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.PREFLOP, gameView.phase)
        assertTrue(gameView.communityCards.isEmpty())
        assertEquals(0, gameView.pot)
    }

    /** TC02 — Deal two cards to each player:
     * Start a two-player game.
     * Obtain each player's own view.
     * Verify Alice and Bob each have exactly 2 hole cards.
     */
    @Test
    fun dealTwoCardsToEachPlayer() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 800)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val gameViewAlice = gameEngine.getViewFor("Alice")
        val gameViewBob = gameEngine.getViewFor("Bob")

        val aliceCards = assertNotNull(
            gameViewAlice.players.first { it.id == "Alice" }.holeCards
        )

        val bobCards = assertNotNull(
            gameViewBob.players.first { it.id == "Bob" }.holeCards
        )

        assertEquals(2, aliceCards.size)
        assertEquals(2, bobCards.size)
    }

    /** TC03 — Hole cards are globally unique:
     * Start a game with 4 players.
     * Obtain each player's own view.
     * Collect all 8 hole cards.
     * Verify no duplicate Card exists across players.
     */
    @Test
    fun holeCardsAreGloballyUnique() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 800),
            PlayerState("Chuck", 600),
            PlayerState("Donald", 1200),
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        val allHoleCards: List<Card> = players.flatMap { player ->
            val view = gameEngine.getViewFor(player.id)
            val ownPlayerView = view.players.first { it.id == player.id }

            assertNotNull(ownPlayerView.holeCards) // Lambda 的最后一个表达式就是它的返回值，所以不需要显式写 return
        }

        assertEquals(8, allHoleCards.size)
        assertEquals(allHoleCards.size, allHoleCards.toSet().size)
    }

    /** TC04 — Minimum player count:
     * Create an engine with only 1 player.
     * Call startGame().
     * Expect IllegalArgumentException.
     */
    @Test
    fun minimumPlayerCount() {
        val players = listOf(
            PlayerState("Alice", 1000)
        )

        val gameEngine = GameEngine(players)
        assertFailsWith<IllegalArgumentException> {
            gameEngine.startGame()
        }
    }

    /** TC05 — Maximum player count:
     * Create an engine with 9 distinct players.
     * Call startGame().
     * Verify successful initialization and dealing.
     */
    @Test
    fun maximumPlayerCount() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 1000),
            PlayerState("c", 1000),
            PlayerState("d", 1000),
            PlayerState("e", 1000),
            PlayerState("f", 1000),
            PlayerState("g", 1000),
            PlayerState("h", 1000),
            PlayerState("i", 1000)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        players.forEach { player ->
            val gameView = gameEngine.getViewFor(player.id)
            val ownPlayerView = gameView.players.first {
                it.id == player.id
            }

            val holeCards = assertNotNull(ownPlayerView.holeCards)

            assertEquals(2, holeCards.size)
        }
    }

    /** TC06 — Exceed maximum player count:
     * Create an engine with 10 distinct players.
     * Call startGame().
     * Expect IllegalArgumentException.
     */
    @Test
    fun exceedMaximumPlayerCount() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 1000),
            PlayerState("c", 1000),
            PlayerState("d", 1000),
            PlayerState("e", 1000),
            PlayerState("f", 1000),
            PlayerState("g", 1000),
            PlayerState("h", 1000),
            PlayerState("i", 1000),
            PlayerState("j", 1000)
        )

        val gameEngine = GameEngine(players)
        assertFailsWith<IllegalArgumentException> {
            gameEngine.startGame()
        }
    }

    /** TC07 — Duplicate player IDs:
     * Create two players with the same ID but different chips.
     * Call startGame().
     * Expect IllegalArgumentException.
     */
    @Test
    fun duplicatePlayerIDs() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("a", 700)
        )

        val gameEngine = GameEngine(players)
        assertFailsWith<IllegalArgumentException> {
            gameEngine.startGame()
        }
    }

    /** TC08 — Repeated startGame() call:
     * Start a valid game.
     * Call startGame() again.
     * Expect IllegalStateException.
     */
    @Test
    fun repeatedStartGameCall() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        assertFailsWith<IllegalStateException> {
            gameEngine.startGame()
        }
    }

    /** TC09 — Initial player configuration remains unchanged:
     * Create two PlayerState objects without hole cards.
     * Start the game.
     * Verify both original PlayerState objects still have
     * empty holeCards.
     * Verify the dealt cards appear in the game views.
     *
     */
    @Test
    fun initialPlayerConfigurationRemainsUnchanged() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        players.forEach { player ->
            assertTrue(player.holeCards.isEmpty())
        }

        players.forEach { player ->
            val gameView = gameEngine.getViewFor(player.id)
            val ownPlayerView = gameView.players.first { it.id == player.id }
            val ownHoleCards = assertNotNull(ownPlayerView.holeCards)

            assertEquals(2, ownHoleCards.size)
        }
    }

    /** PART B — Safe Projection & Privacy
     *
     * TC10 — Cannot view a game before it starts:
     * Create a valid GameEngine without calling startGame().
     * Call getViewFor("Alice").
     * Expect IllegalStateException.
     */
    @Test
    fun cannotViewGameBeforeItStarts() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 700)
        )

        val gameEngine = GameEngine(players)

        assertFailsWith<IllegalStateException> {
            gameEngine.getViewFor("a")
        }
    }

    /** TC11 — Reject blank player IDs:
     * Start a valid game.
     * Call getViewFor("") and getViewFor("   ").
     * Expect IllegalArgumentException for both.
     */
    @Test
    fun rejectBlankPlayerIds() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        assertFailsWith<IllegalArgumentException> {
            gameEngine.getViewFor("")
        }
        assertFailsWith<IllegalArgumentException> {
            gameEngine.getViewFor("     ")
        }
    }

    /** TC12 — Reject unknown player IDs:
     * Start a game with Alice and Bob.
     * Call getViewFor("Charlie").
     * Expect IllegalArgumentException.
     */
    @Test
    fun rejectUnknownPlayerIds() {
        val players = listOf(
            PlayerState("a", 1000),
            PlayerState("b", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        assertFailsWith<IllegalArgumentException> {
            gameEngine.getViewFor("Charlie")
        }
    }

    /** TC13 — Player can see their own hole cards:
     * Start a game with Alice and Bob.
     * Obtain Alice's view.
     * Verify Alice's PlayerView has 2 non-null hole cards.
     */
    @Test
    fun playerCanSeeTheirOwnHoleCards() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        val aliceView = gameEngine.getViewFor("Alice")
        val aliceHoleCards = assertNotNull(aliceView.players.first { it.id == "Alice" }.holeCards)

        assertEquals(2, aliceHoleCards.size)
    }

    /** TC14 — Opponent's hole cards are hidden:
     * Start a game with Alice and Bob.
     * Obtain Alice's view.
     * Verify Bob's PlayerView has holeCards == null.
     */
    @Test
    fun opponentHoleCardsAreHidden() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        val aliceView = gameEngine.getViewFor("Alice")
        val bobHoleCards = aliceView.players.first { it.id == "Bob" }.holeCards

        assertTrue(bobHoleCards == null)
    }

    /** TC15 — Privacy works in both directions:
     * Start a game with Alice and Bob.
     * Obtain views for both players.
     * Verify Alice can see only Alice's hole cards.
     * Verify Bob can see only Bob's hole cards.
     * Verify each player's hidden opponent cards are null.
     */
    @Test
    fun privacyWorksInBothDirections() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        players.forEach { player ->
            val gameView = gameEngine.getViewFor(player.id)
            val ownPlayerView = gameView.players.first { it.id == player.id }
            val ownHoleCards = assertNotNull(ownPlayerView.holeCards)

            assertEquals(2, ownHoleCards.size)
        }

        players.forEach { player ->
            val gameView = gameEngine.getViewFor(player.id)
            val notOwnPlayerView = gameView.players.filter { it.id != player.id }
            notOwnPlayerView.forEach { opponent ->
                assertNull(opponent.holeCards)
            }
        }
    }

    /** TC16 — Public game information is consistent:
     * Start a game with Alice and Bob.
     * Obtain views for both players.
     * Verify phase, pot, communityCards and public player
     * fields (id, chips, hasFolded) are consistent.
     */
    @Test
    fun publicGameInformationIsConsistent() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val aliceView = gameEngine.getViewFor("Alice")
        val bobView = gameEngine.getViewFor("Bob")

        assertEquals(aliceView.phase, bobView.phase)
        assertEquals(aliceView.pot, bobView.pot)
        assertEquals(aliceView.communityCards, bobView.communityCards)
        assertEquals(aliceView.players.map { it.id }, bobView.players.map { it.id })
        assertEquals(aliceView.players.map { it.chips }, bobView.players.map { it.chips })
        assertEquals(aliceView.players.map { it.hasFolded }, bobView.players.map { it.hasFolded })
    }


    /**
     * TC01 — Advance from PREFLOP to FLOP
     *
     * 1. Create a GameEngine with 2 players.
     * 2. Start the game.
     * 3. Get the initial GameView for player1.
     * 4. Call advancePhase().
     * 5. Get the updated GameView for player1.
     *
     * Verify:
     * - Initial phase is PREFLOP.
     * - Initial community cards are empty.
     * - Updated phase is FLOP.
     * - Updated community cards contain exactly 3 cards.
     * - Player1's hole cards remain unchanged.
     * - Pot remains unchanged.
     */
    @Test
    fun advancePhaseFromPreflopToFlop() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val aliceBeforeView = gameEngine.getViewFor("Alice")
        gameEngine.advancePhase()
        val aliceAfterView = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.PREFLOP, aliceBeforeView.phase)
        assertTrue(aliceBeforeView.communityCards.isEmpty())

        assertEquals(GamePhase.FLOP, aliceAfterView.phase)
        assertEquals(3, aliceAfterView.communityCards.size)
        assertEquals(aliceBeforeView.players.first { it.id == "Alice" }.holeCards, aliceAfterView.players.first { it.id == "Alice" }.holeCards)
        assertEquals(aliceBeforeView.pot, aliceAfterView.pot)

    }


    /**
     * TC02 — Advance from FLOP to TURN
     *
     * 1. Create a GameEngine with 2 players.
     * 2. Start the game.
     * 3. Advance once to FLOP.
     * 4. Save the FLOP GameView.
     * 5. Advance again to TURN.
     * 6. Get the TURN GameView.
     *
     * Verify:
     * - Phase is TURN.
     * - Community cards contain exactly 4 cards.
     * - The first 3 community cards are unchanged.
     * - Player hole cards remain unchanged.
     * - Pot remains unchanged.
     */
    @Test
    fun advancePhaseFromFlopToTurn() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        gameEngine.advancePhase() // to flop
        val aliceFlopView = gameEngine.getViewFor("Alice")
        gameEngine.advancePhase() // to turn
        val aliceTurnView = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.TURN, aliceTurnView.phase)
        assertEquals(4, aliceTurnView.communityCards.size)
        assertEquals(aliceFlopView.communityCards, aliceTurnView.communityCards.take(3))
        assertEquals(aliceFlopView.players.first { it.id == "Alice" }.holeCards, aliceTurnView.players.first { it.id == "Alice" }.holeCards)
        assertEquals(aliceFlopView.pot, aliceTurnView.pot)
        assertEquals(3, aliceFlopView.communityCards.size)
    }


    /**
     * TC03 — Advance from TURN to RIVER
     *
     * 1. Create a GameEngine with 2 players.
     * 2. Start the game.
     * 3. Advance to FLOP.
     * 4. Advance to TURN.
     * 5. Save the TURN GameView.
     * 6. Advance to RIVER.
     * 7. Get the RIVER GameView.
     *
     * Verify:
     * - Phase is RIVER.
     * - Community cards contain exactly 5 cards.
     * - The first 4 community cards are unchanged.
     * - Player hole cards remain unchanged.
     * - Pot remains unchanged.
     */
    @Test
    fun advancePhaseFromTurnToRiver() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        gameEngine.advancePhase() // to flop
        gameEngine.advancePhase() // to turn
        val aliceTurnView = gameEngine.getViewFor("Alice")
        gameEngine.advancePhase() // to river
        val aliceRiverView = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.RIVER, aliceRiverView.phase)
        assertEquals(5, aliceRiverView.communityCards.size)
        assertEquals(aliceTurnView.communityCards, aliceRiverView.communityCards.take(4))
        assertEquals(aliceTurnView.players.first { it.id == "Alice" }.holeCards, aliceRiverView.players.first { it.id == "Alice" }.holeCards)
        assertEquals(aliceTurnView.pot, aliceRiverView.pot)
        assertEquals(4, aliceTurnView.communityCards.size)
        assertEquals(GamePhase.TURN, aliceTurnView.phase)
    }


    /**
     * TC04 — Advance from RIVER to SHOWDOWN
     *
     * 1. Create a GameEngine with 2 players.
     * 2. Start the game.
     * 3. Advance to FLOP.
     * 4. Advance to TURN.
     * 5. Advance to RIVER.
     * 6. Save the RIVER GameView.
     * 7. Advance to SHOWDOWN.
     * 8. Get the SHOWDOWN GameView.
     *
     * Verify:
     * - Phase is SHOWDOWN.
     * - Community cards still contain exactly 5 cards.
     * - Community cards are identical to RIVER.
     * - Player hole cards remain unchanged.
     * - Pot remains unchanged.
     */
    @Test
    fun advancePhaseFromRiverToShowdown() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        gameEngine.advancePhase() // to flop
        gameEngine.advancePhase() // to turn
        gameEngine.advancePhase() // to river
        val aliceRiverView = gameEngine.getViewFor("Alice")
        gameEngine.advancePhase() // to showdown
        val aliceShowdownView = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.SHOWDOWN, aliceShowdownView.phase)
        assertEquals(5, aliceShowdownView.communityCards.size)
        assertEquals(aliceRiverView.communityCards, aliceShowdownView.communityCards)
        assertEquals(aliceRiverView.players.first { it.id == "Alice" }.holeCards, aliceShowdownView.players.first { it.id == "Alice" }.holeCards)
        assertEquals(aliceRiverView.pot, aliceShowdownView.pot)
        assertEquals(5, aliceRiverView.communityCards.size)
        assertEquals(GamePhase.RIVER, aliceRiverView.phase)
    }

    /**
     * TC05 — Cannot advance beyond SHOWDOWN
     *
     * 1. Create a GameEngine with 2 players.
     * 2. Start the game.
     * 3. Advance through all phases until SHOWDOWN.
     * 4. Save the SHOWDOWN GameView.
     * 5. Attempt to advancePhase() again.
     *
     * Verify:
     * - advancePhase() throws IllegalStateException.
     * - Game phase remains SHOWDOWN.
     * - Community cards remain unchanged.
     * - Player hole cards remain unchanged.
     * - Pot remains unchanged.
     */
    @Test
    fun cannotAdvanceBeyondShowdown() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )


        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        gameEngine.advancePhase() // to flop
        gameEngine.advancePhase() // to turn
        gameEngine.advancePhase() // to river
        gameEngine.advancePhase() // to showdown
        val aliceShowdownView = gameEngine.getViewFor("Alice")

        assertFailsWith<IllegalStateException> {
            gameEngine.advancePhase() // advance further from showdown
        }

        val aliceNewView = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.SHOWDOWN, aliceNewView.phase)
        assertEquals(aliceShowdownView.communityCards, aliceNewView.communityCards)
        assertEquals(aliceShowdownView.pot, aliceNewView.pot)
        assertEquals(aliceShowdownView.players.first { it.id == "Alice" }.holeCards, aliceNewView.players.first { it.id == "Alice" }.holeCards)
    }


    /**
     * TC06 — Cannot advance before game starts
     *
     * 1. Create a GameEngine with 2 players.
     * 2. Do NOT call startGame().
     * 3. Attempt to call advancePhase().
     *
     * Verify:
     * - advancePhase() throws IllegalStateException.
     */
    @Test
    fun cannotAdvanceBeforeGameStarts() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )

        val gameEngine = GameEngine(players)

        assertFailsWith<IllegalStateException> {
            gameEngine.advancePhase()
        }
    }

    /**
     * PART C — Betting Round Initialization
     *
     * TC01 — startGame sets dealer to first player:
     * Create a GameEngine with Alice and Bob.
     * Call startGame().
     * Verify dealerPlayerId in the view is Alice.
     */
    @Test
    fun startGameSetsDealerToFirstPlayer() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val aliceNewView = gameEngine.getViewFor("Alice")

        assertEquals("Alice", aliceNewView.dealerPlayerId)
    }

    /**
     * TC02 — startGame initializes bettingRoundState correctly:
     * Create a GameEngine with Alice and Bob.
     * Call startGame().
     * Verify bettingRoundState is non-null.
     * Verify currentBet == 0.
     * Verify contributions contains all players with value 0.
     * Verify lastRaiseSize == 0.
     */
    @Test
    fun startGameInitializesBettingRoundState() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val aliceNewView = gameEngine.getViewFor("Alice")

        assertNotNull( aliceNewView.bettingRoundState)
        val bettingRoundState = assertNotNull(aliceNewView.bettingRoundState)
        assertEquals( 0, bettingRoundState.currentBet)
        assertEquals( 0, bettingRoundState.lastRaiseSize)
        assertEquals(setOf("Alice", "Bob"), bettingRoundState.contributions.keys)
        bettingRoundState.contributions.forEach { _, i -> assertEquals(0, i) }
    }

    /**
     * TC03 — startGame sets playersPendingAction in dealer-left order:
     * Create a GameEngine with Alice (dealer), Bob, and Charlie.
     * Call startGame().
     * Verify playersPendingAction is [Bob, Charlie, Alice].
     */
    @Test
    fun startGameSetsPendingActionInDealerLeftOrder() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700),
            PlayerState("Charlie", 800)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        val bettingRound = assertNotNull(gameEngine.getViewFor("Alice").bettingRoundState)

        assertEquals(listOf("Bob", "Charlie", "Alice"), bettingRound.playersPendingAction)
    }

    /**
     * TC04 — advancePhase carries dealerPlayerId forward:
     * Create a GameEngine with Alice and Bob.
     * Call startGame() then advancePhase() to FLOP.
     * Verify dealerPlayerId is still Alice after the transition.
     */
    @Test
    fun advancePhaseCarriesDealerForward() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        gameEngine.advancePhase()

        assertEquals("Alice", gameEngine.getViewFor("Alice").dealerPlayerId)
    }

    /**
     * TC05 — advancePhase creates a fresh zeroed bettingRoundState on each street:
     * Create a GameEngine with Alice and Bob.
     * Call startGame().
     * Advance to FLOP, TURN, and RIVER.
     * After each transition verify bettingRoundState is non-null,
     * currentBet == 0, all contributions == 0, and lastRaiseSize == 0.
     */
    @Test
    fun advancePhaseCreatesFreshBettingRoundState() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()

        listOf(GamePhase.FLOP, GamePhase.TURN, GamePhase.RIVER).forEach { expectedPhase ->
            gameEngine.advancePhase()
            val view = gameEngine.getViewFor("Alice")
            val bettingRound = assertNotNull(view.bettingRoundState)

            assertEquals(expectedPhase, view.phase)
            assertEquals(0, bettingRound.currentBet)
            assertEquals(0, bettingRound.lastRaiseSize)
            bettingRound.contributions.forEach { _, value -> assertEquals(0, value) }
        }
    }

    /**
     * TC06 — advancePhase sets bettingRoundState to null at SHOWDOWN:
     * Create a GameEngine with Alice and Bob.
     * Call startGame() then advance through all streets to SHOWDOWN.
     * Verify bettingRoundState is null.
     */
    @Test
    fun advancePhaseSetsBettingRoundStateNullAtShowdown() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 700)
        )

        val gameEngine = GameEngine(players)
        gameEngine.startGame()
        repeat(4) { gameEngine.advancePhase() }
        val view = gameEngine.getViewFor("Alice")

        assertEquals(GamePhase.SHOWDOWN, view.phase)
        assertNull(view.bettingRoundState)
    }

}
