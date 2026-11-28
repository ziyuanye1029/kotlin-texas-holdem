package poker.model

import kotlin.test.*

class GameStateTest {
    /**
     * M3.3 — GameState Test Cases
     *
     * TC01 — Valid PREFLOP state:
     * Create a PREFLOP game with zero community cards.
     * Verify the phase, players, communityCards and pot.
     */
    @Test
    fun validPreflopState() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val gameState = GameState(
            GamePhase.PREFLOP,
            players,
            emptyList(),
            200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 0,
                contributions = mapOf("Alice" to 0, "Bob" to 0),
                playersPendingAction = listOf("Alice"),
                lastRaiseSize = 0
            )
        )

        assertEquals(GamePhase.PREFLOP, gameState.phase)
        assertEquals(players, gameState.players)
        assertTrue(gameState.communityCards.isEmpty())
        assertEquals(200, gameState.pot)
    }

    /** TC02 — Valid FLOP state:
     * Create a FLOP game with exactly 3 distinct community cards.
     * Verify the state is created successfully.
     */
    @Test
    fun validFlopState() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.SEVEN)
        )
        val gameState = GameState(
            GamePhase.FLOP,
            players,
            cards,
            200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = emptyList(),
                lastRaiseSize = 100
            )
        )

        assertEquals(GamePhase.FLOP, gameState.phase)
        assertEquals(players, gameState.players)
        assertEquals(cards, gameState.communityCards)
        assertEquals(200, gameState.pot)
    }

    /** TC03 — Valid TURN state:
     * Create a TURN game with exactly 4 distinct community cards.
     * Verify the state is created successfully.
     */
    @Test
    fun validTurnState() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.SEVEN),
            Card(Suit.CLUBS, Rank.ACE)
        )
        val gameState = GameState(
            GamePhase.TURN,
            players,
            cards,
            200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = emptyList(),
                lastRaiseSize = 100
            )
        )

        assertEquals(GamePhase.TURN, gameState.phase)
        assertEquals(players, gameState.players)
        assertEquals(cards, gameState.communityCards)
        assertEquals(200, gameState.pot)
    }


    /** TC04 — Valid RIVER state:
     * Create a RIVER game with exactly 5 distinct community cards.
     * Verify the state is created successfully.
     */
    @Test
    fun validRiverState() {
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
        val gameState = GameState(
            GamePhase.RIVER,
            players,
            cards,
            400,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = emptyList(),
                lastRaiseSize = 100
            )
        )

        assertEquals(GamePhase.RIVER, gameState.phase)
        assertEquals(players, gameState.players)
        assertEquals(cards, gameState.communityCards)
        assertEquals(400, gameState.pot)
    }

    /** TC05 — Valid SHOWDOWN state:
     * Create a SHOWDOWN game with exactly 5 distinct community cards.
     * Verify the state is created successfully.
     */
    @Test
    fun validShowdownState() {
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
        val gameState = GameState(
            GamePhase.SHOWDOWN,
            players,
            cards,
            600,
            dealerPlayerId = "Alice",
            bettingRoundState = null
        )

        assertEquals(GamePhase.SHOWDOWN, gameState.phase)
        assertEquals(players, gameState.players)
        assertEquals(cards, gameState.communityCards)
        assertEquals(600, gameState.pot)
    }

    /** TC06 — Invalid community card count:
     * Create a FLOP game with only 2 community cards.
     * Expect IllegalArgumentException.
     */
    @Test
    fun invalidCommunityCardCount() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE)
        )

        assertFailsWith<IllegalArgumentException> {
            GameState(
                GamePhase.FLOP,
                players,
                cards,
                200,
                dealerPlayerId = "Alice",
                bettingRoundState = BettingRoundState(
                    currentBet = 100,
                    contributions = mapOf("Alice" to 100, "Bob" to 100),
                    playersPendingAction = emptyList(),
                    lastRaiseSize = 100
                )
            )
        }
    }


    /** TC07 — Negative pot:
     * Create a game with pot = -100.
     * Expect IllegalArgumentException.
     */
    @Test
    fun negativePot() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 1000)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.SPADES, Rank.SEVEN)
        )

        assertFailsWith<IllegalArgumentException> {
            GameState(
                GamePhase.FLOP,
                players,
                cards,
                -200,
                dealerPlayerId = "Alice",
                bettingRoundState = BettingRoundState(
                    currentBet = 100,
                    contributions = mapOf("Alice" to 100, "Bob" to 100),
                    playersPendingAction = emptyList(),
                    lastRaiseSize = 100
                )
            )
        }
    }

    /** TC08 — Duplicate player IDs:
     * Create two players with the same ID but different chips.
     * Expect IllegalArgumentException.
     */
    @Test
    fun duplicatePlayerIds() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Alice", 500)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.SEVEN),
            Card(Suit.CLUBS, Rank.ACE)
        )

        assertFailsWith<IllegalArgumentException> {
            GameState(
                GamePhase.TURN,
                players,
                cards,
                200,
                dealerPlayerId = "Alice",
                bettingRoundState = BettingRoundState(
                    currentBet = 100,
                    contributions = mapOf("Alice" to 100, "Bob" to 100),
                    playersPendingAction = emptyList(),
                    lastRaiseSize = 100
                )
            )
        }
    }

    /** TC09 — Duplicate community cards:
     * Create a FLOP game containing two identical community cards.
     * Expect IllegalArgumentException.
     */
    @Test
    fun duplicateCommunityCards() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 500)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.SPADES, Rank.THREE)
        )

        assertFailsWith<IllegalArgumentException> {
            GameState(
                GamePhase.FLOP,
                players,
                cards,
                200,
                dealerPlayerId = "Alice",
                bettingRoundState = BettingRoundState(
                    currentBet = 100,
                    contributions = mapOf("Alice" to 100, "Bob" to 100),
                    playersPendingAction = emptyList(),
                    lastRaiseSize = 100
                )
            )
        }
    }

    /** TC10 — Duplicate cards across players:
     * Give two different players the same hole card.
     * Expect IllegalArgumentException.
     */
    @Test
    fun duplicateCardsAcrossPlayers() {
        val cardsA = listOf(
            Card(Suit.CLUBS, Rank.JACK),
            Card(Suit.HEARTS, Rank.NINE)
        )

        val cardsB = listOf(
            Card(Suit.CLUBS, Rank.JACK),
            Card(Suit.SPADES, Rank.NINE)
        )
        val players = listOf(
            PlayerState("Alice", 1000, cardsA),
            PlayerState("Bob", 500, cardsB)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.THREE)
        )

        assertFailsWith<IllegalArgumentException> {
            GameState(
                GamePhase.FLOP,
                players,
                cards,
                200,
                dealerPlayerId = "Alice",
                bettingRoundState = BettingRoundState(
                    currentBet = 100,
                    contributions = mapOf("Alice" to 100, "Bob" to 100),
                    playersPendingAction = emptyList(),
                    lastRaiseSize = 100
                )
            )
        }
    }

    /** TC11 — Duplicate card between player and board:
     * Give a player a hole card that also appears on the FLOP.
     * Expect IllegalArgumentException.
     */
    @Test
    fun duplicateCardsBtwPlayerAndBoard() {
        val cardsA = listOf(
            Card(Suit.CLUBS, Rank.JACK),
            Card(Suit.HEARTS, Rank.NINE)
        )

        val cardsB = listOf(
            Card(Suit.CLUBS, Rank.QUEEN),
            Card(Suit.SPADES, Rank.ACE)
        )
        val players = listOf(
            PlayerState("Alice", 1000, cardsA),
            PlayerState("Bob", 500, cardsB)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.THREE)
        )

        assertFailsWith<IllegalArgumentException> {
            GameState(
                GamePhase.FLOP,
                players,
                cards,
                200,
                dealerPlayerId = "Alice",
                bettingRoundState = BettingRoundState(
                    currentBet = 100,
                    contributions = mapOf("Alice" to 100, "Bob" to 100),
                    playersPendingAction = emptyList(),
                    lastRaiseSize = 100
                )
            )
        }
    }


    /** TC12 — Immutable state update using copy():
     * Create a valid PREFLOP state.
     * Use copy() to create a FLOP state with 3 community cards.
     * Verify the original state remains PREFLOP with zero
     * community cards, while the new state is FLOP with 3 cards.
     */
    @Test
    fun immutableStateUpdateUsingCopy() {
        val players = listOf(
            PlayerState("Alice", 1000),
            PlayerState("Bob", 800)
        )
        val cards = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.THREE)
        )
        val gameState = GameState(
            GamePhase.PREFLOP,
            players,
            emptyList(),
            200,
            dealerPlayerId = "Alice",
            bettingRoundState = BettingRoundState(
                currentBet = 100,
                contributions = mapOf("Alice" to 100, "Bob" to 100),
                playersPendingAction = emptyList(),
                lastRaiseSize = 100
            )
        )
        val gameStateCopy = gameState.copy(phase = GamePhase.FLOP, communityCards = cards)

        assertEquals(GamePhase.PREFLOP, gameState.phase)
        assertTrue(gameState.communityCards.isEmpty())
        assertEquals(GamePhase.FLOP, gameStateCopy.phase)
        assertEquals(cards, gameStateCopy.communityCards)
        assertNotSame(gameState, gameStateCopy)
    }

}