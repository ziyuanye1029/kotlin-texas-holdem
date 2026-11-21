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

    fun applyBet(
        state: BettingRoundState,
        playerId: String,
        amount: Int,
        minimumBet: Int,
        activePlayerIdsInOrder: List<String>
    ): BettingRoundState {
        require(BettingRules.canBet(state = state, playerId = playerId, amount = amount, minimumBet = minimumBet)) {
            "Current player cannot bet"
        }

        require(activePlayerIdsInOrder.toSet().size == activePlayerIdsInOrder.size) {
            "Active player list cannot have duplicates"
        }

        require(playerId in activePlayerIdsInOrder) {
            "Active player list does not contain current player"
        }

        require(activePlayerIdsInOrder.all { it in state.contributions }) {
            "Active players must exist in contributions"
        }

        val updatedContributions = state.contributions + (playerId to amount)
        val index = activePlayerIdsInOrder.indexOf(playerId)
        val updatedPlayers = activePlayerIdsInOrder.drop(index + 1) + activePlayerIdsInOrder.take(index)

        return BettingRoundState(
            currentBet = amount,
            contributions = updatedContributions,
            playersPendingAction = updatedPlayers,
            lastRaiseSize = amount,
        )
    }

    fun applyRaise(
        state: BettingRoundState,
        playerId: String,
        toAmount: Int,
        activePlayerIdsInOrder: List<String>
    ): BettingRoundState {
        require(BettingRules.canRaise(state = state, playerId = playerId, toAmount = toAmount)) {
            "Current player cannot raise to this amount"
        }

        require(activePlayerIdsInOrder.toSet().size == activePlayerIdsInOrder.size) {
            "Active player list cannot have duplicates"
        }

        require(playerId in activePlayerIdsInOrder) {
            "Active player list does not contain current player"
        }

        require(activePlayerIdsInOrder.all { it in state.contributions }) {
            "Active players must exist in contributions"
        }

        val updatedContributions = state.contributions + (playerId to toAmount)
        val updatedLastRaiseSize = toAmount - state.currentBet
        val index = activePlayerIdsInOrder.indexOf(playerId)
        val updatedPlayersPendingAction = activePlayerIdsInOrder.drop(index + 1) + activePlayerIdsInOrder.take(index)

        return BettingRoundState(
            currentBet = toAmount,
            contributions = updatedContributions,
            playersPendingAction = updatedPlayersPendingAction,
            lastRaiseSize = updatedLastRaiseSize
        )
    }
}