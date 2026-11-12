package poker.model

class HandEvaluator {

    fun evaluate(hand: List<Card>): HandStrength {
        require(hand.size == 5) {
            "Hand must contain 5 exact cards"
        }

        require(hand.toSet().size == 5) {
            "Hand must contain 5 distinct cards"
        }


    }

    /**
     * evaluate if the hand is a straight,
     * return the highest rank if it is
     * else return null
     */
    private fun straightHighRank(hand: List<Card>): Int? {
        val ranks = hand.map { it.rank.value }

        if (ranks.distinct().size != 5) return null // we need 5 distinct ranks

        val maxRank = ranks.max()
        val minRank = ranks.min()

        return when {
            maxRank - minRank == 4 -> maxRank
            ranks.toSet() == setOf(14, 2, 3, 4, 5) -> 5
            else -> null
        }
    }
}