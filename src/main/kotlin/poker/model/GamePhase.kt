package poker.model

enum class GamePhase {
    PREFLOP,
    FLOP,
    TURN,
    RIVER,
    SHOWDOWN,
    HAND_COMPLETE;

    fun next(): GamePhase {
        check(this != SHOWDOWN && this != HAND_COMPLETE) {
            "Cannot advance from terminal phase: $this"
        }
        return entries[this.ordinal + 1]
    }
}

