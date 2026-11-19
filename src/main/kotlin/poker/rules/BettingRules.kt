package poker.rules

import poker.model.*

object BettingRules {
    fun canCheck(
        state: BettingRoundState,
        playerId: String
    ): Boolean =
        playerId == state.currentPlayerId && state.contributions[playerId] == state.currentBet

    fun calculateCallAmount(
        state: BettingRoundState,
        playerId: String
    ): Int {
        val currContribution = requireNotNull(state.contributions[playerId]) {
            "Player not found: ${playerId}"
        }
        return  (state.currentBet -  currContribution).coerceAtLeast(0)
    }
}