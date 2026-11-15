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
}
