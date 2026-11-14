package poker.model

data class GameState(
    val phase: GamePhase,
    val players: List<PlayerState>,
    val communityCards: List<Card>,
    val pot: Int) {
    init {
        // state-invariant check
        require (
            when (phase) {
                GamePhase.PREFLOP -> communityCards.size == 0
                GamePhase.FLOP -> communityCards.size == 3
                GamePhase.TURN -> communityCards.size == 4
                GamePhase.RIVER -> communityCards.size == 5
                GamePhase.SHOWDOWN -> communityCards.size == 5
            }
        ) {
            "Game phase and community card size should match"
        }

        require (pot >= 0) {
            "Pot should be non-negative"
        }

        require (players.map { it.id }.toSet().size == players.size) {
            "Players should be unique"
        }

        val allCards = players.flatMap { it.holeCards } + communityCards

        // check card uniqueness: 把所有玩家的 holeCards 和 communityCards 合并起来，再检查有没有重复的 Card
        require (allCards.size == allCards.toSet().size) {
            "Duplicate cards not allowed"
        }


    }
}