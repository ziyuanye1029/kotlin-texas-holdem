# M4.5 — GameEngine Integration: Architecture & Design

**Project:** Kotlin Texas Hold'em  
**Document status:** Living design document — architecture agreed; WS1 largely designed; WS2 and WS3 pending detailed design  
**Implementation status:** Design only. This document does not imply that M4.5 code or tests have been implemented.

## 1. Objective and Scope

M4.5 integrates the existing betting model and pure `BettingEngine` with the hand-level `GameEngine` so player actions change a coherent, validated `GameState`, and betting rounds can advance through a hand.

The work is split into three interdependent workstreams:

| Workstream | Name | Core question | Expected outcome |
|---|---|---|---|
| **WS1** | **State Model & Lifecycle** | What state is held, and how is it initialized and maintained? | A `GameState V2` model, its invariants, dealer/seat semantics, and street-level betting state initialization. |
| **WS2** | **Action Orchestration** | How does one player action update the entire hand consistently? | A GameEngine action entry point, validation, BettingEngine delegation, synchronized chip/pot/fold updates, and atomic commits. |
| **WS3** | **Round & Hand Lifecycle** | When does the hand advance or end? | Betting-round completion, guarded phase transitions, early hand termination, and showdown boundaries. |

A subsequent **WS4 — Integration Tests** will verify that these components work together across realistic action sequences.

### 1.1 Architectural responsibility boundaries

- **`GameState`**: Single source of truth for a hand; owns player states, community cards, cumulative pot, dealer, phase, and current betting-round state.
- **`BettingRoundState`**: State of a single betting street, including current bet, per-street contributions, the ordered pending-action queue, and last raise size.
- **`BettingRules`**: Pure rules for deciding whether individual betting operations are legal and for computing amounts.
- **`BettingEngine`**: Pure transformations of `BettingRoundState` for CHECK, FOLD, CALL, BET, and RAISE. It does **not** own the cumulative pot or player chip balances.
- **`GameEngine`**: Orchestrates validation and whole-hand state changes, owns the commit boundary, and controls hand progression.

### 1.2 Implementation strategy

1. Complete an architecture-level review of WS1–WS3 before writing M4.5 implementation code.
2. Record **Decided**, **Open**, and **Deferred** items in this document.
3. Reconcile cross-workstream requirements and freeze the coherent core design.
4. Implement in dependency order: **WS1 → WS2 → WS3 → WS4 tests**.

---

## 2. WS1 — State Model & Lifecycle (Detailed Design)

**Design status:** Largely decided; implementation and some cross-workstream edges remain open.

### 2.1 GameState V2

The existing M3 state is:

```kotlin
data class GameState(
    val phase: GamePhase,
    val players: List<PlayerState>,
    val communityCards: List<Card>,
    val pot: Int
)
```

**Proposed V2 structure (Decided at the design level):**

```kotlin
data class GameState(
    val phase: GamePhase,
    val players: List<PlayerState>,
    val communityCards: List<Card>,
    val pot: Int,
    val dealerPlayerId: String,
    val bettingRound: BettingRoundState?
)
```

| Field | Meaning | Design decision |
|---|---|---|
| `phase` | Current hand phase | Continue to use `GamePhase`; possible terminal-state extension is open. |
| `players` | All participants in the current hand, in stable seat order | Folded players remain in the list; no separate `activePlayers` field. |
| `communityCards` | Community cards revealed so far | Retained from M3. |
| `pot` | Total chips contributed across the hand | Cumulative across streets; never reset at a street transition. |
| `dealerPlayerId` | Dealer button for the current hand | Remains fixed across streets and can belong to a folded player. |
| `bettingRound` | Betting state for the current street | Nullable; expected non-null on active betting streets and null at showdown. |

**Single source of truth:** Do not maintain an independently mutable `currentBettingRound` alongside `GameState.bettingRound` inside GameEngine.

### 2.2 Player collections and terminology

These collections are distinct; only the canonical state and pending-action queue need storage.

| Concept | Meaning | Source |
|---|---|---|
| **Hand participants / `players`** | Every participant in the current hand, including folded and all-in players | Stored in `GameState.players` |
| **`nonFoldedPlayers`** | Participants who have not folded | Derived from `players` using `!isFolded` |
| **`eligibleToActPlayers`** | Participants who have not folded and have chips to act | Derived from `players` using `!isFolded && chips > 0` (within the current simplified model) |
| **`playersPendingAction`** | Players who are required to act *now*, in action order | Stored in `BettingRoundState` |

Example:

```text
Alice:   isFolded = false, chips = 500
Bob:     isFolded = false, chips = 0   // All-in
Charlie: isFolded = true,  chips = 300
```

`nonFoldedPlayers = [Alice, Bob]`; `eligibleToActPlayers = [Alice]`. Bob stays eligible for showdown even though Bob cannot take another betting action. Charlie remains a hand participant and retains previously paid contributions.

`eligibleToActPlayers` and `playersPendingAction` are **not equivalent**. Someone may have chips but have no pending obligation, and a street can be complete while its betting-round object is still present.

> **Boundary note:** Treating `chips == 0` as all-in is a simplified assumption. Full short-stack/all-in rules and side pots are deferred.

### 2.3 Dealer and seat order

**Decided:**

- The order of `GameState.players` is the stable seat order within the current hand.
- `dealerPlayerId` is stored in `GameState`, not maintained only as an ephemeral GameEngine variable.
- The dealer stays the same through PREFLOP, FLOP, TURN, and RIVER of a hand.
- A dealer who folds **remains** the hand's dealer.
- GameEngine manages dealer rotation **between hands**, not between streets.
- No separate `seatOrder` field is needed for the current single-hand state.

**Action-order policy:**

- **PREFLOP:** Typically begins with the first eligible player to the left of the big blind.
- **FLOP / TURN / RIVER:** Begins with the first eligible player to the dealer's left, continuing clockwise and skipping players who cannot act.
- The pending queue must follow this seat-relative order, rather than simply copying the `players` list unchanged.

For example, seats are `Alice (dealer) → Bob → Charlie → David`; Bob has folded. Postflop action order is `Charlie → David → Alice` if all three are eligible to act.

**Dealer rotation across hands:** Find the next seated player clockwise from the former dealer position. A circular rotation approach was discussed:

```kotlin
val index = seatOrder.indexOf(dealerPlayerId)
val rotated = seatOrder.drop(index + 1) + seatOrder.take(index + 1)
val nextDealer = rotated.first { it in seatedPlayerIds }
```

This is a conceptual algorithm, not an implemented API. If a former dealer has left the table, locating their prior seat requires preserving table-level seat history outside the current-hand-only `players` model.

**Open:** The table/session-level representation required to support players joining or leaving between hands. It is not required to claim that full multi-hand rotation is implemented in WS1.

### 2.4 BettingRoundState lifecycle

Each betting street has its own `BettingRoundState`:

```kotlin
data class BettingRoundState(
    val currentBet: Int,
    val contributions: Map<String, Int>,
    val playersPendingAction: List<String>,
    val lastRaiseSize: Int
)
```

The above structure was designed in M4.2 and already exists in the project. Its important semantics are:

- `currentBet`: highest required total contribution for this street.
- `contributions`: how much each represented player has contributed **during this street**, not over the entire hand.
- `playersPendingAction`: ordered queue of players who still owe a decision.
- `lastRaiseSize`: amount used by betting rules to determine the minimum next full raise.

**Decided lifecycle:**

1. Starting a hand initializes PREFLOP betting state after dealing hole cards.
2. Entering FLOP, TURN, or RIVER creates a **fresh** betting-round state.
3. New postflop streets start with `currentBet = 0`, all per-street contributions reset to `0`, and `lastRaiseSize = 0`.
4. Their pending-action queues are constructed from dealer-relative action order and currently eligible players.
5. The **cumulative** `GameState.pot` and player balances are **not reset** at a street transition.
6. PREFLOP is special because of small/big blinds; full blind posting and its consequences are deferred rather than silently assumed to be implemented.

Example of a *conceptual* new postflop state:

```kotlin
BettingRoundState(
    currentBet = 0,
    contributions = mapOf(
        "Alice" to 0,
        "Bob" to 0,
        "Charlie" to 0
    ),
    playersPendingAction = listOf("Bob", "Charlie", "Alice"),
    lastRaiseSize = 0
)
```

This example assumes all listed players are eligible and Bob acts first relative to dealer Alice. A folded player's contribution may also remain represented as `0`; the key requirement is that contributions do not reference unknown hand participants.

### 2.5 Nullable betting-round state

**Decided current contract:**

| Phase | Expected `bettingRound` |
|---|---|
| PREFLOP | Non-null |
| FLOP | Non-null |
| TURN | Non-null |
| RIVER | Non-null |
| SHOWDOWN | `null` |

Two conditions must not be confused:

```kotlin
bettingRound != null                   // A betting-round state exists.
bettingRound.playersPendingAction.isEmpty() // No further action is queued.
```

A betting round can be **complete but not yet transitioned** to the next phase. During that interval, its state remains non-null with an empty pending queue.

**Open cross-workstream point:** How early hand termination is represented (e.g., a future `HAND_COMPLETE` phase) must be resolved in WS3 and then reflected in the nullability/invariant contract. The table above describes the agreed *current* phases, not a final exhaustive terminal-state model.

### 2.6 GameState invariants

These checks were agreed in discussion; they are **design requirements**, not assertions that implementation exists.

| Invariant | Rationale |
|---|---|
| Player IDs in `players` must be unique. | Stable, unambiguous identity across all references. |
| `dealerPlayerId` must reference a player in `players`. | Dealer cannot refer to an unknown hand participant; a folded dealer remains valid. |
| `bettingRound != null` for PREFLOP, FLOP, TURN, and RIVER. | Active betting phases carry a current street state, even when no actions remain. |
| `bettingRound == null` for SHOWDOWN. | No betting occurs during showdown in the current phase model. |
| `pot >= 0`. | Negative cumulative pot is invalid. |
| If `bettingRound != null`, `pot >= sum(bettingRound.contributions.values)`. | The pot already includes all chips contributed during the current street (and potentially prior streets). |
| Every ID in `bettingRound.contributions` must appear in `players`. | Contributions cannot refer to unknown hand participants. |
| Folded players **may** remain in `contributions`. | Folding does not refund or erase money already committed to the pot. |
| Folded players must **not** appear in `playersPendingAction`. | They cannot take another betting action this hand. |

Previously established `BettingRoundState` invariants should also remain enforced (nonnegative bets and contributions, distinct pending-player IDs, and pending IDs present in its contributions map).

**Important limitation:** `pot >= contributions.sum()` is necessary but not sufficient to prove complete accounting correctness. The GameEngine commit path and integration tests must ensure exact chip transfer and prevent double-counting.

**Further implementation review:** Validate whether `communityCards` count should be constrained by `phase`, how to avoid integer overflow in totals, and whether additional global consistency checks are useful. These were not individually agreed as finalized WS1 decisions.

### 2.7 Fold and financial-state semantics

**Decided:**

- Folding changes the player's fold status, **not** their historical/current-street contribution.
- Contributions already paid stay in the cumulative pot.
- A folded participant remains in `GameState.players` for the rest of the hand.
- A folded participant is removed from future pending-action queues.
- A folded dealer remains the dealer until the hand ends.

### 2.8 Copy-before-Commit (shared WS1/WS2 principle)

A GameEngine operation constructs candidate immutable snapshots, validates them, and commits only once:

```text
Validate → Compute next BettingRoundState → Compute next players/pot
         → Build and validate next GameState → Commit once
```

The intended commit boundary is a single replacement such as:

```kotlin
currentState = nextGameState
```

Any failed validation must leave the original state unchanged. This is a shared architectural rule; WS2 will specify the action orchestration path in detail.

### 2.9 WS1 deliverables at implementation time

- Extend `GameState` with `dealerPlayerId` and nullable `bettingRound`.
- Implement applicable cross-field invariants and tests.
- Initialize the PREFLOP betting state when starting a hand, accounting for current simplified scope.
- Implement fresh per-street betting state creation and dealer-relative action order for postflop streets.
- Adapt existing M3 `startGame()` and `advancePhase()` behavior to the new state model once WS3 requirements are settled.

**Not yet implemented:** The WS1-specific changes above.

---

## 3. WS2 — Action Orchestration (Architecture Outline)

**Design status:** Responsibilities and atomicity principles agreed; detailed interface decisions pending.

**Goal:** Accept a player betting action and produce one coherent hand-level state transition.

### 3.1 Intended execution pipeline

```text
Player submits (playerId, BettingAction)
    ↓
GameEngine validates hand phase, player identity, action turn, and balance
    ↓
GameEngine delegates to pure BettingEngine
    ↓
BettingEngine produces new BettingRoundState
    ↓
GameEngine derives actual additional chips and updates player/pot/fold state
    ↓
Validate new GameState
    ↓
Single atomic commit
```

### 3.2 Existing building blocks

`BettingAction` already supports CHECK, FOLD, CALL, BET(amount), and RAISE(toAmount). `BettingEngine` has dedicated pure transformations for these actions.

**Proposed, not yet accepted API:**

```kotlin
fun applyAction(playerId: String, action: BettingAction): GameState
```

This was presented as the first WS2 design question; no decision has yet been made to prefer it over five separate public methods.

### 3.3 Agreed state-accounting rule

For a successful chip-paying action:

```kotlin
val additionalChips =
    nextBettingRound.contributions.getValue(playerId) -
    previousBettingRound.contributions.getValue(playerId)

val nextPlayerChips = previousPlayerChips - additionalChips
val nextPot = previousPot + additionalChips
```

Use the **delta** in contribution, never the full current-street contribution again, or chips will be double-counted. CHECK and FOLD normally have a zero monetary delta. Fold status must be synchronized into `PlayerState`.

### 3.4 WS2 open design questions

- **Action API:** One `applyAction(playerId, action)` or separate public methods?
- **Validation ownership:** Exact split between GameEngine preconditions and existing BettingRules/BettingEngine legality checks.
- **Failure behavior:** Exceptions versus an explicit result type; semantics for invalid turns or insufficient chips.
- **Commit behavior:** Exact sequence of candidate calculations and validation, ensuring no partial mutation.
- **Scope boundaries:** No accidental support for partial calls, short raises, all-in side pots, or refunds unless explicitly designed.

**WS2 acceptance target:** Every supported action updates `bettingRound`, `PlayerState.chips`, `PlayerState.isFolded`, and `pot` consistently, and invalid actions leave the hand unchanged.

---

## 4. WS3 — Round & Hand Lifecycle (Architecture Outline)

**Design status:** Broad requirements identified; detailed decisions pending.

**Goal:** Determine when a betting round is complete, when it is legal to advance phases, and when a hand terminates early.

### 4.1 Core responsibilities

1. **Betting round completion:** Detect that all required responses are finished, typically when `playersPendingAction` becomes empty, subject to special-case rules.
2. **Phase transition guard:** Prevent advancing while outstanding actions remain.
3. **Street initialization:** On a legal transition, reveal the appropriate community cards and initialize a fresh betting-round state using WS1 rules.
4. **Early termination:** If all but one player has folded, end the hand without requiring further betting or a contested showdown.
5. **Showdown boundary:** When betting concludes on RIVER (or relevant all-in cases), switch to the appropriate no-betting state.

### 4.2 Illustrative flow

```text
FLOP: Alice BET 100
      Bob CALL 100
      → pending queue empty
      → FLOP round complete
      → advance to TURN
      → fresh TURN BettingRoundState
```

A subsequent RAISE must re-open appropriate responses. A round does **not** complete merely because each player has acted once.

### 4.3 All-in and uncontested betting boundary

If Bob and Charlie have no chips remaining but have not folded, Alice cannot make meaningful additional bets that nobody can contest. Once any outstanding obligation to match an existing bet is settled, later streets can proceed without requiring Alice to CHECK repeatedly. All-in players remain eligible for showdown.

**Implementation scope remains deferred:** Full NLHE short-stack behavior, side pots, minimum-raise reopening with short all-ins, and financial settlement are not part of the current baseline.

### 4.4 WS3 open design questions

- **Terminal state:** Add `HAND_COMPLETE`, or represent an uncontested hand ending through another explicit state?
- **Transition API:** Does `advancePhase()` remain an explicit caller action, or should GameEngine auto-advance upon the last betting action?
- **No-action streets:** Exact contract for skipping empty or uncontestable betting rounds.
- **Hand termination vs. showdown:** Distinguish winning because all opponents folded from comparing hands at showdown.
- **Cross-WS1 invariants:** Define `bettingRound` nullability for any new terminal phase.
- **Scope:** Define the minimum all-in handling supported without asserting comprehensive poker settlement.

**WS3 acceptance target:** Legal phase progression, no premature transitions, early hand termination when only one player remains, and correct handling of rounds without remaining actions within the chosen simplified ruleset.

---

## 5. Cross-Workstream Decisions and Dependencies

| Topic | Dependency | Current status |
|---|---|---|
| `GameState` owns `bettingRound` | WS2 must update it by replacing hand state | **Decided** |
| Per-street contributions; cumulative pot | WS2 computes chip deltas; WS3 resets contributions on transitions | **Decided** |
| Stable seat order and dealer | WS1 models them; WS3 uses them for street action order | **Decided for a single hand** |
| Folded players remain in state | WS2 sets fold status; WS3 excludes them from action queues | **Decided** |
| Active phase requires non-null `bettingRound` | WS3 transitions must respect this | **Decided for current phases** |
| Early termination representation | May require new phase and updated WS1 invariants | **Open — WS3** |
| Public action and transition APIs | Determine orchestration boundaries and tests | **Open — WS2/WS3** |
| Blind initialization and full all-in accounting | Affect first-street initialization and settlement | **Deferred** |

### Key design-risk checkpoint

Before implementing WS1, reconcile the **terminal state**, **transition API**, and **no-action street** decisions in WS3. These are the most likely issues to require adjustments to `GamePhase`, `GameState` invariants, or betting-round initialization.

---

## 6. Deferred Scope

The following are recognized but not presumed implemented in M4.5:

- Complete small blind/big blind posting and special heads-up action order.
- Comprehensive no-limit Hold'em all-in and short-stack rules.
- Side-pot creation and settlement.
- Uncalled-bet refunds and detailed minimum-raise reopening logic for short all-ins.
- Pot distribution, rake, split pots, and full financial settlement.
- Multi-hand table/session management with joins, leaves, and persistent seat history.

These can become follow-up milestones after the core GameEngine integration is stable.

---

## 7. Design Review Checklist

- [x] Define WS1–WS3 responsibility boundaries.
- [x] Specify proposed `GameState V2` and core WS1 invariants.
- [x] Establish dealer, seat, player-list, and contribution semantics.
- [x] Establish a single-source-of-truth and copy-before-commit policy.
- [ ] Confirm WS2 public action API, validation split, and error model.
- [ ] Confirm WS3 terminal state, advance policy, and no-action-street behavior.
- [ ] Reconcile WS3 decisions with WS1 invariants and model fields.
- [ ] Freeze design and begin WS1 implementation.
- [ ] Implement WS2 and WS3.
- [ ] Add WS4 integration tests.

---

*This document reflects decisions and open questions from the design discussion. It deliberately distinguishes agreed rules from proposed interfaces and deferred poker features.*
