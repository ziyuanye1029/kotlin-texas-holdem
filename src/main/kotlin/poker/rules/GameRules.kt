package poker.rules

import poker.model.GamePhase
import poker.model.GameState

object GameRules {

    fun canAdvance(gameState: GameState): Boolean = gameState.phase != GamePhase.SHOWDOWN && gameState.phase != GamePhase.HAND_COMPLETE

    fun nextPhase(phase: GamePhase): GamePhase = phase.next()

    fun calculateCommunityCardsNeeded(nextPhase: GamePhase): Int {
        return when (nextPhase) {
            GamePhase.PREFLOP -> throw IllegalArgumentException(
                "Next phase cannot be PREFLOP"
            )
            GamePhase.FLOP -> 3
            GamePhase.TURN -> 1
            GamePhase.RIVER -> 1
            GamePhase.SHOWDOWN, GamePhase.HAND_COMPLETE -> 0
        }
    }
}