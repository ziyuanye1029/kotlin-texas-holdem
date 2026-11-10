package poker.model

class Deck {
//    private val cards: MutableList<Card> =
//        Suit.entries.flatMap{
//            suit -> Rank.entries.map {rank -> Card(suit, rank)}
//        }.toMutableList()
    private val cards: MutableList<Card> = mutableListOf()
    init {
        for (suit in Suit.entries) {
            for (rank in Rank.entries){
                cards.add(Card(suit, rank))
            }
        }
    }

    fun shuffle(){
        cards.shuffle()
    }

    fun draw(): Card {
        check(cards.isNotEmpty()) {
            "Deck is empty!"
        }

        return cards.removeAt(cards.lastIndex)
    }

    fun draw(count: Int): List<Card> {
        require(count >= 0){
            "Count cannot be negative"
        }

        require(count <= cards.size){
            "Not enough cards"
        }

//        val result: MutableList<Card> = mutableListOf()
//        for (i in 1..count) {
//            result.add(cards.removeAt(cards.size - 1))
//        }
//        return result
        return List(count) {draw()}
    }

    fun remaining(): Int {
        return cards.size
    }
}