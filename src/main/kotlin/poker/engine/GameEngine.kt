package poker.engine

import poker.model.*
import poker.view.*
import poker.rules.*

class GameEngine (players: List<PlayerState>, val minimumBet: Int) {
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

        require(players.all { it.chips > 0 }) {
            "Players must have chips to start the game"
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

        check(state.bettingRoundState?.playersPendingAction.isNullOrEmpty()) {
            "Cannot advance: players still pending action: ${state.bettingRoundState?.playersPendingAction}"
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

    fun applyAction(playerId: String, action: BettingAction): GameState {
        // 1. Phase guard + bettingRoundState non-null
        val state = checkNotNull(currentState) {
            "Game not started"
        }

        val bettingRound = checkNotNull(state.bettingRoundState) {
            "No active betting round"
        }

        require(playerId.isNotBlank()){
            "Player Id cannot be blank"
        }

        // 2. Player exists, not folded, is current actor
        val player = requireNotNull(state.players.firstOrNull { it.id == playerId }) {
            "Player does not exist"
        }

        require(!player.hasFolded) {
            "Current player has folded"
        }

        require(bettingRound.currentPlayerId == playerId) {
            "Player is not the current actor"
        }

        // 3. Betting rules legality + compute expected payment

        val expectedPayment = when (action) {
            is BettingAction.Bet -> {
                require(
                    BettingRules.canBet(
                        state = bettingRound,
                        playerId = playerId,
                        amount = action.amount,
                        minimumBet = minimumBet
                    )
                ) {
                    "Cannot bet"
                }
                action.amount
            }
            is BettingAction.Call -> {
                require(
                    BettingRules.canCall(state = bettingRound, playerId = playerId)
                ) {
                    "Cannot call"
                }
                BettingRules.calculateCallAmount(
                    state = bettingRound,
                    playerId = playerId
                )
            }
            is BettingAction.Check -> {
                require(
                    BettingRules.canCheck(state = bettingRound, playerId = playerId)
                ) {
                    "Cannot check"
                }
                0
            }
            is BettingAction.Fold -> {
                require(
                    BettingRules.canFold(state = bettingRound, playerId = playerId)
                ) {
                    "Cannot fold"
                }
                0
            }
            is BettingAction.Raise -> {
                require(
                    BettingRules.canRaise(
                        state = bettingRound,
                        playerId = playerId,
                        toAmount = action.toAmount
                    )
                ) {
                    "Cannot raise"
                }
                action.toAmount - bettingRound.contributions.getValue(playerId)
            }
        }

        // 4. chips >= expected payment
        require(player.chips >= expectedPayment) {
            "Player does not have enough chips"
        }

        // 5. Dispatch to BettingEngine
        val nextBettingRound = when (action) {
            is BettingAction.Bet -> BettingEngine.applyBet(
                state = bettingRound,
                playerId = playerId,
                amount = action.amount,
                minimumBet = minimumBet,
                activePlayerIdsInOrder = state.players.filter { !it.hasFolded && it.chips > 0 }.map { it.id } // passed into BettingEngine.applyBet/applyRaise. It tells BettingEngine the full list of eligible players before this action, so it
                                                                    // can calculate who needs to respond to the raise. BettingEngine uses this to build the new pending queue internally.
            )
            is BettingAction.Call -> BettingEngine.applyCall(
                state = bettingRound,
                playerId = playerId
            )
            is BettingAction.Check -> BettingEngine.applyCheck(
                state = bettingRound,
                playerId = playerId
            )
            is BettingAction.Fold -> BettingEngine.applyFold(
                state = bettingRound,
                playerId = playerId
            )
            is BettingAction.Raise -> BettingEngine.applyRaise(
                state = bettingRound,
                playerId = playerId,
                toAmount = action.toAmount,
                activePlayerIdsInOrder = state.players.filter { !it.hasFolded && it.chips > 0 }.map { it.id }
            )
        }

        // 6&7. Update players + pot
        // the updated PlayerState list after this action. Chips deducted, fold status set. This is the source of truth for who is still in the hand.
        val nextPlayers = state.players.map { player ->
            when {
                player.id != playerId -> player
                action is BettingAction.Fold -> player.copy(hasFolded = true)
                else -> player.copy(chips = player.chips - expectedPayment)
            }
        }
        val nextPot = state.pot + expectedPayment

        // 8. Normalize pending queue
        val nextPlayersPendingAction = nextBettingRound.playersPendingAction.filter { id ->
            val p = nextPlayers.first { it.id == id }
            !p.hasFolded && p.chips > 0
        } // nextBettingRound.playersPendingAction — the queue BettingEngine produced after the action. For a raise, this re-opens responses for everyone except the raiser. For
            // a check/call, it just removes the current player.

        // 9. Early termination check
        val (nextPhase, nextBettingRoundState) = if (nextPlayers.filter { !it.hasFolded }.size == 1) {
            GamePhase.HAND_COMPLETE to null
        } else {
            state.phase to nextBettingRound.copy(playersPendingAction = nextPlayersPendingAction)
        }

        // 10. Commit
        val nextState = GameState(
            phase = nextPhase,
            players = nextPlayers,
            communityCards = state.communityCards,
            pot = nextPot,
            dealerPlayerId = state.dealerPlayerId,
            bettingRoundState = nextBettingRoundState
        )
        currentState = nextState
        return nextState
    }

    private fun buildActionOrder(players: List<PlayerState>, dealerPlayerId: String): List<String> {
        val dealerIndex = players.indexOfFirst { it.id == dealerPlayerId }
        val orderedPlayers = players.drop(dealerIndex + 1) + players.take(dealerIndex + 1)
        val eligiblePlayerIds = orderedPlayers.filter { !it.hasFolded && it.chips > 0 }.map { it.id }
        return if (eligiblePlayerIds.size > 1) eligiblePlayerIds else emptyList()
    }

}
