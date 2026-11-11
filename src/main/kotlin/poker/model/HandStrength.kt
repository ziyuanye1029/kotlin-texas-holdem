package poker.model

data class HandStrength(val category: HandCategory, val tieBreakers: List<Int>): Comparable<HandStrength>{

    override fun compareTo(other: HandStrength): Int {
        // 先比较牌型
        if (category.strength != other.category.strength){
            return category.strength.compareTo(other.category.strength)
        }
        // 同牌型逐个比较
//        var i = 0
//        while (i < tieBreakers.size && i < other.tieBreakers.size){
//            if (tieBreakers[i] > other.tieBreakers[i]){
//                return 1
//            } else if (tieBreakers[i] < other.tieBreakers[i]){
//                return -1
//            } else {
//                i++
//            }
//        }
        for ((a, b) in tieBreakers.zip(other.tieBreakers)){
            val comparison = a.compareTo(b)

            if (comparison != 0) {
                return comparison
            }
        }

        return tieBreakers.size.compareTo(other.tieBreakers.size)
    }
}