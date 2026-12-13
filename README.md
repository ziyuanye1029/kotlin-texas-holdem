# Kotlin Texas Hold'em ♠️

A simple Texas Hold'em poker game built with Kotlin/JVM.

This is a learning project focused on Kotlin, object-oriented design, game rules, state management, and automated testing.

## Project Status

**Work in progress.** The core engine can run a full simplified hand of Texas Hold'em: dealing, four betting streets with check/bet/call/raise/fold, pot and chip accounting, early finish when everyone else folds, and advancing to showdown. There is no playable UI yet, and blinds, side pots and pot payout are still to come.

- [x] M0 — Project Setup
- [x] M1 — Card & Deck
- [x] M2 — Hand Evaluator
- [x] M3 — Game Lifecycle
- [ ] M4 — Betting Engine *(in progress: M4.1–M4.5 done; blinds, side pots and payout remaining)*
- [ ] M5 — Bot & Console UI
- [ ] M6 — Integration & Polish

## Implemented

**Cards and hands**
- 52-card deck with shuffling and drawing
- Hand evaluation and best-five-card selection from seven cards

**Game lifecycle**
- Immutable `GameState` with validated invariants
- Phases: `PREFLOP → FLOP → TURN → RIVER → SHOWDOWN`, plus `HAND_COMPLETE` when only one player is left
- Dealer position and dealer-left action order
- Per-player views that hide other players' hole cards

**Betting**
- Actions: check, bet, call, raise, fold, with minimum-bet and minimum-raise rules
- `GameEngine.applyAction(playerId, action)`: checks the action is legal and affordable, then updates chips, pot and the queue of players still to act in one step. A rejected action leaves the state unchanged.
- `GameEngine.advancePhase()` only moves to the next street once every player has acted
- Players who are all-in are skipped; if fewer than two players can still bet, the remaining streets are dealt with no betting

**Testing**
- 205 automated tests: unit tests per component, plus multi-street integration scenarios (`GameEngineIntegrationTest`)
- CI on every push: tests plus Kover coverage report and threshold check

## Planned

- Blinds and dealer rotation across hands
- Short all-ins and side pots
- Showdown settlement and pot payout
- Human vs. bot gameplay in the terminal

## Tech Stack

- Kotlin/JVM
- Java 21
- Gradle with Kotlin DSL
- Kotlin Test / JUnit Platform

## Getting Started

**Prerequisites:** JDK 21 and a terminal. The included Gradle Wrapper downloads the configured Gradle version when needed.

From the repository root, build the project:

```bash
./gradlew build
```

Run the current application entry point:

```bash
./gradlew run
```

Run the tests:

```bash
./gradlew test
```

> At this stage, `run` starts a simple welcome program; gameplay is not implemented yet.

## Project Structure

```text
src/
├── main/kotlin/
│   ├── Main.kt
│   └── poker/
│       ├── model/    # Card, Deck, hand evaluation, PlayerState, GameState, BettingRoundState, BettingAction
│       ├── rules/    # GameRules (phase transitions), BettingRules (action legality)
│       ├── engine/   # GameEngine (game lifecycle), BettingEngine (betting-round transitions)
│       └── view/     # GameView, PlayerView (per-player safe views)
└── test/kotlin/poker/
    ├── model/        # unit tests for models and invariants
    ├── rules/        # unit tests for rules
    └── engine/       # GameEngine, BettingEngine, and integration tests

dev_logs/             # design docs, implementation plans, and development logs
```

## License

No license has been specified yet.
