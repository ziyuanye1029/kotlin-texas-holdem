package poker.model

enum class Suit {
    SPADES, // 黑桃
    HEARTS, // 红桃
    DIAMONDS,  // 方块
    CLUBS // 梅花
}

enum class Rank(val value: Int){
    TWO(2),
    THREE(3),
    FOUR(4),
    FIVE(5),
    SIX(6),
    SEVEN(7),
    EIGHT(8),
    NINE(9),
    TEN(10),
    JACK(11),
    QUEEN(12),
    KING(13),
    ACE(14);

    fun isFaceCard(): Boolean = this == JACK || this == QUEEN || this == KING
}

data class Card(val suit: Suit, val rank: Rank)

