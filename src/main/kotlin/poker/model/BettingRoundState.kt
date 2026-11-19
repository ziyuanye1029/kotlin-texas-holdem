package poker.model

data class BettingRoundState (
    val currentBet: Int,
    val contributions: Map<String, Int>,
    val playersPendingAction: List<String>,
    val lastRaiseSize: Int
) {
    val currentPlayerId: String?
        get() = playersPendingAction.firstOrNull()

    init {
        require(currentBet >= 0) {
            "Current bet cannot be negative"
        }

        require(contributions.entries.all { it.value >= 0 }) {
            "Contribution value cannot be negative"
        }

        require(contributions.keys.all { it.isNotBlank() }) {
            "Contribution player's id cannot be blank"
        }

        require(playersPendingAction.all { it.isNotBlank() }) {
            "Player's id cannot be blank"
        }

        require(playersPendingAction.toSet().size == playersPendingAction.size) {
            "Pending player's id must be unique"
        }

        require(lastRaiseSize >= 0) {
            "Last raise size cannot be negative"
        }

        require(
            playersPendingAction.all { it in contributions }
        ) {
            "Pending players must exist in contributions"
        }
    }
}