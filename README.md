# Kotlin Texas Hold'em ♠️

A simple Texas Hold'em poker game built with Kotlin/JVM.

This is a learning project focused on Kotlin, object-oriented design, game rules, state management, and automated testing.

## Project Status

**Work in progress.** The card and deck models are implemented, and the deck unit tests are passing. The playable poker game is still under development.

- [x] M0 — Project Setup
- [x] M1 — Card & Deck
- [x] M2 — Hand Evaluator
- [x] M3 — Game Lifecycle
- [ ] M4 — Betting Engine
- [ ] M5 — Bot & Console UI
- [ ] M6 — Integration & Polish

## Implemented

- Four suits and thirteen ranks (52 unique cards)
- Deck initialization and shuffling
- Drawing one or multiple cards
- Validation for invalid draw requests and empty decks
- Unit tests for deck behavior and error cases

## Planned

- Evaluate and compare poker hands
- Pre-flop, Flop, Turn, River, and Showdown phases
- Blind posting, betting actions, and pot management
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
│   └── poker/model/
│       ├── Card.kt
│       └── Deck.kt
└── test/kotlin/poker/model/
    └── DeckTest.kt
```

## License

No license has been specified yet.
