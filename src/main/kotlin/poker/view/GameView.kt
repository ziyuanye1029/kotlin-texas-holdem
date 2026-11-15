package poker.view

import poker.model.*

data class GameView (
    val phase: GamePhase?,
    val players: List<PlayerView>,
    val communityCards: List<Card>,
    val pot: Int
)