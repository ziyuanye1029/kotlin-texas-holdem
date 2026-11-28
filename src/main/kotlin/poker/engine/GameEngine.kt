package poker.engine

import poker.model.*
import poker.view.*
import poker.rules.*

class GameEngine (players: List<PlayerState>) {
    // players need to be private so the outsiders wont be able to visit it.
    private val players = players.toList() // Keep a separate snapshot of the initial player list
    private var currentState: GameState? = null
    private var deck: Deck? = null

    fun startGame() {
        // Validate Preconditions
        check(currentState == null) {
            "A game is already in progress"
        }

        require(players.size in 2..9) {
            "A game requires between 2 and 9 players"
        }

        require(players.map { it.id }.toSet().size == players.size) {
            "Players cannot have duplicate IDs"
        }

        // Create & Shuffle Deck
        val localDeck = Deck()
        localDeck.shuffle()

        // Deal 2 Cards to Each Player
        val dealtPlayers = players.map { player -> player.copy(holeCards = localDeck.draw(2)) }

        val dealerPlayerId = players.first().id

        // Construct PREFLOP GameState
        val preflopState = GameState(
            phase = GamePhase.PREFLOP,
            players = dealtPlayers,
            communityCards = emptyList(),
            pot = 0,
            dealerPlayerId = dealerPlayerId,
            bettingRoundState = BettingRoundState(
                currentBet = 0,
                contributions = dealtPlayers.associate { it.id to 0},
                playersPendingAction = buildActionOrder(dealtPlayers, dealerPlayerId),
                lastRaiseSize = 0
            )
        )

        // Commit currentState & deck
        currentState = preflopState
        deck = localDeck
    }

    fun getViewFor(playerId: String): GameView {
        val state = checkNotNull(currentState) {
            "Game not started"
        }

        require(playerId.isNotBlank()) {
            "PlayerId cannot be blank"
        }

        require(state.players.any { it.id == playerId}) {
            "PlayerId not found"
        }

        val gameView = GameView(
            phase = state.phase,
            players = state.players.map { player ->
                PlayerView(
                    id = player.id,
                    chips = player.chips,
                    holeCards = if (player.id == playerId) player.holeCards else null,
                    hasFolded = player.hasFolded
                )
            },
            communityCards = state.communityCards,
            pot = state.pot,
            dealerPlayerId = state.dealerPlayerId,
            bettingRoundState = state.bettingRoundState
        )

        return gameView
    }

    fun advancePhase() {
        val state = checkNotNull(currentState)
        check(GameRules.canAdvance(state)) {
            "Current phase cannot be advanced"
        }

        val nextDeck = checkNotNull(deck).copy()
        val toPhase = GameRules.nextPhase(state.phase)
        val cardsNeeded = GameRules.calculateCommunityCardsNeeded(toPhase)
        val nextState = GameState(
            phase = toPhase,
            players = state.players,
            communityCards = state.communityCards + nextDeck.draw(cardsNeeded),
            pot = state.pot,
            dealerPlayerId = state.dealerPlayerId,
            bettingRoundState = when(toPhase) {
                GamePhase.HAND_COMPLETE, GamePhase.SHOWDOWN -> null
                else -> BettingRoundState(
                    currentBet = 0,
                    contributions = state.players.associate { it.id to 0},
                    playersPendingAction = buildActionOrder(state.players, state.dealerPlayerId),
                    lastRaiseSize = 0
                )
            }
        )
        deck = nextDeck
        currentState = nextState
    }

    private fun buildActionOrder(players: List<PlayerState>, dealerPlayerId: String): List<String> {
        val dealerIndex = players.indexOfFirst { it.id == dealerPlayerId }
        val orderedPlayers = players.drop(dealerIndex + 1) + players.take(dealerIndex + 1)
        return orderedPlayers.filter { !it.hasFolded && it.chips > 0 }.map { it.id }
    }

}