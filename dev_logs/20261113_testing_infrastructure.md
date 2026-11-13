# Kotlin Poker — Testing Infrastructure: Kover, Coverage Quality Gate & GitHub Actions

**Date:** 2026-11-13  
**Project:** `kotlin-poker` / `kotlin-texas-holdem`  
**Stack:** Kotlin/JVM, Gradle (Kotlin DSL), JDK 21, Kotlin Test, Kover, GitHub Actions

> **Status note (latest conversation):** The initial GitHub Actions workflow ran successfully: both `test` and `koverVerify` passed. A later workflow enhancement to publish HTML/XML coverage reports and print coverage data was prepared locally, but the subsequent `git push` stalled due to a network issue. **The report-upload enhancement has not yet been confirmed running on GitHub.**

## 1. Goal and architecture

Move from manually running local tests to repeatable test verification on GitHub:

```text
Local development
   └─ ./gradlew test
         ↓
Git push / Pull request
         ↓
GitHub Actions (Ubuntu + JDK 21 + Gradle Wrapper)
         ├─ Unit tests                    → PASS / FAIL
         ├─ Kover HTML + XML reports       → inspectable results
         ├─ Kover console log             → numerical coverage in CI logs
         ├─ Upload coverage artifacts     → downloadable reports
         └─ Kover coverage verification   → quality gate PASS / FAIL
```

**Terminology:** This is primarily **CI (Continuous Integration)**: automated build/test/verification on changes. There is **no CD (Continuous Delivery/Deployment)** configured; no application is being released or deployed.

## 2. What was implemented

- [x] Add **Kover** Gradle plugin.
- [x] Run `koverHtmlReport` and inspect HTML coverage locally.
- [x] Review line, branch, method and class coverage.
- [x] Define target coverage thresholds for `poker.model`.
- [x] Run an initial GitHub Actions CI workflow successfully: `test` ✅, `koverVerify` ✅.
- [ ] Confirm the updated workflow that creates, uploads and prints coverage reports on GitHub (push was blocked by the network).

### 2.1 Kover plugin

The project added Kover in `build.gradle.kts`:

```kotlin
plugins {
    // Retain the project's existing Kotlin/JVM plugin configuration.
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
}
```

The version above is the version used in our setup instructions; check the actual `build.gradle.kts` for the authoritative version in the repository.

Useful commands:

```bash
./gradlew test                    # Run unit tests (can reuse up-to-date outputs)
./gradlew clean test              # Remove build/ and rebuild/test
./gradlew koverHtmlReport         # Generate HTML coverage report
./gradlew koverXmlReport          # Generate XML coverage report
./gradlew koverLog                # Print coverage figures in task output
./gradlew koverVerify             # Check configured coverage thresholds
./gradlew tasks --all             # Inspect available Gradle tasks
```

Local HTML report (typical path for this project):

```bash
open build/reports/kover/html/index.html
```

`./gradlew test` runs tests; **it does not, by itself, guarantee coverage quality-gate verification**. Explicitly run `koverVerify` (or wire it into another lifecycle task).

## 3. Actual coverage results (local HTML reports)

### 3.1 Whole-project summary

| Metric | Coverage | Covered / Total |
|---|---:|---:|
| Class | 80.0% | 8 / 10 |
| Method | 65.5% | 19 / 29 |
| Branch | 87.5% | 77 / 88 |
| Line | 86.0% | 111 / 129 |
| Instruction | 90.1% | 842 / 934 |

The whole-project aggregate was lowered by two packages from the original project setup: the **empty/default package** and `org.example` (both showed 0% line coverage). These were not the main focus of the poker engine.

### 3.2 `poker.model` package (the important scope)

| Metric | Coverage | Covered / Total |
|---|---:|---:|
| Class | **100.0%** | 8 / 8 |
| Method | 73.1% | 19 / 26 |
| Branch | **87.5%** | 77 / 88 |
| Line | **96.5%** | 111 / 115 |
| Instruction | **97.2%** | 842 / 866 |

Selected class breakdown:

| Class | Line | Branch | Method |
|---|---:|---:|---:|
| `BestHandFinder` | 95.2% | 90.9% | 100% |
| `HandEvaluator` | 100% | 97.4% | 44.4% |
| `HandStrength` | 100% | 100% | 100% |
| `Deck` | 88.2% | 87.5% | 80% |
| `Rank` | 93.3% | 0% | 66.7% |

**Interpretation:** High line coverage does not automatically mean every decision path is tested. The team chose not to chase 100% solely for the number. In particular, `BestHandFinder`'s `checkNotNull(bestHand)` failure path is defensive: valid seven-card input and a correct exhaustive DFS should always evaluate at least one five-card combination, so the null error path is unreachable under normal invariants.

`Rank.isFaceCard()` was identified as a likely source of uncovered branches, but its coverage was not prioritized for this milestone.

## 4. Coverage quality gate (thresholds)

The agreed thresholds for the **`poker.model` scope**:

- **Line coverage ≥ 90%**
- **Branch coverage ≥ 80%**

The configuration discussed for `build.gradle.kts` is:

```kotlin
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

kover {
    reports {
        filters {
            includes {
                classes("poker.model.*")
            }
        }
        verify {
            rule {
                bound {
                    minValue = 90
                    coverageUnits = CoverageUnit.LINE
                }
                bound {
                    minValue = 80
                    coverageUnits = CoverageUnit.BRANCH
                }
            }
        }
    }
}
```

*Note:* This is the configuration provided in our conversation, not an independently retrieved copy of the current repository. If Gradle reports a DSL error, consult the plugin version's documentation and the actual project file.

Test the gate:

```bash
./gradlew koverVerify
```

Optional negative test: temporarily change the line minimum to `99`, verify it fails (the recorded line coverage was 96.5%), then restore `90` and run it again. **Don't commit the temporary 99% rule.**

A quality gate enforces a minimum aggregate, not complete behavioral correctness. Tests must still assert meaningful behavior and edge cases.

## 5. GitHub Actions — initial workflow

Location: `.github/workflows/ci.yml` (note the leading dot in `.github`).

The initial cloud workflow contained:

```yaml
name: Kotlin CI

on:
  push:
  pull_request:

permissions:
  contents: read

jobs:
  test:
    name: Unit Tests & Coverage
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v6

      - name: Set up JDK 21
        uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '21'

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v6

      - name: Run unit tests
        run: bash ./gradlew test

      - name: Verify coverage threshold
        run: bash ./gradlew koverVerify
```

**Observed initial GitHub Actions result:**

| Gradle task | GitHub build outcome |
|---|---|
| `test` | ✅ |
| `koverVerify` | ✅ |

The runner reported **Gradle 8.14.4**. It flagged this version as outdated, which was an informational notice, **not a build failure**. A **Build Scan was not published**, which also was not an error.

### 5.1 Why the initial summary showed no coverage percentages

The `setup-gradle` job summary listed the Gradle tasks and PASS/FAIL outcomes. That proves `koverVerify` ran successfully, but **does not itself display precise line/branch percentages**. To inspect actual figures from the remote Linux runner, emit a report/log and upload the files.

## 6. Enhanced CI workflow (prepared locally; pending successful push)

This updated `.github/workflows/ci.yml` was drafted to make the coverage figures visible and downloadable:

```yaml
name: Kotlin CI

on:
  push:
  pull_request:

permissions:
  contents: read

jobs:
  test:
    name: Unit Tests & Coverage
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v6

      - name: Set up JDK 21
        uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '21'

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v6

      - name: Run unit tests
        run: bash ./gradlew test

      - name: Generate coverage report
        run: bash ./gradlew koverHtmlReport koverXmlReport

      - name: Upload coverage report
        if: always()
        uses: actions/upload-artifact@v7
        with:
          name: kover-coverage-report
          path: |
            build/reports/kover/html/
            build/reports/kover/report.xml
          if-no-files-found: warn

      - name: Print coverage results
        run: bash ./gradlew koverLog

      - name: Verify coverage threshold
        run: bash ./gradlew koverVerify
```

**Execution order matters:** generate the coverage reports **before** the verification step, so they can already exist when a threshold check later fails.

**Failure behavior nuance:** `if: always()` allows the artifact upload step to run even after an earlier step fails, but it cannot upload reports that were never generated (e.g. if unit tests failed before report generation). `if-no-files-found: warn` avoids failing the upload step solely because no files exist.

Where to see results **after this version is successfully pushed and runs**:

1. Open the repository's **Actions** tab → **Kotlin CI** → selected run.
2. Expand **Print coverage results** to see Kover's logged metrics.
3. Find **Artifacts** on the run summary, download **`kover-coverage-report`**, extract, and open `html/index.html`.
4. Expand **Verify coverage threshold** to inspect PASS/FAIL and failure details.

An artifact is a stored output from a workflow run, not the same as the Gradle build cache.

## 7. Gradle caching and build output explained

The first successful GitHub Actions run showed:

| Cache indicator | Result |
|---|---:|
| Entries restored | 0 |
| Entries saved | 8 |
| Saved total | 288 MB |

This was consistent with a **cold cache**: there was no matching previous cache to restore. The action saved Gradle Wrapper distributions, dependencies and other build state to improve the likelihood of faster later runs. A cache hit is **not guaranteed**; keys, branches and changed dependencies affect reuse.

The initial CI's two tasks used the **Gradle Wrapper** and a shared job workspace, so the second task could reuse work already performed by the first.

`UP-TO-DATE` means Gradle determined a task's inputs/outputs did not require recomputation. It is not equivalent to a newly rerun test, and `clean` removes project build output but does not necessarily remove global caches.

## 8. Key concepts to remember

| Concept | Meaning | In this project |
|---|---|---|
| Unit test | Assert behavior for a small component | `HandEvaluatorTest`, `BestHandFinderTest`, etc. |
| Line coverage | Proportion of source lines executed | `poker.model`: 96.5% |
| Branch coverage | Proportion of instrumented conditional outcomes executed | `poker.model`: 87.5% |
| Method coverage | Proportion of instrumented methods executed | `poker.model`: 73.1% |
| Kover | Kotlin/JVM code coverage Gradle plugin | Generates reports and verifies thresholds |
| Quality gate | Automated pass/fail policy | Minimum 90% line, 80% branch |
| CI | Automated integration checks on commits/PRs | GitHub Actions runs tests + Kover |
| CD | Automated delivery/deployment | **Not configured** |
| Artifact | Files retained from a workflow run | HTML/XML coverage reports |
| Cache | Reusable dependency/build data | Gradle state cache |
| Gradle Wrapper | Project-pinned Gradle invocation | `bash ./gradlew ...` |

**Remember:** Tests passing ≠ coverage is sufficient; high coverage ≠ correctness; a passing quality gate ≠ 100% coverage.

## 9. Remaining action items

- [ ] Retry pushing the enhanced CI workflow after the network issue resolves:

  ```bash
  git status
  git add .github/workflows/ci.yml
  git commit -m "ci: publish Kover coverage reports"  # only if not already committed
  git push
  ```

- [ ] Confirm the **new** GitHub Actions run passes `test`, report generation, `koverLog` and `koverVerify`.
- [ ] Download the `kover-coverage-report` artifact and check that the remote HTML report opens successfully.
- [ ] Optionally revisit Gradle version upgrades later; not a blocker for M3.
- [ ] Continue **M3 — Game Lifecycle**, starting with `GamePhase` and states `PREFLOP → FLOP → TURN → RIVER → SHOWDOWN`.

## 10. Takeaway

**M2 and the initial testing-infrastructure CI gate are working.** The project now has unit tests, Kover reporting, and a remote quality-gate run that passed. The remaining CI improvement is **visibility**—publishing exact coverage data and downloadable artifacts—which was written but still needs a successful push and GitHub run to confirm.
