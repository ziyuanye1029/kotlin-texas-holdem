package poker.model

class Deck private constructor(
    private val cards: MutableList<Card>
){

    constructor(): this(generateCards())

    companion object {
        private fun generateCards(): MutableList<Card> {
            return Suit.entries.flatMap {
                    suit -> Rank.entries.map { rank ->
                        Card(suit, rank) }
            }.toMutableList()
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

        return List(count) {draw()}
    }

    fun remaining(): Int {
        return cards.size
    }

    fun copy(): Deck = Deck(cards.toMutableList())
}