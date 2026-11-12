package poker.model

class HandEvaluator {

    fun evaluate(hand: List<Card>): HandStrength {
        require(hand.size == 5) {
            "Hand must contain exactly 5 cards"
        }

        require(hand.toSet().size == 5) {
            "Hand must contain 5 distinct cards"
        }

        val straightTieBreaker = calculateStraightHighRank(hand)
        val isFlush = checkFlush(hand)
        val rankCounts = hand.groupingBy{ it.rank.value }.eachCount() // output: Map<Int, Int> rank -> count
        val maxCount = rankCounts.values.max()
        val countPattern = rankCounts.values.sortedDescending()

        val handCategory = when {
            straightTieBreaker != null && isFlush -> HandCategory.STRAIGHT_FLUSH
            maxCount == 4 -> HandCategory.FOUR_OF_A_KIND
            countPattern == listOf(3, 2) -> HandCategory.FULL_HOUSE
            isFlush -> HandCategory.FLUSH
            straightTieBreaker != null -> HandCategory.STRAIGHT
            maxCount == 3 -> HandCategory.THREE_OF_A_KIND
            countPattern == listOf(2, 2, 1) -> HandCategory.TWO_PAIR
            maxCount == 2 -> HandCategory.ONE_PAIR
            else -> HandCategory.HIGH_CARD
        }

        val tieBreakers = rankCounts.entries
            .sortedWith(
                compareByDescending<Map.Entry<Int,Int>> { it.value }
                    .thenByDescending { it.key }
            )
            .map { it.key }

        val finalTieBreakers = when (handCategory) {
            HandCategory.STRAIGHT_FLUSH, HandCategory.STRAIGHT -> listOf(
                checkNotNull(straightTieBreaker) { "Straight hand must have a valid high rank" }
            )
            else -> tieBreakers
        }

        return HandStrength(handCategory, finalTieBreakers)

    }

    /**
     * evaluate if the hand is a straight,
     * return the highest rank if it is
     * else return null
     */
    private fun calculateStraightHighRank(hand: List<Card>): Int? {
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

    /**
     * evaluate if the hand is a flush (同花)
     * return true if is, false else.
     */
    private fun checkFlush(hand: List<Card>): Boolean {
        return hand.map { it.suit }.toSet().size == 1
    }

}