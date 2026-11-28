package poker.model

data class GameState(
    val phase: GamePhase,
    val players: List<PlayerState>,
    val communityCards: List<Card>,
    val pot: Int,
    val dealerPlayerId: String,
    val bettingRoundState: BettingRoundState?
) {

    init {
        // state-invariant check
        val playerIds = players.map { it.id }

        require(
            when (phase) {
                GamePhase.PREFLOP -> communityCards.size == 0
                GamePhase.FLOP -> communityCards.size == 3
                GamePhase.TURN -> communityCards.size == 4
                GamePhase.RIVER -> communityCards.size == 5
                GamePhase.SHOWDOWN -> communityCards.size == 5
                GamePhase.HAND_COMPLETE -> communityCards.size in listOf(0, 3, 4, 5)
            }
        ) {
            "Game phase and community card size should match"
        }

        require(pot >= 0) {
            "Pot should be non-negative"
        }

        require(playerIds.toSet().size == players.size) {
            "Players should be unique"
        }

        val allCards = players.flatMap { it.holeCards } + communityCards

        // check card uniqueness: 把所有玩家的 holeCards 和 communityCards 合并起来，再检查有没有重复的 Card
        require(allCards.size == allCards.toSet().size) {
            "Duplicate cards not allowed"
        }

        require(dealerPlayerId in playerIds) {
            "Dealer must be one of the players"
        }

        require(when(phase) {
            GamePhase.PREFLOP, GamePhase.FLOP, GamePhase.TURN, GamePhase.RIVER -> bettingRoundState != null
            GamePhase.SHOWDOWN, GamePhase.HAND_COMPLETE -> bettingRoundState == null
        }) {
            "Betting round state need to be in sync with game phase"
        }

        require(playerIds.containsAll(bettingRoundState?.contributions?.keys?.toList() ?: emptyList())) {
            "All players in contributions need to exist in gamestate"
        }

        require(pot >= (bettingRoundState?.contributions?.values?.sum() ?: 0)) {
            "Pot must be greater than or equal to all contributions"
        }

        require(bettingRoundState?.playersPendingAction?.all { playerId ->
            players.any { player ->
                player.id == playerId &&
                        !player.hasFolded &&
                        player.chips > 0
            }
        } ?: true) {
            "Players pending action invalid"
        }

    }
}