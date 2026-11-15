package poker.model

enum class GamePhase {
    PREFLOP,
    FLOP,
    TURN,
    RIVER,
    SHOWDOWN;

    fun next(): GamePhase {
        check(this != SHOWDOWN) {
            "Cannot advance beyond SHOWDOWN"
        }
        return entries[this.ordinal + 1]
    }
}

