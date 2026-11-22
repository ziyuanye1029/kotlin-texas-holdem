# M4.5 — Detailed Implementation Plan

**Project:** Kotlin Texas Hold'em  
**Version:** 2026-11-22  
**Status:** Planned, not implemented  
**Source of design decisions:** [`M4_5_GameEngine_Design_Specification.md`](M4_5_GameEngine_Design_Specification.md)

## 0. Objective, Scope, and Definition of Done

Implement and verify WS1 → WS2 → WS3 while preserving the already-working M3 GameEngine and M4 BettingEngine semantics. Keep action logic pure until the final GameEngine state commit. Complete with WS4 integration tests.

**Deliverables**

- `GameState V2` + `GamePhase.HAND_COMPLETE` + cross-field validation.
- Simplified no-blind PREFLOP and zeroed per-street betting state initialization.
- Unified `GameEngine.applyAction(playerId, action)` with validation-first, accurate monetary/fold updates, queue normalization and atomic commit.
- Guarded explicit `advancePhase()` + immediate fold-win termination.
- Automated unit and integration tests; updated README/dev log where appropriate.

**Out of scope:** blinds, short all-in, side pots, refunds, pot payout, actual showdown settlement, complete multi-hand seating/session system.

**Completion gate:** all acceptance criteria in the design spec pass, all existing tests remain green, no game state mutates on rejected action/transition, and Gradle test + coverage verification succeed.

---

## 1. Pre-implementation Reconnaissance (do this before editing)

**Purpose:** Reconcile the design document with the *actual repository*, avoiding guesses about APIs and accidental M3/M4 regressions.

- [ ] Open `GameState`, `GamePhase`, `PlayerState`, `GameEngine`, `BettingRoundState`, `BettingAction`, `BettingRules`, `BettingEngine` and their existing tests.
- [ ] Record actual constructors, package names, identifiers, visibility, mutability, and default parameters.
- [ ] Confirm M3 `startGame()` / `advancePhase()` contracts, phase card dealing, deck ownership, and private-view behavior.
- [ ] Confirm M4.4 `applyXXX` method signatures and which values it expects (especially `activePlayerIdsInOrder`, minimum bet, contribution semantics, check/turn guards).
- [ ] Confirm M4.2 queue/contribution invariants and whether maps contain every hand player ID.
- [ ] Confirm `PlayerState` uses `id`, `chips`, `isFolded` (or equivalent actual field names) and the M3 player's initial chip configuration.
- [ ] Identify tests that require adapting to the new GameState constructor and new phase.
- [ ] Execute baseline `./gradlew test` before edits; separately record pre-existing failures if any.

**Output of this step:** a brief repository/API inventory and any concrete adjustments to the plan. **Do not change the decided domain behavior without noting the discrepancy.**

---

## 2. WS1 — State Model & Lifecycle

### WS1.1 — Extend the phase model

**Target:** `GamePhase` enum.

- [ ] Add `HAND_COMPLETE` without altering the meaning/order of existing phase names.
- [ ] Locate all exhaustive `when(GamePhase)` usages and handle the new case intentionally.
- [ ] Ensure no accidental normal transition out of terminal phases.

**Tests:** enum/transition mapping checks wherever phase logic currently lives; existing M3 tests remain compatible after intentional updates.

**Done when:** enum compiles; all callers distinguish SHOWDOWN from HAND_COMPLETE.

### WS1.2 — Introduce GameState V2

**Target:** canonical hand model.

- [ ] Add `dealerPlayerId: String` and `bettingRound: BettingRoundState?` to GameState.
- [ ] Keep `players` in stable seat order; folded/all-in players remain included.
- [ ] Do not add redundant `activePlayers` or a separate mutable betting-round source.
- [ ] Define how M3 state creation supplies dealer and betting round (update constructor call sites/tests explicitly; avoid dubious defaults that create invalid states).

**Tests:** construction of valid PREFLOP, FLOP, SHOWDOWN and HAND_COMPLETE snapshots; folded dealer remains valid; duplicate IDs and unknown dealer are rejected.

**Done when:** all GameState instances can represent the correct phase/round relationship.

### WS1.3 — Enforce state invariants

Implement validations appropriate to the real code shape, possibly with candidate validation separate from constructor-level local invariants.

- [ ] Unique participant IDs, valid dealer ID, nonnegative pot.
- [ ] Phase / `bettingRound` nullability: betting streets non-null; SHOWDOWN/HAND_COMPLETE null.
- [ ] Contributions reference only hand participants; already-folded participants' paid contributions remain legal.
- [ ] Pending IDs are valid, distinct, represented in contributions, non-folded, and have positive remaining chips.
- [ ] Pot is at least the total current-street contribution; use overflow-safe sum logic.
- [ ] Review appropriate phase/board count guards: 0, 3, 4, 5, 5; HAND_COMPLETE may have 0/3/4/5.
- [ ] Confirm no post-construction mutable list/map alias can corrupt a committed state.
- [ ] **Do not** assert that every non-folded player matches currentBet at street end; valid exact all-in can leave a smaller contribution.

**Tests:** table-driven valid/invalid snapshots; unknown pending ID, folded/zero-chip pending ID, excessive contributions, negative pot, invalid board counts, and early terminal count.

**Done when:** malformed candidate snapshots cannot be committed; legitimate folded and zero-chip participants remain representable.

### WS1.4 — Shared street initialization / seat-relative queue

Create a focused pure helper or method for creating a new street's BettingRoundState; exact name is implementation choice.

- [ ] Accept current hand participants, dealer ID, relevant phase, and minimum-bet settings as needed.
- [ ] Preserve stable seat order; start from the first eligible seat clockwise after dealer in simplified M4.5.
- [ ] Skip folded and zero-chip actors; include only known pending contributors.
- [ ] Initialize `currentBet=0`, `lastRaiseSize=0`, zero contributions for all current-hand participants.
- [ ] If `eligibleToActPlayers.size <= 1` and no outstanding wager remains (new zeroed street), produce empty pending queue.
- [ ] Do not modify pot or balances while preparing a new street.

**Tests:** dealer at first/middle/last index, folded dealer, zero-chip player, wraparound, one/zero eligible actor, preserved roster in contributions.

**Done when:** fresh street states can be constructed deterministically from the current GameState.

### WS1.5 — Adapt `startGame()` to simplified no-blind PREFLOP

- [ ] Preserve existing M3 hole-card dealing/initial player creation contract.
- [ ] Select/supply a valid dealer in existing seat order using existing API context; do not invent join/leave support.
- [ ] Initialize preflop with zeroed round, `pot` unchanged by blinds, dealer-left action queue.
- [ ] Preserve existing private player view semantics and deck-related behavior.
- [ ] Apply Copy-before-Commit to the startup snapshot if startGame uses internal mutable state.

**Tests:** new hand has expected hole cards, board size 0, valid dealer, zero per-street contributions/currentBet, correct queue, no forced blind deductions; existing M3 privacy tests.

**WS1 completion criteria:** model, invariants, startup, and street initializer are implemented/tested. **Do not claim lifecycle behavior complete until WS3 wires the initializer into `advancePhase()`.**

---

## 3. WS2 — Action Orchestration

### WS2.1 — Implement unified action entry point

**Public contract:**

```kotlin
fun applyAction(playerId: String, action: BettingAction): GameState
```

- [ ] Reject when no active hand/round exists, or phase is SHOWDOWN/HAND_COMPLETE.
- [ ] Reject unknown player, folded player, zero-chip player, wrong actor/out-of-turn action.
- [ ] Use `BettingAction` variant dispatch to **existing** M4.4 `BettingEngine.applyXXX()` methods; no invented calculate method.
- [ ] Keep pre-existing BettingEngine tests as regression coverage.

**Tests:** every action type dispatches correctly; invalid player/phase/turn are rejected without changing state.

### WS2.2 — Prevalidate rules and affordability

- [ ] Before any `BettingEngine.applyXXX()`, use existing BettingRules semantics to check action legality, including CHECK/CALL/Bet/Raise distinction and min sizing.
- [ ] Compute **expected additional chips** from action and existing per-street contribution:

| Action | Expected additional chips |
|---|---|
| CHECK | `0` |
| FOLD | `0` |
| CALL | `currentBet - oldContribution` |
| BET(amount) | `amount - oldContribution` (verify actual M4.4 interpretation) |
| RAISE(toAmount) | `toAmount - oldContribution` |

- [ ] Require a nonnegative amount and `expectedAdditional <= player.chips`.
- [ ] Accept exact affordability (`==`), reject insufficient amount without short all-in.
- [ ] Preserve BettingEngine's own independent defensive validation.

**Tests:** exact-affordability accepted; one chip short rejected; wrong/minimum amounts rejected; failed actions leave state unchanged.

**Important:** Do not create two drifting implementations of betting legality; check actual BettingRules API before writing the preflight step.

### WS2.3 — Pure action application and contribution delta

- [ ] Invoke the appropriate existing `BettingEngine.applyXXX` on old round state only after preflight validation.
- [ ] Compute actual delta from new minus old contribution.
- [ ] Check `actualDelta == expectedDelta` (or equivalent consistency guarantee), no negative delta, no overflow.
- [ ] Update **acting player's** balance by subtracting delta and cumulative pot by adding delta.
- [ ] For FOLD, set fold status; preserve paid contribution.
- [ ] Do not mutate any original map/list/player object in place.

**Tests:** CHECK and FOLD delta 0; CALL/BET/RAISE updates exact balances and pot; an existing street contribution is not double counted; unrelated player balances unchanged.

### WS2.4 — Normalize pending actions against updated player states

- [ ] Filter any folded or zero-chip player from the candidate pending queue **at the GameEngine boundary**.
- [ ] Preserve correct circular turn order and all still-owed decisions; do not clear a real CALL obligation.
- [ ] When there is <=1 eligible player and **no unpaid call obligation**, clear pending queue.
- [ ] Verify M4.4's `activePlayerIdsInOrder` argument is supplied consistently with current eligibility, especially after a player hits zero chips.
- [ ] Avoid adding back actors who have folded or are all-in.

**High-priority cases:** Bob CALLs with last chips; Charlie RAISEs; Bob must not reappear, Alice must still receive a response turn. A sole funded player facing a prior unmatched bet must not be skipped. A fully matched sole funded player must not be forced to CHECK on next street.

**Review gate:** If original M4.4 function signatures cannot express enough information, document an *explicit minimal change* and its regression tests, rather than silently changing established behavior.

### WS2.5 — Immediate early-fold path

- [ ] After applying FOLD to candidate player states, count **non-folded**, not chip-positive, participants.
- [ ] If one remains, set `HAND_COMPLETE`, set `bettingRound=null` and retain the pot in the **same candidate**.
- [ ] Do not deal cards or pay out chips.
- [ ] If more than one remains, remain in the same street; normal completion does not auto-advance.

**Tests:** final opponent folds on PREFLOP, FLOP, TURN, or RIVER; only one non-folded remains; zero-chip non-folded opponent is not mistaken for folded.

### WS2.6 — Atomic commit and errors

- [ ] Build final candidate GameState, validate all invariants, commit via one state replacement.
- [ ] Follow exception-based API (`IllegalArgumentException`/`IllegalStateException`) and consistent insufficient-funds type.
- [ ] No partial updates on invalid action, BettingEngine exception, bad candidate state, or inadequate chips.
- [ ] Preserve GameState object snapshot (including collections) if operation fails.

**Tests:** compare full state before/after each expected exception; check identity/structural equality or deep snapshots as appropriate.

**WS2 completion criteria:** all five actions, money/folds, queue normalization, early-finish integration and failure atomicity pass tests.

---

## 4. WS3 — Round & Hand Lifecycle

### WS3.1 — Betting round completion

- [ ] Treat `bettingRound.playersPendingAction.isEmpty()` as the **sole** completion signal.
- [ ] Do not add a redundant mutable `roundComplete` flag.
- [ ] Ensure BettingEngine reopens required decisions after full raises; do not infer completion merely from every player having acted once.
- [ ] Use accurate queue initialization and WS2 normalization to make the criterion trustworthy.

**Tests:** last CHECK/CALL empties queue; RAISE reopens responses; a completed street stays at its current phase until explicit advance.

### WS3.2 — Guard `advancePhase()`

- [ ] Reject in SHOWDOWN, HAND_COMPLETE, or other invalid/no-hand states.
- [ ] Reject when pending queue is nonempty; preserve state/card/deck position on failure.
- [ ] Only after successful validation, reveal board cards and create the **fresh** next street BettingRoundState (or null on SHOWDOWN).
- [ ] Preserve pot, chip balances, fold status, dealer and participant order.
- [ ] Commit all changes atomically.

**Transition matrix**

| Transition | Board cards revealed | Resulting round |
|---|---:|---|
| PREFLOP → FLOP | 3 | fresh zeroed FLOP state |
| FLOP → TURN | 1 | fresh zeroed TURN state |
| TURN → RIVER | 1 | fresh zeroed RIVER state |
| RIVER → SHOWDOWN | 0 | `null` |

**Tests:** before/after board count, deck remains consistent, reset only current-street values, failure leaves state/deck unchanged.

### WS3.3 — No-action streets

- [ ] On street initialization, if only one/zero player eligible to act with no outstanding wager, pending queue starts empty.
- [ ] Allow successive **explicit** `advancePhase()` calls for no-action TURN/RIVER streets.
- [ ] Preserve all non-folded zero-chip players for SHOWDOWN.
- [ ] Prevent stale or artificial single-player CHECK/Bet actions when no opponent can respond.

**Tests:** Alice funded, Bob/Charlie at zero: newly initialized TURN queue empty; explicit advance to RIVER then SHOWDOWN works; no betting action accepted on empty queue.

### WS3.4 — Terminal phase behavior

- [ ] Ensure terminal SHOWDOWN and HAND_COMPLETE have `bettingRound=null`.
- [ ] No `applyAction()` or `advancePhase()` calls succeed from these phases.
- [ ] Early fold finish is already handled by WS2, not by `advancePhase()`.
- [ ] Do not implement `completeShowdown()`, hand ranking/settlement, or payout as M4.5 obligations.

**Tests:** both terminal phases reject subsequent betting/advance; fold finish does not deal cards/payout; normal RIVER completion reaches SHOWDOWN only after explicit advance.

**WS3 completion criteria:** all phase transitions are explicit, guarded, internally consistent, and non-mutating on failure.

---

## 5. WS4 — Integration Tests (required final gate)

Implement realistic, deterministic multi-action and multi-street scenarios. Prefer **Given / When / Then** test comments and stable deck/test fixtures.

| Test ID | Scenario | Key assertions |
|---|---|---|
| IT-01 | Start simplified hand | preflop phase, 0 board, dealer-relative queue, zero contributions; no blinds |
| IT-02 | CHECK around street | pending queue empties; phase remains PREFLOP until `advancePhase()` |
| IT-03 | BET → CALL → CALL | pot increases by exact deltas, balances correct, pending queue ends |
| IT-04 | BET → RAISE → CALL(s) | full raise reopens correctly ordered pending actions |
| IT-05 | FOLD with money invested | player's current-street contribution remains; fold status changes; no future turns |
| IT-06 | Fold-to-one early finish | immediate HAND_COMPLETE, null round, no payout, no extra board |
| IT-07 | Multiple streets | street contributions reset each street; cumulative pot persists; 0→3→4→5 board |
| IT-08 | River to showdown | only explicit advance, null round, no payout/settlement |
| IT-09 | Exact-chip-exhaustion CALL | `chips=0`; all-in player not requeued by another player's RAISE |
| IT-10 | Sole funded player + fully matched | empty queue on no-action street; skip forced CHECKs |
| IT-11 | Sole funded player + outstanding call | call obligation retained; cannot discard pending actor |
| IT-12 | Insufficient chips / illegal amount | exception; full state unchanged; no short all-in |
| IT-13 | Wrong actor / folded actor / unknown ID | exception; full state unchanged |
| IT-14 | Advance while pending | exception; board, deck and state unchanged |
| IT-15 | Terminal phase calls | applyAction/advancePhase reject both terminal states |
| IT-16 | Phase/round and roster invariants | reject null/non-null mismatch; unknown contributions; folded/zero-chip pending IDs |
| IT-17 | Earlier-street committed money | never re-add previous street contributions on transition |
| IT-18 | Fold before river | HAND_COMPLETE permits 0/3/4 board and does not insist on five |

**Fixture discipline:** Use small 2–4 player groups, controlled seat/dealer position and deterministic deck ordering. Make all amounts consistent with the actual `minimumBet` and M4 betting rules. Do not assume the implementation already accepts a particular helper name.

---

## 6. Suggested Execution Order and Checkpoints

| Checkpoint | Coding sequence | Verification before proceeding |
|---|---|---|
| **C0** | Repository reconnaissance + baseline tests | Existing M3/M4 contracts recorded; baseline known |
| **C1** | WS1.1–WS1.3: phase, GameState V2, invariants | Model tests pass; invalid states rejected |
| **C2** | WS1.4–WS1.5: street initializer + startGame | Dealer/seat/no-blind initialization tests pass |
| **C3** | WS2.1–WS2.3: applyAction, prevalidation, delta | Every action's chip/pot sync and failure handling pass |
| **C4** | WS2.4–WS2.6: queue filter, early fold, atomicity | Zero-chip and pending preservation tests pass |
| **C5** | WS3.1–WS3.4: completion, advance, terminal guards | Street lifecycle and explicit advance tests pass |
| **C6** | WS4: deterministic integration scenarios | All required tests pass, no M3/M4 regressions |
| **C7** | Coverage, docs, review | `./gradlew test` and `./gradlew koverVerify` succeed; dev log updated |

**Checkpoint rule:** Never continue by concealing a broken test. If an accepted design invariant contradicts the existing code, update the minimum necessary implementation and its tests, then record the reason.

---

## 7. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| M4.4 `activePlayerIdsInOrder` differs from expected semantics | Wrong turn order after raise | Verify actual signature; preserve circular rotation; focused test |
| Filtering pending queue erases unpaid call obligation | Incorrect round completion | Test single eligible player facing outstanding wager; normalize conservatively |
| Exact all-in creates contribution below currentBet | Invalid over-strict invariants | Never require every non-folded player's contribution to match currentBet |
| M3 `advancePhase()` deals cards before eligibility check | State/deck drift on failure | Validate first; ensure dealing/candidate is rollback-safe before commit |
| Duplicate prevalidation and BettingRules drift | Contradictory accepted actions | Reuse common rules; assert cost/delta agreement |
| Mutable collections in Kotlin data classes | Breaks atomicity despite `copy()` | Defensive snapshots and no in-place map/list changes |
| Integer overflow | Invalid pot/chip arithmetic | Checked arithmetic/wider temporary; boundary tests if relevant |
| Simplified PREFLOP mistaken for real rules | Misleading gameplay | Explicitly document no blinds and dealer-left action |
| Scope expands into side pots/settlement | Delays M4.5 | Respect DEFERRED list; exact-chip-exhaustion only |

## 8. Final Acceptance Checklist

### Functional
- [ ] M4.5 creates legitimate GameState V2 snapshots for all six phases.
- [ ] StartGame has no blinds, correct dealer-relative initial order, and intact M3 hole-card/deck behavior.
- [ ] Unified applyAction handles all five actions and rejects illegal ones before committing.
- [ ] Chips and pot change by **exactly** the action's current-street contribution delta.
- [ ] Folded players remain in the hand model and contributions, not in pending action.
- [ ] Zero-chip players remain non-folded/showdown-eligible but never pending.
- [ ] Outstanding call obligations are preserved; meaningless solo CHECK/BET is prevented.
- [ ] Normal streets advance only through explicit `advancePhase()` after pending queue is empty.
- [ ] Early final-opponent FOLD immediately creates HAND_COMPLETE, without payment.
- [ ] Normal hand reaches SHOWDOWN, and settlement remains outside M4.5.

### Reliability
- [ ] Full previous state remains unchanged for all rejected operations.
- [ ] Full state/phase/invariant validation succeeds on every committed candidate.
- [ ] Existing M3 and M4 tests still pass.
- [ ] New WS1/WS2/WS3 and WS4 integration tests pass.
- [ ] `./gradlew test` passes.
- [ ] `./gradlew koverVerify` passes (or any project-specific coverage verification command confirmed in repo).
- [ ] Dev log/README distinguishes delivered capabilities from deferred rules.

---

*Design-first implementation checklist. No claim of M4.5 code completion or test execution is made by this plan.*
