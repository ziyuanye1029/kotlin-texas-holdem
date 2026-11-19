package poker.engine

import poker.model.*
import poker.view.*
import poker.rules.*

object BettingEngine {

    fun applyCheck(
        state: BettingRoundState,
        playerId: String
    ): BettingRoundState {
        // 执行过牌操作
        require(BettingRules.canCheck(state, playerId)) {
            "Current player cannot check"
        }
        return state.copy(playersPendingAction = state.playersPendingAction.drop(1))
    }

    fun applyFold(
        state: BettingRoundState,
        playerId: String
    ): BettingRoundState {
        // 执行弃牌操作
        require(BettingRules.canFold(state, playerId)) {
            "Current player cannot fold"
        }
        return state.copy(playersPendingAction = state.playersPendingAction.drop(1))
    }

    fun applyCall(
        state: BettingRoundState,
        playerId: String
    ): BettingRoundState {
        // 执行跟注操作
        require(BettingRules.canCall(state, playerId)) {
            "Current player cannot call"
        }
        val updatedAmt = state.contributions.getValue(playerId) + BettingRules.calculateCallAmount(state, playerId)
        val updatedContributions = state.contributions + (playerId to updatedAmt)
        return state.copy(contributions = updatedContributions, playersPendingAction = state.playersPendingAction.drop(1))
    }
}