# Kotlin Texas Hold'em — Development Log

**Date:** 2026-11-11  
**Module:** M2 — Hand Evaluator  
**Current Progress:** M2.1 Complete / M2.2 Implementation Complete, Tests Pending

## Hand Evaluator Design
- Input: List<Card> | list of 5 cards
- Output: HandValue = HandStrength + rankValues
- How to Eval: overwrite compareTo in HandValue

  | HandStrength | 比较序列示例                                    |
  |---|-------------------------------------------|
  | Full House | [三条点数, 对子点数]                              |
  | Two Pair | [大对子, 小对子, Kicker]                        |
  | Straight | [顺子最高有效点数]                                |
  | Flush | [最大牌, 第二大牌, …, 最小牌] lexicographical order |


## 1. 今日完成

### M2.1 — HandCategory ✅

定义了德州扑克的 9 种基本牌型，使用 `strength` 表示牌型强度，数值越大，牌型越强。

```kotlin
enum class HandCategory(val strength: Int) {
    STRAIGHT_FLUSH(8),
    FOUR_OF_A_KIND(7),
    FULL_HOUSE(6),
    FLUSH(5),
    STRAIGHT(4),
    THREE_OF_A_KIND(3),
    TWO_PAIR(2),
    ONE_PAIR(1),
    HIGH_CARD(0)
}
```

**设计决定：**

- 不单独定义 `ROYAL_FLUSH`，因为它是 A-high Straight Flush。
- 不同花色之间没有大小之分。
- `HandCategory` 只负责定义牌型类别及其强度。

### M2.2 — HandStrength ✅（待测试）

设计了 `HandStrength` 数据类：

- `category: HandCategory`：牌型类别
- `tieBreakers: List<Int>`：按照牌型比较优先级排列的点数序列
- `Comparable<HandStrength>`：允许通过 `>`、`<` 等运算符比较牌力

比较规则：

1. 先比较 `category.strength`。
2. 如果牌型相同，则按照 Lexicographical Order（字典序）比较 `tieBreakers`。
3. 找到第一个不相同的元素，立即返回比较结果。
4. 如果共同前缀完全相同，则比较 List 长度。
5. 两者完全相同，则返回 `0`。

使用 `zip()` + Destructuring Declaration 重构了原来的 `while` 循环。

当前实现：

```kotlin
package poker.model

data class HandStrength(
    val category: HandCategory,
    val tieBreakers: List<Int>
) : Comparable<HandStrength> {

    override fun compareTo(other: HandStrength): Int {
        // 先比较牌型
        if (category.strength != other.category.strength) {
            return category.strength.compareTo(other.category.strength)
        }

        // 同牌型逐个比较
        for ((a, b) in tieBreakers.zip(other.tieBreakers)) {
            val comparison = a.compareTo(b)
            if (comparison != 0) return comparison
        }

        return tieBreakers.size.compareTo(other.tieBreakers.size)
    }
}
```

**Code Review:** 逻辑通过，尚未运行单元测试。

## 2. 今日 Kotlin 知识点

### Comparable 和 compareTo()

`Comparable<T>` 定义对象之间的自然排序规则。

`compareTo()` 返回：

- 负数：当前对象更小
- `0`：两者相等
- 正数：当前对象更大

Kotlin 的 `>`、`<`、`>=`、`<=` 运算符依赖 `compareTo()`。

### Structural Equality vs Referential Equality

- `==`：结构相等，使用 `equals()`
- `===`：引用相等，判断是否为同一对象
- `data class` 自动生成 `equals()` 和 `hashCode()`

对于 `HandStrength`，需要保证有效牌力结果的 `compareTo() == 0` 与 `==` 语义一致。

### Elvis Operator (`?:`)

```kotlin
a ?: b
```

如果左边不为 `null`，返回左边；否则返回右边。

理解了：

```kotlin
a?.equals(b) ?: (b === null)
```

这是 Kotlin 结构相等比较的一种语义表达。

### zip()

将两个 List 对应位置的元素配对：

```kotlin
listOf(1, 2).zip(listOf("A", "B"))
// [(1, A), (2, B)]
```

返回 `List<Pair<A, B>>`，只配对到较短 List 的末尾。

### Destructuring Declaration

通过 `componentN()` 获取对象中的对应值。

```kotlin
val (a, b) = Pair(14, 9)
```

相当于：

```kotlin
val a = pair.component1()
val b = pair.component2()
```

`Pair` 和 `data class` 都支持解构声明。

### Lexicographical Comparison

逐个比较两个序列，在第一个不同的位置决定大小。

对于扑克比较，`tieBreakers` 必须按照牌型规则进行规范化，而不一定只是简单的数字降序。

## 3. 明日任务 — HandStrengthTest

**目标：** 为 `HandStrength.compareTo()` 编写单元测试，验证比较结果和相等性行为。

### 核心测试（P0）

- [x] **TC01 — Different Categories**  
  Flush vs Straight。预期 Flush 获胜。

- [x] **TC02 — First TieBreaker Differs**  
  一对 A vs 一对 K。预期一对 A 获胜。

- [x] **TC03 — Middle TieBreaker Differs**  
  两对 A、9 vs 两对 A、8。预期 A、9 获胜，即使后者 kicker 更大。

- [x] **TC04 — Last TieBreaker Differs**  
  一对 A，kickers K-Q-9 vs 一对 A，kickers K-Q-8。预期前者获胜。

- [x] **TC05 — Identical Strength**  
  两个相同的 `HandStrength`。预期 `compareTo() == 0`。

### 比较性质与边界测试（P1）

- [x] **TC06 — Reverse Comparison**  
  如果 `a > b`，那么 `b < a`。

- [x] **TC07 — Equality Consistency**  
  两个独立创建、内容相同的 `HandStrength`。预期 `a == b` 且 `a.compareTo(b) == 0`。

- [x] **TC08 — Different TieBreaker Lengths**  
  相同类别下 `[14, 13]` vs `[14, 13, 12]`。预期较长序列更大。属于防御性测试，输入并非规范化的合法牌型表示。

### 额外测试（P2）

- [x] **TC09 — Transitivity**  
  如果 `A > B` 且 `B > C`，那么 `A > C`。

- [x] **TC10 — Equal Category, Different TieBreakers**  
  两个牌型类别相同、比较序列不同的结果，预期 `a != b` 且 `compareTo()` 不为 `0`。

- [x] **TC11 — Category Takes Priority**  
  即使较弱类别拥有更大的 tie-breaker 数值，较强类别仍然获胜。

- [x] **TC12 — List Order Matters**  
  `[14, 13, 9]` 和 `[13, 14, 9]` 应当被视为不同的有序序列。此案例用于验证 `List.equals()`，不代表这两组序列都是同一牌型下的有效规范化结果。

**测试完成标准：**

- 所有测试通过。
- `./gradlew test` 成功。
- 确认比较逻辑符合德州扑克牌型规则。
- 提交 Git commit。

## 4. 下一阶段 — M2.3 HandEvaluator

**状态：Not Started**

目标：接受五张 `Card`，识别实际牌型，并生成规范化的 `HandStrength`。

职责划分：

| Component | Responsibility |
|---|---|
| `HandCategory` | 定义牌型及强度 |
| `HandStrength` | 表示牌力并比较大小 |
| `HandEvaluator` | 从实际的 Card 列表计算牌力 |

后续还需要支持从七张牌中选出最强的五张组合。

## M2 — HandStrength TieBreaker Convention

### 设计原则

`HandStrength` 由两个字段组成：

```kotlin
data class HandStrength(
    val category: HandCategory,
    val tieBreakers: List<Int>
)
```

- `category`：牌型类别，使用 `strength` 比较强弱。
- `tieBreakers`：同一牌型内部的比较序列。
- `Rank` 的数值范围为 `2–14`，其中 `J=11`、`Q=12`、`K=13`、`A=14`。
- `tieBreakers` 必须按照**扑克规则的比较优先级**排列，不一定是简单的数值降序。
- 同一个 `HandCategory` 的 `tieBreakers` 必须具有固定长度。
- 花色不参与牌力比较。

### 各牌型 TieBreaker 格式（从强到弱）

| HandCategory | TieBreaker 格式 | 示例 |
|---|---|---|
| `STRAIGHT_FLUSH` | `[highestStraightRank]` | `[14]`：皇家同花顺 |
| `FOUR_OF_A_KIND` | `[fourRank, kicker]` | `[9, 14]`：四条 9 + A |
| `FULL_HOUSE` | `[threeRank, pairRank]` | `[13, 2]`：KKK22 |
| `FLUSH` | `[r1, r2, r3, r4, r5]` | `[14, 11, 9, 6, 2]` |
| `STRAIGHT` | `[highestStraightRank]` | `[10]`：6-7-8-9-10 |
| `THREE_OF_A_KIND` | `[threeRank, kicker1, kicker2]` | `[7, 14, 12]` |
| `TWO_PAIR` | `[highPair, lowPair, kicker]` | `[14, 9, 13]` |
| `ONE_PAIR` | `[pairRank, kicker1, kicker2, kicker3]` | `[14, 13, 9, 7]` |
| `HIGH_CARD` | `[r1, r2, r3, r4, r5]` | `[14, 12, 10, 7, 3]` |

### 排序约束

**1. Flush / High Card**

五张牌按 Rank 从大到小排列。

**2. One Pair / Three of a Kind / Four of a Kind**

优先放重复牌的 Rank，其余 Kicker 按从大到小排列。

**3. Two Pair**

优先放较大的对子，再放较小的对子，最后放 Kicker。

**4. Full House**

先放三条的 Rank，再放对子的 Rank。即使对子的 Rank 更大，也不改变顺序。

**5. Straight / Straight Flush**

只记录顺子的最高有效 Rank，不需要存储其余四张牌。

特殊情况：A-2-3-4-5（Wheel Straight）的最高有效 Rank 是 `5`，不是 `14`。

```text
A-K-Q-J-10 → [14]
9-8-7-6-5 → [9]
5-4-3-2-A → [5]
```

### 比较规则

`HandStrength.compareTo()`：

1. 比较 `category.strength`。
2. 如果类别相同，按照 Lexicographical Order 逐项比较 `tieBreakers`。
3. 第一个不同的值决定胜负。
4. 完全相同的有效比较序列代表平局。

### 设计约束

`HandEvaluator` 负责生成规范化的 `tieBreakers`。

`HandStrength` 只负责比较，不需要了解每种牌型的具体识别规则。

**注意：** `HandStrength` 当前没有进行输入合法性验证，因此这些格式约束需要由后续的 `HandEvaluator` 保证。

## 5. 项目总体进度

| Module | Status |
|---|---|
| M0 — Project Setup | ✅ Complete |
| M1 — Card & Deck | ✅ Complete |
| M2.1 — HandCategory | ✅ Complete |
| M2.2 — HandStrength | 🟡 Implementation Complete, Tests Pending |
| M2.3 — Five-Card HandEvaluator | ⬜ Not Started |
| M2 — Seven-Card Best Hand | ⬜ Not Started |
| M3 — Game Lifecycle | ⬜ Not Started |
| M4 — Betting Engine | ⬜ Not Started |
| M5 — Bot & UI | ⬜ Not Started |
| M6 — Integration & Polish | ⬜ Not Started |

### TODO — Test Coverage & GitHub Actions (After M2)

- [ ] Integrate a Kotlin code coverage tool (Kover or JaCoCo).
- [ ] Generate and inspect HTML coverage reports.
- [ ] Understand Line Coverage and Branch Coverage.
- [ ] Identify uncovered code paths and improve unit tests.
- [ ] Set minimum coverage thresholds (e.g., 80% Line Coverage).
- [ ] Configure GitHub Actions to automatically run build, unit tests, and coverage checks on Pull Requests.
- [ ] Fail CI when tests fail or coverage falls below the required threshold.

**Goal:** Gain hands-on experience with automated testing, code coverage analysis, and CI quality gates in a production-style Kotlin backend workflow.

## 6. 今日总结

完成了 `HandCategory` 和 `HandStrength` 的设计与实现。

重点学习了 Kotlin 的 `Comparable`、`compareTo()`、`equals()`、Elvis Operator、Safe Call、`zip()` 和 Destructuring Declaration。

通过 `zip()` 重构了字典序比较逻辑，并明确了 Hand Evaluator 与 Hand Strength 之间的职责边界。

**Next Step:** Implement `HandStrengthTest` before moving to `HandEvaluator`.