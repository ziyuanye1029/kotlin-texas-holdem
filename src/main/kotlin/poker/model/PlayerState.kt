package poker.model

data class PlayerState (val id: String, val chips: Int, val holeCards: List<Card> = emptyList(), val hasFolded: Boolean = false) {
    // check some conditions
    init {
        require(chips >= 0) {
            "Chips must be non-negative"
        }

        require(holeCards.size == 0 || holeCards.size == 2) {
            "Player can either have 0 or 2 hole cards"
        }

        require(holeCards.toSet().size == holeCards.size) {
            "Hole cards cannot be duplicate!"
        }

        require(id.isNotBlank()) {
            "Id cannot be blank"
        }
    }
}