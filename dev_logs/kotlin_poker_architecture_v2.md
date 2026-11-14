# Kotlin Texas Hold’em — Global Architecture (v2)

**Repository:** `kotlin-poker` / `kotlin-texas-holdem`  
**Updated:** 2026-11-14  
**Status:** Target architecture approved for incremental implementation; M3 in progress  
**Supersedes:** `kotlin_poker_architecture.md` (v1)

> **Core decision:** Immutable game and player *snapshots* + stateful orchestration in `GameEngine` + private mutable `Deck` + separately testable rules + existing hand-evaluation engine. This is a pragmatic single-process architecture for the current CLI project, not a claim of universal optimality.

## 1. Why this revision exists

The previous document showed an intentionally minimal `GameState(phase, communityCards)` but did not clearly distinguish that teaching scaffold from the **complete target model**. That could incorrectly suggest that players do not belong in `GameState`. **They do.** The canonical target model includes `players: List<PlayerState>`; player identity, chips, hole cards and fold status are essential to representing a hand of poker. This document also clarifies private internal state versus player-visible views.

## 2. System boundaries and dependencies

```mermaid
flowchart TD
    UI[CLI / Bot / future adapter] -->|GameAction| ENG[GameEngine: orchestration]
    ENG -->|validate / compute| RULES[PhaseRules / BettingRules / ShowdownResolver]
    ENG -->|compare hands| HAND[HandEvaluator / BestHandFinder]
    ENG -->|shuffle and draw| DECK[Deck: private mutable card source]
    ENG -->|replace current snapshot| STATE[GameState: immutable snapshot]
    STATE --> PLAYER[PlayerState: immutable player snapshots]
    ENG -->|safe projection| VIEW[GameView / PlayerView]
    VIEW --> UI
```

**Direction of control:** UI requests an action; engine validates it, coordinates deck and rules, publishes a new state, and returns a result or player-safe view. `GameState` never draws cards, advances itself or performs IO.

## 3. Canonical target domain model

### 3.1 `GamePhase`: fixed stage label

```kotlin
enum class GamePhase {
    PREFLOP, FLOP, TURN, RIVER, SHOWDOWN
}
```

An `enum class` fits because these are fixed values with the same conceptual shape. A `next()` helper is optional; legal progression is determined by the game rules and cannot be reduced to unconditional `next()` once betting and fold-to-win exist.

### 3.2 `PlayerState`: immutable per-player snapshot — required

```kotlin
data class PlayerState(
    val id: String,
    val chips: Int,
    val holeCards: List<Card>,
    val hasFolded: Boolean
)
```

This is an **initial target sketch**, not a final poker schema. Later M4 can add round commitments, total hand contributions, all-in status, seat position, and other betting details. Invariants: `chips >= 0`; hole cards normally contain at most two cards; each player ID is unique in a game; a fold flag is only changed by a legal engine action. `PlayerState` stores a player's internal hole cards; they must not automatically appear in another player's UI.

Why not a mutable `Player` inside `GameState`? A `val players: List<Player>` does **not** make snapshots immutable if `Player.chips` or `Player.holeCards` can be changed. A value-like `PlayerState` makes past snapshots meaningful.

### 3.3 `GameState`: complete *target* internal game snapshot — required players

```kotlin
data class GameState(
    val phase: GamePhase,
    val players: List<PlayerState>,
    val communityCards: List<Card>,
    val pot: Int
)
```

**Unlike the earlier minimal sketch, `players` is part of the accepted target architecture.** `pot` is an aggregate representation for early stages; M4 will need a precise accounting model for stacks, outstanding bets, contributions and side pots. Future fields may include dealer seat, whose turn it is, current betting amount, and terminal outcome. Those are requirements to be designed, not already implemented.

Suggested invariants:

- `players` contains unique IDs and valid player states.
- `communityCards.size` is compatible with the street (0 preflop, 3 flop, 4 turn, 5 river/showdown, barring special lifecycle states or incomplete initialization).
- No physical `Card` appears twice across players’ hole cards and community cards.
- `pot >= 0`, and betting rules conserve chips (see M4).
- A transition does not mutate an earlier `GameState` snapshot.

**Kotlin caveat:** `data class` + `val` + `List` guarantees only a *read-only surface*, not deep immutability. Never share a mutable list that can later be modified behind a snapshot; create safely owned snapshots, and keep nested `Card` and `PlayerState` values immutable. `copy()` is shallow.

### 3.4 Internal state is not the public view

`GameState` is an **internal, trusted** engine model: it may hold all players’ hole cards so the engine can evaluate the showdown. **Do not return or serialize the entire `GameState` to arbitrary players.** A future `GameView` / `PlayerView` projection should expose public board, pot, stacks and action prompts, plus only that particular player's allowed private hole cards. Players' secret cards and unrevealed deck order are hidden until rules allow revelation.

## 4. Runtime responsibilities

| Component | Owns / represents | Allowed mutations | Main responsibility |
|---|---|---|---|
| `GamePhase` | Phase label | None | Enumerate fixed stages |
| `PlayerState` | One player's snapshot | None | Identity, chips, hole cards, folded flag |
| `GameState` | Whole hand's current snapshot | None | Stage, players, board, pot and future betting state |
| `GameEngine` | Current state reference and private deck | Internally replaces state | Command orchestration, legal transitions, state publication |
| `Deck` | Remaining ordered cards | Mutable internally | Shuffle, draw, remaining |
| `GameRules` | No hidden game state | Prefer pure calculations | Verify legal moves and compute outcomes |
| `HandEvaluator` | No persistent state | None | Five-card rank and tie-breakers |
| `BestHandFinder` | Temporary DFS search state | Local to call | Seven-card best strength (21 combinations) |
| `GameAction` | Typed command | Immutable values | Represent external intent (M4) |
| `GameEvent` | Optional domain notification | Immutable values | Describe completed changes (optional) |
| `GameView` / `PlayerView` | Safe per-recipient projection | None | Enforce information visibility |

Rule classes can be separated gradually into `PhaseRules`, `BettingRules` and `ShowdownResolver` to avoid a giant `GameEngine`, **without** creating empty abstractions now.

## 5. Engine state ownership

```kotlin
// Architectural sketch: final constructors and invariants are still to be designed.
class GameEngine(private val deck: Deck, initialState: GameState) {
    var currentState: GameState = initialState
        private set

    // Commands validate rules, deal cards, construct a fresh GameState,
    // then atomically publish the new reference within this engine.
}
```

`private set` prevents callers from replacing `currentState`. An engine implementation also needs to prevent outside code from mutating its `Deck`; if a caller can retain the injected `Deck`, `private val` **alone** does not guarantee exclusive ownership. Prefer an engine-created deck, an ownership contract, or careful dependency boundaries (with test injection where useful).

**Example snapshot evolution** (illustrative, not the finished engine):

```kotlin
val newState = oldState.copy(
    phase = GamePhase.TURN,
    communityCards = oldState.communityCards + turnCard
)
```

The board update creates a fresh list and leaves `oldState` logically untouched. In a completed transition, player/chip/bet changes are also incorporated into the **same** new game snapshot.

## 6. One hand's lifecycle

```mermaid
flowchart LR
    PREFLOP --> FLOP --> TURN --> RIVER --> SHOWDOWN
```

- **Start / Preflop:** shuffle deck, assign two private hole cards per seated player, initialize stack and pot/betting state.
- **Flop:** betting round must be resolved (when M4 is present); deal three community cards.
- **Turn:** betting round resolved; deal one card.
- **River:** betting round resolved; deal one card.
- **Showdown:** evaluate eligible players' best five-of-seven hands; split ties/pots based on rules.

**Production poker details deferred to M4 / later:** blinds and button, turn order, legal check/call/raise/fold/all-in actions, partial/all-in calls, side pots, folded-player win without showdown, multiple-hand resets, and burn cards if chosen. Therefore, `SHOWDOWN` is not the only possible termination path. M3 may simulate street progression before betting logic, but must explicitly describe this as a **simplified lifecycle**.

### Phase / board invariants for first M3 implementation

| Phase | Expected community cards | Typical engine action |
|---|---:|---|
| `PREFLOP` | 0 | Deal two hole cards to each player |
| `FLOP` | 3 | Deal 3 board cards |
| `TURN` | 4 | Deal 1 board card |
| `RIVER` | 5 | Deal 1 board card |
| `SHOWDOWN` | 5 | Compare eligible hands / settle |

The engine, not the enum label, enforces legal transitions. A proposed `GamePhase.next()` may be useful for simple phase order but is **not sufficient** for real poker rules.

## 7. Sealed types: where they fit

`GamePhase` uses an enum. In contrast, future commands and results may have different shapes and benefit from sealed interfaces:

```kotlin
sealed interface GameAction {
    data object Check : GameAction
    data object Fold : GameAction
    data class Raise(val amount: Int) : GameAction
}

sealed interface GameEvent {
    data class PhaseChanged(val newPhase: GamePhase) : GameEvent
    data class CommunityCardsDealt(val count: Int) : GameEvent
    data object GameEnded : GameEvent
}
```

These are **illustrations**, not complete APIs. Player identity, call/all-in handling, failures, and access control belong to later design. `sealed` provides known direct variants and exhaustive `when`; an interface allows implementers to also inherit a different class if needed.

## 8. Rules and transitions

- **State:** a value-like record of the current game.
- **Rules:** deterministic checks/calculations when possible; avoid modifying engine state or drawing from the deck inside validation routines.
- **Engine:** receives an intent, validates it, coordinates deck and rules, then publishes a new state or a failure.
- **Evaluation:** completed M2 components for hand comparisons.

Conceptual flow:

```text
GameAction / advance request
  → validate current phase, actor, chips, deck capacity and rules
  → determine required draws and updates
  → draw (private Deck)
  → construct new PlayerState(s), board and GameState
  → replace GameEngine.currentState
  → emit optional GameEvent / safe GameView
```

### Atomicity caveat

A private *mutable* deck and immutable state snapshot are not automatically an atomic transaction. If drawing succeeds and the state update fails, the deck and state could diverge. For this CLI scope: validate before drawing, minimize potential failures between draw and commit, and test invariants. For stronger guarantees, a future design can represent deck order/cursor as part of an immutable internal machine state and calculate a full transition before publishing. Merely returning a `TransitionResult` is not sufficient if draws still mutate a hidden deck.

### Concurrency caveat

This plan assumes a **single-threaded, single-process engine**. `private set` and immutable snapshots do not make compound transitions thread-safe. Multiplayer/network concurrency would require serialization, locks, actor-style processing, or another explicit concurrency strategy.

## 9. Tests and acceptance criteria

### Already done

- M1: `Card` / `Deck`, including validation and draw tests.
- M2: `HandCategory`, `HandStrength`, five-card `HandEvaluator`, seven-card `BestHandFinder` with tests.
- Testing infrastructure: Gradle/Kover, HTML/XML coverage, threshold verification, GitHub Actions CI. **Updated CI workflow was confirmed running successfully on GitHub.**
- Snapshot of reviewed `poker.model` coverage: **96.5% lines**, **87.5% branches**. Thresholds used/planned: **90% lines**, **80% branches** for the filtered project model scope; repository settings remain the source of truth.

### M3 expected tests

| Concern | Test case |
|---|---|
| `GamePhase` | Values / any deliberately supported phase progression behavior |
| `PlayerState` | Valid identity, chip constraints, hole-card shape |
| `GameState` | Includes all players; phase/board counts; unchanged previous snapshots |
| Game start | Deal two unique cards per player; preserve private hole cards |
| Phase advances | Correct `0 → 3 → 4 → 5` board-card counts |
| Card uniqueness | No duplicates across player hands and community board |
| Invalid actions | Reject illegal street changes / insufficient cards without partial corruption |
| Player visibility | No other player's unrevealed hole cards in a `PlayerView` |
| Showdown | Correct `BestHandFinder` result, ties, exclude folded players where applicable |

Tests should check **invariants and public behavior**, not only maximize Kover percentage. An intentionally unreachable defensive `checkNotNull` branch does not justify corrupting a good design solely to reach 100%.

## 10. Suggested package organization

```text
src/main/kotlin/poker/
  model/
    Suit.kt / Rank.kt / Card.kt    # existing layout may combine these
    Deck.kt
    HandCategory.kt
    HandStrength.kt
    HandEvaluator.kt
    BestHandFinder.kt
    GamePhase.kt                 # M3.1
    PlayerState.kt               # M3.2, required target model
    GameState.kt                 # M3.3, contains players
  engine/
    GameEngine.kt                # M3.4
  rules/
    PhaseRules.kt                # add when useful
    BettingRules.kt              # M4
    ShowdownResolver.kt          # when useful
  action/
    GameAction.kt                # M4
  event/
    GameEvent.kt                 # optional
  view/
    GameView.kt                  # when UI/player views appear
  cli/
    ...                          # M5

src/test/kotlin/poker/...
.github/workflows/ci.yml
```

This is a **target**, not an instruction to refactor existing packages immediately.

## 11. Delivery roadmap — small steps

| Milestone | Deliverable | Acceptance focus |
|---|---|---|
| **M3.1** | `GamePhase` enum | Clear phase meanings; optional progression contract |
| **M3.2** | Immutable `PlayerState` | Player ID, chips, hole cards, folded state + invariants |
| **M3.3** | Immutable `GameState` **including `players`** | Complete minimum game snapshot, no mutable leaks |
| **M3.4** | `GameEngine` owning deck and current state | Controlled initialization, dealing and phase advances |
| **M3.5** | Lifecycle tests | Unique cards, correct counts, valid/invalid transitions |
| **M4** | Betting engine and round state | Blinds, action legality, bets, chips, pots, all-in / side pots |
| **M5** | Bot + CLI | Playable interaction and safe views |
| **M6** | Integration & polish | End-to-end flow, edge cases, UX and documentation |

**Immediate task:** Implement `GamePhase` and its chosen behavior; then design `PlayerState` before constructing `GameState`. The target architecture explicitly includes both. Continue the established workflow: **you implement each small module; I review design, Kotlin semantics and tests.**

## 12. Architecture decisions vs deferred questions

**Accepted now**

1. `GamePhase` is an `enum class`.
2. `PlayerState` and `GameState` are immutable-style value models. **`GameState.players` is mandatory in the target model.**
3. `GameEngine` owns the current snapshot reference and controls deck operations.
4. Rules are separated into testable functions/components when complexity warrants.
5. Completed M2 evaluators are reused at showdown.
6. CLI receives safe projected state, not arbitrary private/internal game information.

**Deferred, explicitly**

- Whether `GamePhase.next()` returns a nullable value or progression is exclusively engine-managed.
- Final M4 schema for bets, commitments, all-in flags, positions, pots and side pots.
- Full game termination / restart semantics, including fold-to-win and `FINISHED`.
- Actions/events/result API details, burn-card policy, visibility after showdown.
- Persistence/replay, truly atomic card-state commits, concurrency and networking.

---

### Mental model

**`PlayerState`** = one player's current snapshot.  
**`GameState`** = the complete internal snapshot **including all players**.  
**`GameEngine`** = the only coordinator that changes which snapshot is current and deals from its private deck.  
**`GameRules`** = what actions are legal and how outcomes are determined.  
**`GameView`** = what a particular player is permitted to see.  
**`HandEvaluator` / `BestHandFinder`** = who holds the strongest hand.
