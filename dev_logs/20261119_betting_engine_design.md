# Betting System Design — 2026-11-19

**Project:** Kotlin Texas Hold’em  
**Milestone:** M4 — Betting System  
**Status:** Design discussion / proposed architecture; **not yet implemented**

## 1. Scope and goals

Extend the current GameEngine—which starts a hand, deals cards, exposes player-safe views, and advances through `PREFLOP → FLOP → TURN → RIVER → SHOWDOWN`—to handle real player betting actions.

The betting system must eventually:

- Accept player actions and validate them against the current betting state.
- Track player contributions, remaining chips, action order, and minimum raises.
- Determine when betting is complete and a game phase may advance.
- Support folding and early hand termination, then later all-ins and side pots.
- Preserve the existing copy-before-commit / immutable-snapshot design direction where practical.

**Rule set:** Standard no-limit Texas Hold’em (NLHE), initially simplified. Blind posting, full all-in rules, side pots, and settlement will be added incrementally rather than included in the first implementation.

## 2. Game rules discussed

### Betting actions

- **CHECK:** Legal when the player has nothing to call.
- **BET:** Open a betting round when there is no current wager to match.
- **CALL:** Add `currentBet - player's contribution` (subject to stack/all-in handling).
- **RAISE:** Increase the player's *total round contribution* to a declared `toAmount`.
- **FOLD:** Withdraw from the current hand; prior contributions normally remain in the pot.
- **ALL-IN:** A stack-dependent case to handle later; can occur as a bet, call, or raise and may create side pots.

Example: Alice BET 100, Bob CALL 100, Charlie RAISE TO 300. Alice owes `300 - 100 = 200` to call. If Charlie's raise increment was 200, a subsequent full raise would generally have to reach at least 500. A short all-in may be an exception and requires separate logic.

### Ending a betting round

A round is complete when every player still required to act has responded appropriately, and all players who remain eligible to act have matched the current wager (or are otherwise covered by fold/all-in handling). A fresh full raise can require earlier actors to respond again. **Do not treat one action per player as sufficient.**

If only one non-folded player remains, the hand ends immediately without further streets or showdown. If no remaining player can act because all are all-in, remaining cards can be dealt and the hand resolved without further betting.

### Contributions and pot

- `contributions[playerId]` tracks chips committed **within the current betting round**.
- `currentBet` is the current round's highest contribution to match, not the hand's total pot.
- A new street resets round contributions but does **not** refund chips or reset the hand's cumulative pot.
- Uncalled excess wagers may need to be returned on resolution; side-pot logic is deferred.

## 3. Architectural responsibilities

| Component | Responsibility | Status |
|---|---|---|
| `BettingAction` (`sealed interface`) | Typed action input: player ID and action-specific amount | Defined in M4.1; tests reviewed |
| `BettingRoundState` (`data class`) | Snapshot of the current street's betting state | Proposed |
| `BettingRules` | Pure/context-dependent legality checks and amount calculations | Planned |
| `BettingEngine` | Apply valid actions and produce updated betting state/chip totals | Proposed, not yet committed as a class |
| `GameEngine` | Coordinate hand lifecycle, dealing, views, betting and phase transitions | Existing; betting integration pending |

**Current architecture preference:** Keep the potentially complex betting transition logic separate from `GameEngine`; let `GameEngine` orchestrate it. The exact shape of `BettingEngine` can be decided after the state model and pure rules are solid, rather than creating a large mutable engine prematurely.

Conceptual flow:

```text
Player -> BettingAction
             |
             v
        GameEngine
             |
             v
     BettingRules + BettingRoundState
             |
             v
    Betting transition logic
             |
             v
    New state / chip updates
             |
             v
       GameEngine commit
```

## 4. BettingAction: selected data model

The project chose `sealed interface` over `enum class BettingActionType` plus a nullable amount. This makes amount-less and amount-bearing actions distinct types.

```kotlin
sealed interface BettingAction {
    val playerId: String

    data class Check(override val playerId: String) : BettingAction
    data class Fold(override val playerId: String) : BettingAction
    data class Call(override val playerId: String) : BettingAction
    data class Bet(override val playerId: String, val amount: Int) : BettingAction
    data class Raise(override val playerId: String, val toAmount: Int) : BettingAction
}
```

*The snippet shows the type shape only; actual classes additionally validate nonblank IDs, and `Bet`/`Raise` validate positive amounts in `init`.*

## 5. BettingRoundState: proposed data model

The user proposed four properties and **explicitly decided `playersPendingAction` must also represent action order**.

```kotlin
// Design sketch — implementation and invariants not finalized
 data class BettingRoundState(
    val currentBet: Int,
    val contributions: Map<String, Int>,
    val playersPendingAction: List<String>,
    val lastRaiseSize: Int
) {
    val currentPlayerId: String?
        get() = playersPendingAction.firstOrNull()
}
```

### Property semantics

| Property | Meaning |
|---|---|
| `currentBet` | Highest current-round amount that an active player needs to match |
| `contributions` | Per-player committed chips during this street |
| `playersPendingAction` | **Ordered** IDs of players who still must act or respond |
| `lastRaiseSize` | Most recent full wager/raise increment used to determine minimum full raise |
| `currentPlayerId` | Derived from the head of the ordered pending list; `null` when empty |

`Map` and `List` (read-only interfaces) are preferred to `MutableMap` / `MutableList` as exposed state attributes. Updating contributions or pending order should produce new values. Kotlin read-only collections do not, by themselves, guarantee deep immutability; avoid externally sharing mutable backing collections.

### Proposed validation

- `currentBet >= 0`.
- All `contributions` values are nonnegative.
- `lastRaiseSize >= 0` in the simplified initial model (later refine semantics for blinds/first bet).
- No duplicate IDs in `playersPendingAction`.
- Next: consider ensuring all pending IDs are known participants, contributions reflect valid players, and state consistency; this may require checking against broader game state rather than just the data class.

### Pending-action order

A pending list is **not a naive round-robin queue**. Betting and raising may create new obligations for players who already acted.

Corrected example:

```text
Initial:                 [Alice, Bob, Charlie]
Alice BET 100:           [Bob, Charlie]         // Alice has acted
Bob CALL 100:            [Charlie]
Charlie RAISE TO 300:    [Alice, Bob]           // New responses required
Alice CALL 200:          [Bob]
Bob CALL 200:            []                     // Round complete
```

The list must respect seat/action order and exclude players who folded or cannot act because they are all-in. The first element can drive `currentPlayerId` without keeping a duplicated mutable field.

## 6. Rules and engine implementation sequence (proposed)

1. **M4.2:** Implement `BettingRoundState` and its basic local invariants; add construction/validation tests.
2. **M4.3:** Implement basic `BettingRules` for legal actions, call amount, minimum raise and completion checks.
3. **M4.4:** Implement transitions (`Check`, `Bet`, `Call`, `Raise`, `Fold`) with immutable next-state preparation and tests for ordering/reopening action.
4. **M4.5:** Integrate with `GameEngine`, restricting phase advance until the betting round is finished.
5. **Later:** Blinds/dealer seating, full all-in rules, side pots, uncalled bet returns, and payouts/showdown.

## 7. Open design questions

- Where to store betting state within `GameState`, and how to update `PlayerState.chips` and `pot` consistently?
- How to represent blinds and initial minimum bet/raise size?
- How to rebuild the pending queue after a full raise vs. an insufficient all-in raise?
- How to track folded/all-in players and conclude a hand early?
- Should `BettingEngine` be a stateless transition component returning new snapshots or an instance with its own state? **Prefer deferring this decision until the state/rules tests are written.**

## Next coding task

Implement only the `BettingRoundState` data class with the ordered `playersPendingAction`, derived `currentPlayerId`, and initial `init` validations. Do not implement betting transitions yet.
