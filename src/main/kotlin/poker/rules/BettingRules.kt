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

    fun canCall(
        state: BettingRoundState,
        playerId: String
    ): Boolean =
        playerId == state.currentPlayerId &&
                state.contributions.containsKey(playerId) &&
                calculateCallAmount(state, playerId) > 0

    fun canBet(
        state: BettingRoundState,
        playerId: String,
        amount: Int,
        minimumBet: Int
    ): Boolean {
        require (minimumBet > 0) {
            "Minimum bet must be positive"
        }

        return playerId == state.currentPlayerId &&
                state.currentBet == 0 && amount >= minimumBet
    }

    fun calculateMinimumRaiseTo(
        state: BettingRoundState
    ): Int {
        require(state.currentBet > 0) {
            "Current bet should be greater than zero to start a raise"
        }

        require(state.lastRaiseSize > 0) {
            "Last raise size must be positive"
        }

        return state.currentBet + state.lastRaiseSize
    }

    fun canRaise(
        state: BettingRoundState,
        playerId: String,
        toAmount: Int
    ): Boolean =
        playerId == state.currentPlayerId &&
                state.currentBet > 0 &&
                toAmount >= calculateMinimumRaiseTo(state)

    fun canFold(
        state: BettingRoundState,
        playerId: String
    ): Boolean = playerId == state.currentPlayerId
}