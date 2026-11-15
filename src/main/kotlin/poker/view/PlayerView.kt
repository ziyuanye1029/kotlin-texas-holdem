package poker.view

import poker.model.*

data class PlayerView (
    // Alice 能通过这个 view 看到自己的底牌, 看不到 Bob 的底牌
    val id: String,
    val chips: Int,
    val holeCards: List<Card>?,
    val hasFolded: Boolean
)