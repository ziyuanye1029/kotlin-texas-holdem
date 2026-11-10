//fun main(){
//    println("Welcome to Texas Hold'em!")
//}
import poker.model.Card
import poker.model.Rank
import poker.model.Suit
import poker.model.Deck

fun main() {
    val card1 = Card(Suit.SPADES, Rank.ACE)
    val card2 = Card(Suit.HEARTS, Rank.KING)

    println(card1)
    println(card2)

    println(card1.rank.value)
    println(card1 == card2)

    val deck = Deck()
    println(deck.remaining())
    deck.draw(50)
    try {
        deck.draw(3)
    } catch (e: IllegalArgumentException){
        println("Caught exception: ${e.message}")
    }

    println(deck.remaining())
}

