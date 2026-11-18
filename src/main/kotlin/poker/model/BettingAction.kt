package poker.model

sealed interface BettingAction {
    val playerId: String

    fun validatePlayerId() {
        require(playerId.isNotBlank()) {
            "Player ID cannot be blank"
        }
    }

    data class Check(
        override val playerId: String
    ) : BettingAction {
        init {
            validatePlayerId()
        }
    }

    data class Fold(
        override val playerId: String
    ) : BettingAction {
        init {
            validatePlayerId()
        }
    }

    data class Bet(
        override val playerId: String,
        val amount: Int
    ) : BettingAction {
        init {
            validatePlayerId()

            require(amount > 0) {
                "Bet amount must be positive"
            }
        }
    }

    data class Call(
        override val playerId: String
        // 实际跟注金额由规则计算
    ) : BettingAction {
        init {
            validatePlayerId()
        }
    }

    data class Raise(
        override val playerId: String,
        val toAmount: Int
    ) : BettingAction {
        init {
            validatePlayerId()

            require(toAmount > 0) {
                "Raise amount must be positive"
            }
        }
    }
}