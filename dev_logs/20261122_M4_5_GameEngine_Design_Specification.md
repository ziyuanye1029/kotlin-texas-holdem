# M4.5 — GameEngine Integration: Design Specification

**Project:** Kotlin Texas Hold'em  
**Version:** Design review consolidation — 2026-11-22  
**Status:** WS1–WS3 principal decisions agreed; implementation not started  
**Companion:** [`M4_5_Implementation_Plan.md`](M4_5_Implementation_Plan.md)

> **Status vocabulary:** **DECIDED** = expressly agreed design; **REVIEW REQUIRED** = implementation-level contract or edge case to verify before/while coding; **DEFERRED** = deliberately outside M4.5. This document describes intended design, not implemented code.

## 1. Overview

M4.5 connects the existing hand-level `GameEngine` (M3) to the immutable betting system (M4.1–M4.4). Its objective is to make player betting actions affect the complete hand consistently, and to move safely between betting streets.

| Workstream | Responsibility | Deliverable |
|---|---|---|
| **WS1 — State Model & Lifecycle** | Canonical hand model, identities, dealer, phase/round representation, initialization, invariants | `GameState V2` and street-state initialization policy |
| **WS2 — Action Orchestration** | Action entry point, validation, pure BettingEngine delegation, monetary/fold synchronization, atomic commit | `GameEngine.applyAction(playerId, action)` |
| **WS3 — Round & Hand Lifecycle** | Completion detection, explicit phase transitions, early fold termination, showdown boundary | Guarded `advancePhase()` and termination logic |
| **WS4 — Integration Tests** | End-to-end state and accounting verification across actions and streets | Reproducible tests for the integrated engine |

### 1.1 Ownership boundaries — DECIDED

- **`GameState`** is the single source of truth for the *current hand*; stores phase, ordered participants, community cards, cumulative pot, dealer ID, current betting round.
- **`PlayerState`** stores each player's identity, current chip balance, fold status, and existing M3 player data. Do not duplicate fold/active flags in GameState.
- **`BettingRoundState`** stores only *one street's* `currentBet`, contributions, ordered pending actions, and last raise size.
- **`BettingRules`** owns betting legality/minimum calculations from M4.3.
- **`BettingEngine`** owns pure `applyCheck`, `applyFold`, `applyCall`, `applyBet`, `applyRaise` transitions from M4.4; it does not pay chips or modify the cumulative pot.
- **`GameEngine`** owns hand-level context, affordable actions, action eligibility, candidate state construction, and the single commit boundary. No second mutable copy of `BettingRoundState`.

### 1.2 Intended control flow

```text
Player → GameEngine.applyAction(playerId, BettingAction)
             │
             ├─ validate phase, player, turn, betting rules, affordability
             ├─ dispatch to existing BettingEngine.applyXXX(...) [pure]
             ├─ compute actual contribution delta
             ├─ build player / pot / fold updates
             ├─ normalize pending queue using updated player eligibility
             ├─ possibly end hand immediately if one non-folded player remains
             ├─ validate complete candidate GameState
             └─ commit currentState = candidate [once]

Normal street completion: empty pending queue → caller invokes advancePhase()
Early termination: final opponent folds → applyAction commits HAND_COMPLETE directly
```

---

## 2. WS1 — State Model & Lifecycle

### 2.1 GameState V2 — DECIDED

Current M3 representation:

```kotlin
data class GameState(
    val phase: GamePhase,
    val players: List<PlayerState>,
    val communityCards: List<Card>,
    val pot: Int
)
```

Target:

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

| Field | Exact meaning |
|---|---|
| `phase` | Current phase, including the new `HAND_COMPLETE` |
| `players` | **All participants in this hand**, in stable seat order; folded players remain |
| `communityCards` | Already-revealed board cards |
| `pot` | **Cumulative** total contributed to this hand; never reset between streets |
| `dealerPlayerId` | Button location for this hand; fixed across all its streets, even if dealer folds |
| `bettingRound` | Current street-only betting snapshot or `null` in terminal/non-betting phases |

Do **not** add `activePlayers`, `seatOrder`, or a second mutable `currentBettingRound` field to `GameState` for this single-hand scope. The `players` list provides seat order.

### 2.2 Phase model — DECIDED

```kotlin
enum class GamePhase {
    PREFLOP, FLOP, TURN, RIVER, SHOWDOWN, HAND_COMPLETE
}
```

| Phase | `bettingRound` | Board-card count for completed phase transitions |
|---|---|---|
| PREFLOP | Non-null | 0 |
| FLOP | Non-null | 3 |
| TURN | Non-null | 4 |
| RIVER | Non-null | 5 |
| SHOWDOWN | `null` | 5 |
| HAND_COMPLETE | `null` | 0, 3, 4, or 5 (early fold can occur on any street) |

**DECIDED:** SHOWDOWN means contested comparison/settlement is still pending; HAND_COMPLETE means the hand has stopped. M4.5 does not pay out the pot after either type of finish.

**REVIEW REQUIRED:** Use board-card counts as candidate invariants only after confirming actual M3 card-dealing semantics; never require five board cards for HAND_COMPLETE. Check valid card uniqueness and source-deck consistency at a suitable layer rather than assuming these checks exist.

### 2.3 Player sets — DECIDED

| Name | Derivation / storage | Semantics |
|---|---|---|
| `players` | Stored in `GameState` | Complete current-hand roster; folded/all-in remain |
| `nonFoldedPlayers` | `players.filter { !it.isFolded }` | Still contesting the hand |
| `eligibleToActPlayers` | `players.filter { !it.isFolded && it.chips > 0 }` | Can perform betting decisions within simplified M4.5 rules |
| `playersPendingAction` | Stored in `BettingRoundState` | Required decisions in *correct seat order* |

A player with `chips == 0` is not eligible to act, but can still win at showdown if not folded. A folded player remains in contributions and GameState.players. Pending action is neither equivalent to all non-folded players nor all eligible players.

**REVIEW REQUIRED:** The zero-chip interpretation assumes all seats in the current Hand are genuine participants (not spectators or unfunded unseated players). Startup validation must not create contradictory states.

### 2.4 Dealer and action order — DECIDED

- Dealer remains constant throughout a hand and may already have folded.
- For every betting street in the **simplified no-blinds M4.5**, initial acting position is the first eligible player clockwise to the dealer's left; continue clockwise, skipping ineligible participants.
- This is **not** the real-world blinded PREFLOP acting order; normal blinds + preflop BB-relative order are deferred.
- `GameEngine` will conceptually manage dealer rotation between hands. The current hand's `players` list cannot by itself reconstruct an ex-dealer's removed table position. Full join/leave and multi-hand table-seat history are **DEFERRED**.

Illustration: `Alice (dealer) → Bob → Charlie → David`, Bob folded → postflop action order `[Charlie, David, Alice]`, provided all three can act.

### 2.5 BettingRoundState contract and reset — DECIDED

Pre-existing M4.2 model:

```kotlin
data class BettingRoundState(
    val currentBet: Int,
    val contributions: Map<String, Int>,
    val playersPendingAction: List<String>,
    val lastRaiseSize: Int
)
```

- `contributions` represents **street-specific paid totals**; all current-hand player IDs may be present, including folded players (with their already-paid amounts in the current street).
- Preserve M4.2 constraints (nonnegative values, unique pending IDs, pending IDs included in contributions, etc.).
- At entry to each new street, create **fresh** round state: `currentBet = 0`, `lastRaiseSize = 0`, all represented contributions 0, pending queue derived from seat order and eligibility.
- The old street's contributions are *not* added to the pot at transition; they were already reflected in `pot` on every payment.
- Do not reset player balances, dealer, fold status, or cumulative pot when entering a new street.
- Empty pending queue means current round is complete but still exists until `advancePhase()`.

### 2.6 Simplified PREFLOP initialization — DECIDED in cross-WS review

M4.5 does **not** post Small Blind or Big Blind. After initial hole cards are dealt:

```kotlin
BettingRoundState(
    currentBet = 0,
    contributions = allHandPlayerIds.associateWith { 0 },
    playersPendingAction = dealerRelativeEligibleActionOrder,
    lastRaiseSize = 0
)
```

- No mandatory blind deduction from chips or initial pot addition.
- Minimum BET follows the existing `minimumBet` rule.
- This is a **deliberately simplified** game mechanic, not full standard Texas Hold'em PREFLOP play.
- Postflop rounds initialize with the same zero-bet/zero-contribution structure, recalculating eligible action order.

### 2.7 No-further-betting rule — DECIDED in cross-WS review

During new-street setup **and** after action/queue normalization:

> If at most one player is eligible to act **and** there is no unresolved matching/calling obligation, set `playersPendingAction = emptyList()`.

Do **not** blindly empty a queue if the one eligible player still must respond to an existing wager. Such an obligation is distinct from the ability to start fresh betting. Exact detection of outstanding obligations in the presence of all-in contributions is a **REVIEW REQUIRED** edge to validate against existing M4.4 contracts before coding.

### 2.8 GameState invariants — DECIDED core + design-review additions

**Core DECIDED constraints:**

1. `players` has unique player IDs; the current hand must have a valid participant roster.
2. `dealerPlayerId` identifies an element of `players`; a folded dealer is valid.
3. `bettingRound != null` for PREFLOP/FLOP/TURN/RIVER; `bettingRound == null` for SHOWDOWN/HAND_COMPLETE.
4. `pot >= 0`.
5. When `bettingRound != null`, `pot >= sum(bettingRound.contributions.values)`.
6. Every `bettingRound.contributions` ID exists in `players`; folded players **may** have a positive contribution.
7. All pending IDs are known contributors, distinct, and refer only to players who have not folded and have `chips > 0`.
8. CHECK/FOLD do not pay chips; FOLD removes future action eligibility **without** erasing contributions.
9. Accepted actions that exactly exhaust chips do **not** imply a requirement that all non-folded contributions equal `currentBet` at round end. A non-folded zero-chip player can have a lower contribution after a subsequent raise.

**Review/implementation safeguards (not independent new user-approved domain features):**

- Pending queue must be **complete** as well as valid: never drop a still-required action merely to satisfy `chips > 0` filtering.
- Ensure phase-appropriate board-card count; HAND_COMPLETE permits early board sizes.
- Avoid overflow when summing chips/contributions or changing pot (e.g., checked arithmetic or wider temporary type); preserve integer model unless intentionally changed.
- Prevent external mutation of lists/maps retained by nominally immutable data classes (no mutation of shared backing collections).
- Decide exactly which cross-object invariants belong in `GameState.init` versus a validation helper, consistent with actual constructors/transition order. Always validate the *complete candidate* before committing.

**Important:** `pot >= contributions.sum()` is necessary, not sufficient; exact accounting is enforced by WS2 transitions/tests.

---

## 3. WS2 — Action Orchestration

### 3.1 Unified entry point — DECIDED

```kotlin
fun applyAction(playerId: String, action: BettingAction): GameState
```

Existing `BettingAction` variants: `Check`, `Fold`, `Call`, `Bet(amount)`, `Raise(toAmount)`.

`GameEngine` uses `when (action)` to invoke the **existing** five `BettingEngine.applyXXX(...)` functions. Do not invent a separate `calculateNextBettingRoundState()` API.

### 3.2 Validation ownership — DECIDED

**GameEngine checks hand context:** phase allows betting, round exists, player exists, player is not folded, player is the required current actor, and player can afford the full action.

**BettingRules / BettingEngine check betting legality:** CHECK vs CALL, BET vs RAISE, minimum amount, the appropriate action based on `currentBet`, and turn consistency. The existing BettingEngine remains defensive even though GameEngine performs prechecks.

**Critical order — DECIDED:**

```text
1. Validate game context (player / phase / turn / eligibility)
2. Validate betting rules and expected additional payment
3. Validate chips >= expected payment (BEFORE BettingEngine.applyXXX)
4. Dispatch to existing pure BettingEngine.applyXXX
5. Compute actual contribution delta and construct updated GameState
6. Normalize pending queue and handle early termination if applicable
7. Validate candidate, then commit once
```

Avoid inconsistent duplicate rule logic between GameEngine's precheck and BettingRules. The interface used to determine required payment must match the existing `BettingAction` semantics.

### 3.3 Contribution Delta Synchronization — DECIDED

```kotlin
val oldContribution = oldRound.contributions.getValue(playerId)
val newContribution = nextRound.contributions.getValue(playerId)
val additionalChips = newContribution - oldContribution

val nextChips = oldPlayer.chips - additionalChips
val nextPot = oldGameState.pot + additionalChips
```

- CHECK/FOLD: delta 0; FOLD separately sets `isFolded = true`.
- CALL/BET/RAISE: delta only, **never** add whole contribution twice.
- Treat delta as nonnegative in current M4.5; refunds / returned uncalled bets are deferred.
- Optional post-apply assertion: actual delta equals the amount prevalidated, to detect cross-layer drift before commit.
- No other player's chips should change from one action in this simplified scope.

### 3.4 Pending queue normalization — DECIDED in cross-WS review

**Option A selected:** **GameEngine** applies the final eligibility filter to the candidate `playersPendingAction` based on updated `PlayerState` values. Existing M4.4 BettingEngine interfaces remain intact.

- Remove any folded or zero-chip player from `playersPendingAction`.
- Preserve remaining actors' order, and do not accidentally erase an existing call obligation.
- Recompute/empty pending actions when further betting is impossible and all outstanding obligations have been discharged.
- This is not permission to turn a correctly owed action into no action; the queue is the WS3 completion signal and must be accurate.

**REVIEW REQUIRED:** Confirm M4.4 input for `activePlayerIdsInOrder` can be constructed from eligible players *without* breaking its circular raise ordering. Particularly test player chips reaching zero on CALL, followed by another actor's RAISE. A call that exactly exhausts chips is supported but must never requeue that player.

### 3.5 Atomicity — DECIDED

**Copy-before-Commit:** compute all candidates without mutation, validate them as one state, then perform exactly one assignment such as `currentState = nextGameState`. An invalid action must leave phase, pot, balances, fold flags, community cards, and betting-round queue entirely unchanged.

This includes immediate fold-triggered `HAND_COMPLETE` in the same transaction. Prefer persistent/defensively copied collections as required by actual Kotlin implementation.

### 3.6 Error handling — DECIDED

Invalid actions **throw**, rather than returning `Result<GameState>`:

- `IllegalArgumentException` for invalid argument/amount.
- `IllegalStateException` for an action invalid in the current game context (wrong turn/phase, etc.).
- Insufficient-chip rejection must be deterministic and tested; choose the precise exception type consistently with existing project conventions.

### 3.7 All-in boundary — DECIDED / DEFERRED

**Supported:** a regular full CALL, BET, or RAISE whose cost exactly matches remaining chips, resulting in `chips = 0`.

**Not supported:** a player with insufficient chips making a short CALL or incomplete RAISE; full all-in raise reopening, side pots, returned unmatched wagers, payout/settlement.

**Review caution:** A zero-chip non-folded player can have a smaller contribution than the active `currentBet` after others raise; this is not a reason to invalidate the hand or requeue that player.

### 3.8 Immediate fold termination integration — DECIDED

After a valid FOLD, if exactly **one** player remains non-folded, create candidate state with `phase = HAND_COMPLETE`, `bettingRound = null`, and existing cumulative pot (unawarded). Do **not** require `advancePhase()` for this path. Commit fold + terminal phase atomically.

---

## 4. WS3 — Round & Hand Lifecycle

### 4.1 Completion criterion — DECIDED

```kotlin
val roundComplete = bettingRound.playersPendingAction.isEmpty()
```

The queue must be initialized and normalized accurately. It can become empty after ordinary action responses or because no further meaningful betting is possible. Do not maintain a second competing boolean flag.

### 4.2 Explicit normal phase transition — DECIDED

A completed normal round **does not** automatically advance when the last player acts. The caller explicitly invokes the existing `GameEngine.advancePhase()`.

`advancePhase()` checks: current phase is a betting phase; current `bettingRound` exists; pending queue is empty; all required state is internally consistent. Otherwise reject with no mutation.

| From | To | Reveal | New BettingRoundState |
|---|---|---:|---|
| PREFLOP | FLOP | 3 cards | fresh zeroed FLOP state |
| FLOP | TURN | 1 card | fresh zeroed TURN state |
| TURN | RIVER | 1 card | fresh zeroed RIVER state |
| RIVER | SHOWDOWN | 0 cards | `null` |

New action order is dealer-relative in the simplified rules, skipping folded/zero-chip players and applying the no-further-betting rule. `pot` persists unchanged during the transition.

### 4.3 Early termination — DECIDED

When a legal action leaves exactly one **non-folded** player (normally the final opponent's FOLD), `applyAction()` immediately sets `phase = HAND_COMPLETE` and `bettingRound = null` while retaining all paid contributions in the pot. No subsequent advance, extra board cards, or contested showdown. Awarding the uncontested pot is deferred.

A player with zero chips is **not folded**; their existence can prevent early termination even though they can no longer act.

### 4.4 Showdown boundary — DECIDED

Normal hands reach `SHOWDOWN` from RIVER using explicit `advancePhase()`. M4.5 stops here; neither showdown comparison/award nor normal transition from SHOWDOWN to HAND_COMPLETE is implemented. `completeShowdown()` is not a required M4.5 API.

`SHOWDOWN` and `HAND_COMPLETE` reject betting actions and subsequent normal `advancePhase()` calls.

### 4.5 No-action streets and equal/unequal all-in contributions — DECIDED with review edges

If no further betting is possible and no pending call remains, new streets can have an immediately empty queue; the caller may explicitly advance through them. If the last actionable player must still match a bet, that action must not be discarded merely because the only opponent is all-in.

**REVIEW REQUIRED:** Confirm how the simplified engine detects outstanding obligations in edge cases; avoid introducing full side-pot settlement under the guise of queue cleanup.

---

## 5. Cross-Workstream Review Outcome

| Finding | Result | Outcome |
|---|---|---|
| Zero-chip requeue after RAISE | **DECIDED** | GameEngine normalizes candidate pending queue, retains existing BettingEngine API |
| PREFLOP blind question | **DECIDED** | No blinds in M4.5; zero contributions/currentBet; dealer-left action |
| Single eligible actor, no outstanding call | **DECIDED** | Set pending queue empty during initialization and after actions |
| Folded player's contribution | **DECIDED** | Remains in round and pot; cannot remain pending |
| Phase/bettingRound nullability | **DECIDED** | Non-null betting phases; null for SHOWDOWN/HAND_COMPLETE |
| Pending completeness | **REVIEW REQUIRED** | In addition to eligibility filtering, verify required calls are not dropped |
| Exact all-in / lesser contribution | **DECIDED boundary** | Do not require all non-folded contributions to equal currentBet |
| Board count on early termination | **REVIEW REQUIRED validation** | HAND_COMPLETE may have 0/3/4/5 board cards |
| Validation-first and no partial commit | **DECIDED** | Prevalidate affordability, build candidate, then commit once |
| Overflow, constructor/API contracts, mutable collections | **REVIEW REQUIRED** | Check against actual repo before implementation |

**Design review verdict:** The core architecture is coherent and ready for implementation planning. The marked review-required cases are specific verifications and safeguards, not a decision to implement deferred poker features.

---

## 6. Deferred Scope and Limitations

- Standard small/big blind posting, real PREFLOP BB-relative action order, heads-up blind exceptions.
- Short all-in CALL/RAISE, raise-right reopening, side pots, returned uncalled bets.
- Full showdown comparison/settlement, split pots and winnings payment.
- Payout after an uncontested fold-win even though Hand reaches HAND_COMPLETE.
- Persistent table/session seating and full join/leave-driven dealer rotation across hands.
- Networking/UI/API layers.

The supported exact-chip-exhaustion boundary must work despite other all-in features being deferred.

## 7. Design-to-Code Gate

Before treating M4.5 as done:

1. Verify real M3/M4 method signatures, constructor constraints and existing tests (the above uses conceptual types and calls).
2. Implement all three workstreams with candidate validation and exact single-commit behavior.
3. Test zero-chip requeue, outstanding call preservation, early termination, phase guards, amount synchronization and every failure's unchanged state.
4. Run repository tests and existing Gradle/Kover verification; do not claim passing until actually executed.

For concrete implementation steps and test cases, see **`M4_5_Implementation_Plan.md`**.
