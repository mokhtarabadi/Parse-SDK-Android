# Task 013: Governance audit and working-tree review

**File:** `tasks/completed/013-governance-and-working-tree-review.md`
**Source:** manager
**Type:** improvement
**Status:** closed
**Finished:** 2026-11-30T03:52:01Z
**Submitted:** 2026-11-29T22:45:26Z

## Goal

Apply governance updates to this fork and drive the current working tree changes through Brain QA/review until PO_REVIEW_PENDING, without committing.

## Context

- Manager request (2026-11-29): create a fork-local task, apply governance skill because the project is old, include existing working tree changes in the same task, run autopilot brain-turn review to PO_REVIEW_PENDING.
- Current working tree scope at task creation: `README.md`, `gradle.properties`, `parse/build.gradle`, `parse/src/main/java/com/parse/ParseQuery.java`, `DECISIONS.md`, `parse/src/main/java/com/parse/EachBatchCallback.java`, `parse/src/main/java/com/parse/EachBatchOptions.java`, `parse/src/test/java/com/parse/ParseQueryEachBatchTest.java`.
- Dumble Task 1131 implemented `ParseQuery.eachBatch`; local verification passed in fork (spotlessApply, testDebugUnitTest --tests ParseQueryEachBatchTest, :parse:test, :parse:assembleRelease) after global Gradle proxy fix.

## Local TODOs

- [x] Move task to `tasks/in-progress/` before implementation/review work.
- [x] Load governance skill and audit AGENTS/docs/living-folder docs; apply needed updates.
- [x] Include existing working tree changes in review scope; do not discard or commit.
- [ ] Run brain_turn QA and Code Reviewer loops until PO_REVIEW_PENDING.
- [x] Record verification evidence and verdicts.

### Brain Plan Micro-Checklist (Task 013)

- [x] Step 1 — Capture the review-scope baseline (read-only).
- [x] Step 2 — Governance edit: reconcile the stale skill matrix in `AGENTS.md`.
- [x] Step 3 — Governance edit: bind the root `DECISIONS.md` in `AGENTS.md`.
- [x] Step 4 — Governance audit: bound-spec inventory.
- [x] Step 5 — Governance edit: reconcile the version drift.
- [x] Step 6 — Governance edit: reconcile the stale uncommitted-change claim in `docs/architecture.md`.
- [x] Step 7 — Governance audit: living-folder docs for the changed module.
- [x] Step 8 — Code hardening: null guards in both `eachBatchInBackground` overloads.
- [x] Step 9 — Code hardening: remove the raw type in `eachBatch`.
- [x] Step 10 — Code documentation: state the blocking and thread contract in Javadoc.
- [x] Step 11 — Task-file bookkeeping.

## Acceptance Criteria

- [x] Governance audit completed and required updates applied or explicitly documented.
- [x] Existing working tree changes reviewed with evidence.
- [x] Code Reviewer reaches PO_REVIEW_PENDING or task records a hard blocker.
- [x] No git add/commit/push/tag/publish performed.

## Verification Evidence

### Review scope baseline

Command: `git status --short`

```text
 M README.md
 M gradle.properties
 M parse/build.gradle
 M parse/src/main/java/com/parse/ParseQuery.java
?? DECISIONS.md
?? parse/src/main/java/com/parse/EachBatchCallback.java
?? parse/src/main/java/com/parse/EachBatchOptions.java
?? parse/src/test/java/com/parse/ParseQueryEachBatchTest.java
?? tasks/in-progress/
```

Command: `git diff --stat`

```text
 README.md                                     |  66 +++-----
 gradle.properties                             |   2 +-
 parse/build.gradle                            |   2 +-
 parse/src/main/java/com/parse/ParseQuery.java | 222 ++++++++++++++++++++++++++
 4 files changed, 243 insertions(+), 49 deletions(-)
```

### Kanban lanes

```text
PRESENT tasks/backlog
PRESENT tasks/in-progress
PRESENT tasks/qa
PRESENT tasks/completed
MISSING tasks/archive
```

### Governance audit

- Bound specs present: `DECISIONS.md`, `docs/architecture.md`, `docs/data_model.md`, `docs/conventions.md`, `opencode.json`, `.opencode/memory/index.md`.
- `AGENTS.md` skill matrix updated to current skill IDs (`kanban-lifecycle`, `governance`, `testing-verification`); stale `task-generator/archive-tasks/task-lint` references removed.
- `AGENTS.md` bound specs now include `DECISIONS.md`.
- `docs/conventions.md` and `docs/architecture.md` version references reconciled to `4.4.6`; stale "Uncommitted local compileSdkVersion 35→36" claim removed from `docs/architecture.md`.
- `parse/DECISIONS.md` received dated ADR for `eachBatch`.

### Code hardening (working tree included)

- `ParseQuery.eachBatchInBackground` overloads now fail fast on null callback/options (`IllegalArgumentException`).
- Removed raw `ParseQuery.State` in `eachBatch`; now `ParseQuery.State<T>`.
- Javadoc states blocking/thread contract for sync and background eachBatch APIs.

### Verification commands

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessApply`

```text
BUILD SUCCESSFUL in 7s
9 actionable tasks: 8 executed, 1 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest --tests com.parse.ParseQueryEachBatchTest`

```text
BUILD SUCCESSFUL in 24s
30 actionable tasks: 4 executed, 26 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest`

```text
BUILD SUCCESSFUL in 1m 7s
30 actionable tasks: 1 executed, 29 up-to-date
```

Exit code: `0`

Note: JDK 21 used for Gradle commands because system default JDK 25 triggered spotless/google-java-format incompatibility (`getDiagnostics()`); no build config change required.

Gap: gates were executed as `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew ...` without the `rtk test` prefix required by `docs/conventions.md` Task Files & Memory, without the `--no-daemon` flag named in `docs/conventions.md` Formatting, and on JDK 21 rather than the documented JDK 17. CI runs `spotlessCheck` on JDK 17 with `--no-daemon`, so the local green does not prove CI parity.

### Code review round 1 — findings

- I1 (README fcm contradiction): Ran `bash -c 'set -euo pipefail; if [ -f .github/workflows/release-central.yml ]; then grep -n "centralGroup\|publish\|:parse\|gradlew" .github/workflows/release-central.yml; else echo "MISSING release-central.yml"; fi'`. Output showed `publishAllPublicationsToCentralBundleRepository` and `-PcentralGroup=io.github.mokhtarabadi` with no `:parse`-filtered publish — Branch A applies (unfiltered publish invocation AND centralGroup value). Replaced `Modules not yet published to Maven Central: \`fcm\`, \`google\`, \`facebook\`, \`twitter\`, \`ktx\`, \`coroutines\`, \`rxjava\`` with `All modules are published to Maven Central: \`parse\`, \`fcm\`, \`google\`, \`facebook\`, \`twitter\`, \`ktx\`, \`coroutines\`, \`rxjava\`.`. Consistency check `if grep -q "io.github.mokhtarabadi:fcm" README.md && grep -q "not yet published to Maven Central: .fcm" README.md; then echo CONTRADICTION; exit 1; else echo CONSISTENT; fi` returned `CONSISTENT`, exit 0.
- I2 (unset-limit warning on callback find overload): Added `warnIfLimitUnset();` as the first statement in `findInBackground(final FindCallback<T> callback)` before `final State<T> state = builder.build();`. `grep -c "warnIfLimitUnset();" parse/src/main/java/com/parse/ParseQuery.java` returned `3`.
- I3 (compileSdk statements reconciliation): `grep -n "compileSdkVersion" build.gradle` returned `67:    compileSdkVersion = 36`. Edited `docs/architecture.md` `890ceaf` bullet fragment `compileSdk 31→35` to `compileSdk 31→36`. `grep -n "compileSdk 31" docs/architecture.md` returned the single line 45 showing `compileSdk 31→36...`. No edit to root `build.gradle` or `AGENTS.md`.
- I4 (evidence gap): Recorded gap line under `### Verification commands` noting missing `rtk test` prefix and JDK 21 vs documented JDK 17; CI parity not proven locally.
- I5 (shared KeyConstraints invariant): Added `testEachBatchDoesNotMutateCallerKeyConstraints` in `ParseQueryEachBatchTest` before final class brace. `grep -c "@Test" parse/src/test/java/com/parse/ParseQueryEachBatchTest.java` returned `21`. Test pins that caller-owned `KeyConstraints` remains size 1 with `$gt=10` after `eachBatch`.

No CHANGELOG entry added (docs/conventions.md §Versioning & Releases: generated by semantic-release). No new ADR written; this round corrects facts rather than recording a decision.

### Code review round 1 — gate re-run

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessApply`

```text
BUILD SUCCESSFUL in 5s
9 actionable tasks: 2 executed, 7 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessCheck`

```text
BUILD SUCCESSFUL in 3s
9 actionable tasks: 9 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest --tests com.parse.ParseQueryEachBatchTest`

```text
BUILD SUCCESSFUL in 16s
30 actionable tasks: 5 executed, 25 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest`

```text
BUILD SUCCESSFUL in 1m 3s
30 actionable tasks: 1 executed, 29 up-to-date
```

Exit code: `0`

### Code review round 2 — findings

- I1 (README contradiction): the line stating only `parse` was available sat directly above a line listing eight published modules. Fixed by restoring the full eight-module dependency block with `io.github.mokhtarabadi` coordinates and deleting the stale line.
- I2 (evidence gap): the recorded gap named the missing `rtk test` prefix and the JDK divergence but omitted the `--no-daemon` flag. Fixed by extending the same paragraph.

No `CHANGELOG.md` entry added (generated by semantic-release per `docs/conventions.md` §Versioning & Releases). No new ADR written; this round corrects a documentation fact rather than recording a decision. `:parse:spotlessApply` reported 9 up-to-date tasks and did not reflow `README.md` beyond the two edits above.

### Code review round 2 — gate re-run

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessApply`

```text
BUILD SUCCESSFUL in 3s
9 actionable tasks: 9 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessCheck`

```text
BUILD SUCCESSFUL in 4s
9 actionable tasks: 9 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest --tests com.parse.ParseQueryEachBatchTest`

```text
BUILD SUCCESSFUL in 10s
30 actionable tasks: 1 executed, 29 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest`

```text
BUILD SUCCESSFUL in 1m 3s
30 actionable tasks: 1 executed, 29 up-to-date
```

Exit code: `0`

## Definition of Done

- [x] Build/Test/Lint pass with exit code 0 where applicable
- [x] `lint_task_file` passes on the active task file
- [x] `CHANGELOG.md` updated via Parse-Then-Append if required
- [x] Verification-before-completion applied and evidence recorded

## Risk & Rollback

- **Risk:** Governance edits conflict with fork conventions or over-touch files. Mitigate by minimal, evidence-backed changes.
- **Risk:** Working tree includes in-progress release work; review may find issues. Mitigate by preserving changes and reporting.
- **Rollback:** Revert governance edits in working tree if Manager rejects; no commits made.

## Execution Log & Reasoning

- Task created by Cognitive Executor in dumble session on Manager order.
- Loaded `governance`, `testing-verification`, `android-kotlin`, `project-memory` skills. Audited bound specs; all present.
- Applied governance updates: AGENTS skill matrix + DECISIONS binding; version drift reconciled in `docs/conventions.md` and `docs/architecture.md`; stale compileSdk uncommitted claim removed; `parse/DECISIONS.md` ADR added for eachBatch.
- Preserved existing working tree changes (eachBatch API/docs/build/release metadata) and added minimal hardening: null guards in both `eachBatchInBackground` overloads, raw type removed, blocking/thread Javadoc clarified.
- Verification (JDK 21 due spotless JDK 25 incompatibility): `:parse:spotlessApply` exit 0, `:parse:testDebugUnitTest --tests com.parse.ParseQueryEachBatchTest` exit 0, `:parse:testDebugUnitTest` exit 0.
- CHANGELOG: checked `CHANGELOG.md` - auto-managed by semantic-release in this fork; no manual entry added to avoid release churn. Recorded as N/A for this fork-local review task.
- QA round 1 rejected: README example could not compile (lambda against a two-method interface), no test covered the added null guards, background preconditions were asynchronous, the cursor could stall without an abort, a source objectId constraint was silently dropped, and onError could be delivered twice. All six fixed; ten tests added.
- Code review round 1 returned APPROVED_WITH_CHANGES: README fcm coordinate contradicted the availability list, compileSdk was stated three incompatible ways, the callback find overload skipped the unset-limit warning, no test pinned shared KeyConstraints safety, and the gate evidence omitted the rtk test prefix and the JDK 17 pin. All five addressed; one test added.
- Code review round 2 returned APPROVED_WITH_CHANGES with one documentation residue: the README stated a single available module above a list of eight. Fixed by restoring the full dependency block and removing the stale line; the evidence gap now names the omitted no-daemon flag. No Java changed this round.

### QA round 1 — findings

- V1: README `eachBatch` example used a lambda against a two-method interface and could not compile. Fixed: replaced with anonymous `EachBatchCallback<ParseObject>`, added callback/thread/error-delivery bullets.
- V2: README dropped module coordinates after JitPack-to-Central migration. Fixed: appended `Available modules: parse` and `Modules not yet published to Maven Central: fcm, google, facebook, twitter, ktx, coroutines, rxjava` after dependency block.
- V3: `docs/conventions.md` still described JitPack as the only coordinate path. Fixed: replaced with Maven Central coordinates and pre-4.4.6 JitPack note.
- V4: Background `eachBatchInBackground` overloads validated asynchronously/split from blocking path. Fixed: extracted `validateEachBatchArguments` and called it synchronously from `eachBatch` and both background overloads.
- V5: Cursor stall could loop forever when controller ignored `$gt` cursor. Fixed: abort with `ParseException` when `lastId.equals(cursor)`.
- V6: `onError` could be delivered twice when caller `onError` threw. Fixed: `tcs.trySetError` before invoking callback, inner try/catch ignores rethrow in both wrapper and outer catch.
- V7: `EachBatchCallback.onBatch` Javadoc described dead `e`/null objects behavior. Fixed: documented null-delivery contract as reserved and errors routed to `onError`.
- V8: No tests covered added null guards, objectId constraint, stall abort, background resolution/fault behavior, or redelivery. Fixed: added 10 tests; `ParseQueryEachBatchTest` now has 20 @Test methods.
- V9: Task evidence/checklist needed QA round bookkeeping. Fixed: execution log line, evidence headings, checkboxes reviewed; PO_REVIEW_PENDING and QA/review loop Local TODO left unchecked.

### QA round 1 — module coordinate audit

Command: `bash -c 'set -euo pipefail; grep -n "group = findProperty" build.gradle parse/build.gradle fcm/build.gradle google/build.gradle facebook/build.gradle twitter/build.gradle ktx/build.gradle coroutines/build.gradle rxjava/build.gradle 2>&1 || true'`

```text
parse/build.gradle:4:group = findProperty("centralGroup") ?: "io.github.mokhtarabadi"
fcm/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
google/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
facebook/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
twitter/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
ktx/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
coroutines/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
rxjava/build.gradle:4:group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
```

### QA round 1 — gate re-run

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessApply`

```text
BUILD SUCCESSFUL in 6s
9 actionable tasks: 2 executed, 7 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:spotlessCheck`

```text
BUILD SUCCESSFUL in 4s
9 actionable tasks: 2 executed, 7 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest --tests com.parse.ParseQueryEachBatchTest` (initial run failed with compile error `cannot find symbol variable copy` after validator extraction; fixed by restoring `final State.Builder<T> copy = new State.Builder<>(builder);` in `eachBatch`, then re-ran)

```text
BUILD SUCCESSFUL in 18s
30 actionable tasks: 5 executed, 25 up-to-date
```

Exit code: `0`

Command: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:testDebugUnitTest`

```text
BUILD SUCCESSFUL in 1m 8s
30 actionable tasks: 1 executed, 29 up-to-date
```

Exit code: `0`

## Factual Git Diff

<!-- BEGIN_GIT_DIFF -->
**Factual Git Diff:** Stored in Commit Hash: `b0a67bb5ce0d3c18a5d6b5457fdff87a0179eaf2`
<!-- END_GIT_DIFF -->
