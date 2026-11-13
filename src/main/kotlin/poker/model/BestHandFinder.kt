package poker.model


class BestHandFinder {

    private val evaluator = HandEvaluator()

    fun findBestHand(cards: List<Card>): HandStrength {
        require(cards.size == 7) {
            "A valid game needs to have 7 cards in total"
        }

        require(cards.toSet().size == 7) {
            "No duplicate cards allowed"
        }

        var bestHand: HandStrength? = null

        fun dfsHelper(index: Int, currList: MutableList<Card>) {
            if (currList.size == 5){
                val currStrength = evaluator.evaluate(currList)

                val previousBest = bestHand

                if (previousBest == null || currStrength > previousBest) {
                    bestHand = currStrength
                }
                return
            }
            if (index >= cards.size) return

            //pruning: not enough remaining cards
            if (cards.size - index < 5 - cards.size) return

            for (i in index until cards.size) {
                currList.add(cards[i])
                dfsHelper(i + 1, currList)
                currList.removeAt(currList.size - 1)
            }
        }
        dfsHelper(0, mutableListOf())


        return checkNotNull(bestHand) {
            "Best-strength hand should be non-null"
        }
    }



}