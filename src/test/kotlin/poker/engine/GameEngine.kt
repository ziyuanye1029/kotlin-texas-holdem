package poker.engine

import poker.model.*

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

        // Construct PREFLOP GameState
        val preflopState = GameState(
            phase = GamePhase.PREFLOP,
            players = dealtPlayers,
            communityCards = emptyList(),
            pot = 0
        )

        // Commit currentState & deck
        currentState = preflopState
        deck = localDeck
    }

}