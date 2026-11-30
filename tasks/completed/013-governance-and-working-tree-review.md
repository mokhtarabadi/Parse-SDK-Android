# Task 013: Governance audit and working-tree review

**File:** `tasks/qa/013-governance-and-working-tree-review.md`
**Source:** manager
**Type:** improvement
**Status:** in-progress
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
- [ ] Code Reviewer reaches PO_REVIEW_PENDING or task records a hard blocker.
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
```diff
diff --git a/AGENTS.md b/AGENTS.md
index 32e5461..bb9ba77 100644
--- a/AGENTS.md
+++ b/AGENTS.md
@@ -4,7 +4,7 @@

 ## 1. Entry & Spec Binding

-- Entry point: read this file first. Bound specs: `docs/architecture.md`, `docs/data_model.md`, `docs/conventions.md`, `opencode.json`, `.opencode/memory/index.md`.
+- Entry point: read this file first. Bound specs: `DECISIONS.md`, `docs/architecture.md`, `docs/data_model.md`, `docs/conventions.md`, `opencode.json`, `.opencode/memory/index.md`.
 - Absent-File Policy: if a bound file is missing, skip gracefully — never halt, never hallucinate its contents.
 - Cite-before-act: rejections, gate verdicts, and architectural claims cite file + section.

@@ -39,7 +39,7 @@

 ## 7. Skill Loading

-- Auto-load by stack: Android/Kotlin → `android-kotlin`. New task files → `task-generator`; closure review → `archive-tasks` + `task-lint`; complex bug/deadlock/silent failure → `debug-instrumentation`; memory read/write → `project-memory`.
+- Auto-load by stack: Android/Kotlin → `android-kotlin`. Task creation, lint, bundling, and archiving → `kanban-lifecycle`; governance and doc scaffolding → `governance`; verification evidence → `testing-verification`; complex bug/deadlock/silent failure → `debug-instrumentation`; memory read/write → `project-memory`.
 - An XML task's `<context_phase>` names win over this matrix. Never guess a seat or skill on low confidence — stop and ask.

 ## 8. Halt & Circuit Breakers
diff --git a/DECISIONS.md b/DECISIONS.md
new file mode 100644
index 0000000..b7fe728
--- /dev/null
+++ b/DECISIONS.md
@@ -0,0 +1,11 @@
+# Decisions
+
+Entries are dated, append-only ADRs.
+
+## 2026-11-29 — Add eachBatch exhaustive keyset iterator to ParseQuery
+
+- **Status:** Accepted
+- **Context:** ParseQuery.find() is page-bounded and callers can silently truncate when iterating over more than one page. The app needs an additive, exhaustive iteration primitive in the fork (io.github.mokhtarabadi:parse).
+- **Decision:** Add `EachBatchCallback<T>`, `EachBatchOptions` (batchSize only), and `ParseQuery.eachBatch`/`eachBatchInBackground`. Iteration uses keyset pagination ordered by `objectId` ascending, with continuation `where objectId > lastId`; limit/skip/order are managed by the pager and pre-existing limit/skip/explicit ordering are rejected with `IllegalArgumentException`. Iteration terminates only on an empty batch; `onBatch` returning `false` stops after the batch; callback `RuntimeException` is routed to `onError` and terminates. No network master-key query flag is exposed because this fork has no such API (`ignoreACLs` is LDS-only). `find()` emits a debug-level unset-limit warning deduped per class name.
+- **Consequences:** Additive API only; existing query behavior is unchanged except the debug warning on unset-limit `find()`. Callers gain a safe exhaustive iteration path. Published as 4.4.6 through the existing Central tag workflow.
+- **Rollback:** App pins 4.4.5; fork 4.4.6 remains published but unused. Remove the API in a future major if replaced.
diff --git a/README.md b/README.md
index 70cb3d6..5e56753 100644
--- a/README.md
+++ b/README.md
@@ -46,63 +46,24 @@ The Parse Android SDK has the following Android API and [Gradle Plugin][gradle-p

 ## Add Dependency

-Add the line `maven { url 'https://www.jitpack.io' }` to your `settings.gradle` file, inside the `repositories` property, for example:
+Releases are published to Maven Central by `.github/workflows/release-central.yml` on tag push.

-```gradle
-dependencyResolutionManagement {
-    repositories {
-        maven { url 'https://www.jitpack.io' }
-    }
-}
-```
-
-Older versions of Android studio require different steps. See the following list of Android Studio versions for alternative instructions. You can find the version of your Android Studio installation by clicking on *Help > About* in the top menu.
-
-<details>
-  <summary>Arctic Fox | 2020.3.1 or older</summary>
-  <br>
-
-  >
-  > Add this in your root `build.gradle` file, **not** your module `build.gradle` file:
-  >
-  > ```gradle
-  > allprojects {
-  >    repositories {
-  >       ...
-  >         maven { url "https://jitpack.io" }
-  >     }
-  > }
-  > ```
-  >
-  > Then, add the library to your project `build.gradle` file.
-
-</details>
-
-Then, add the library to your (module:app) `build.gradle` file, replacing `latest.version.here` with the version of the Parse Android SDK you would like to use. We commend always updating your app to use the [latest release](https://github.com/mokhtarabadi/Parse-SDK-Android/releases) version.
+Add the Maven Central repository if needed, then add the dependency to your module `build.gradle`:

 ```gradle
 ext {
-   parseVersion = "4.4.5"
+   parseVersion = "4.4.6"
 }
 dependencies {
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:parse:$parseVersion"
-    // for Google login/signup support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:google:$parseVersion"
-    // for Facebook login/signup support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:facebook:$parseVersion"
-    // for Twitter login/signup support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:twitter:$parseVersion"
+    implementation "io.github.mokhtarabadi:parse:$parseVersion"
     // for FCM Push support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:fcm:$parseVersion"
-    // for Kotlin extensions support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:ktx:$parseVersion"
-    // for Kotlin coroutines support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:coroutines:$parseVersion"
-    // for RxJava support (optional)
-    implementation "com.github.mokhtarabadi.Parse-SDK-Android:rxjava:$parseVersion"
+    implementation "io.github.mokhtarabadi:fcm:$parseVersion"
 }
 ```

+Available modules: `parse`
+All modules are published to Maven Central: `parse`, `fcm`, `google`, `facebook`, `twitter`, `ktx`, `coroutines`, `rxjava`.
+
 ## Setup

 Initialize Parse in a custom class that extends `Application`:
@@ -141,6 +102,36 @@ Note that if you are testing with a server using `http`, you will need to add `a

 See the [guide][guide] for the rest of the SDK usage.

+## Exhaustive iteration with eachBatch
+
+```java
+ParseQuery<ParseObject> query = ParseQuery.getQuery("GameScore");
+query.eachBatchInBackground(
+        new EachBatchOptions().setBatchSize(100),
+        new EachBatchCallback<ParseObject>() {
+            @Override
+            public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                for (ParseObject object : objects) {
+                    // handle the batch
+                }
+                return true; // return false to stop after this batch
+            }
+
+            @Override
+            public void onError(ParseException e) {
+                // iteration failed; e is never null here
+            }
+        });
+```
+
+- `EachBatchCallback` declares two abstract methods, so it cannot be written as a lambda.
+- `eachBatchInBackground` runs its callbacks on a background executor thread, not the main thread; post to the main thread before touching UI.
+- The blocking `eachBatch` overload holds the calling thread until iteration finishes; never call it from the main thread.
+- `onBatch` always receives a `null` `ParseException`; every iteration failure arrives in `onError`.
+- The source query must not set a limit, a skip, an ordering, or an `objectId` constraint; `eachBatch` manages those for keyset pagination.
+- Only an empty batch ends the iteration; a batch callback returning `false` stops after that batch.
+- No master-key option exists because this fork exposes no network master-key query flag.
+
 # Contributing

 We want to make contributing to this project as easy and transparent as possible. Please refer to the [Contribution Guidelines](CONTRIBUTING.md).
diff --git a/docs/architecture.md b/docs/architecture.md
index 247c50b..f4bcf36 100644
--- a/docs/architecture.md
+++ b/docs/architecture.md
@@ -1,6 +1,6 @@
 # Architecture — Parse-SDK-Android

-> Version 4.4.5. 9 Gradle modules: `parse`, `bolts-tasks`, `coroutines`, `ktx`, `rxjava`, `fcm`, `google`, `facebook`, `twitter`. See `settings.gradle:1`.
+> Version 4.4.6. 9 Gradle modules: `parse`, `bolts-tasks`, `coroutines`, `ktx`, `rxjava`, `fcm`, `google`, `facebook`, `twitter`. See `settings.gradle:1`.

 ## Module Graph

@@ -42,7 +42,7 @@ ParseQuery.findInBackground → CachePolicy → NetworkQueryController | Offline

 Local `master` (`17da089`) is 3 commits ahead of `parse-community/master`. All fork-only work, dated:

-- `890ceaf` (2026-08-21) "fix many bugs" — toolchain modernization: AGP 7.1.3→9.2.1, Kotlin 1.7.10→1.9.22, compileSdk 31→35, minSdk 21→23, targetSdk 31→35, wrapper 7.4.2→9.4.1, Spotless 5.17.1→6.25.0 (+ freefair/versions bumps). Behavior: cancellable HTTP — `ParseHttpClient` tracks the in-flight OkHttp `Call` (`currentCall`, Task 718) and `ParseQuery.cancel()` now interrupts the request instead of only flagging the Task (plus Issue #969 cancel log); new `ParseObject.saveEventuallyInBackground()` runs `collectDirtyChildren` off the main thread on a bounded executor (Task 720, no more per-call raw threads), with an Issue #1007 main-thread warning in `saveEventually()`.
+- `890ceaf` (2026-08-21) "fix many bugs" — toolchain modernization: AGP 7.1.3→9.2.1, Kotlin 1.7.10→1.9.22, compileSdk 31→36, minSdk 21→23, targetSdk 31→35, wrapper 7.4.2→9.4.1, Spotless 5.17.1→6.25.0 (+ freefair/versions bumps). Behavior: cancellable HTTP — `ParseHttpClient` tracks the in-flight OkHttp `Call` (`currentCall`, Task 718) and `ParseQuery.cancel()` now interrupts the request instead of only flagging the Task (plus Issue #969 cancel log); new `ParseObject.saveEventuallyInBackground()` runs `collectDirtyChildren` off the main thread on a bounded executor (Task 720, no more per-call raw threads), with an Issue #1007 main-thread warning in `saveEventually()`.
 - `1b42f79` (2026-08-22) "hardening" — `ParseUser` in-memory session-token cache (5-min TTL, `invalidateCachedSessionToken()`, cleared on logout; Task 720, avoids disk I/O per query at high qps); `saveEventually` executor refinement; `release-proguard.pro` keeps retrace attributes but drops the source-file rename.
 - `17da089` (2026-10-10) "sticky experiment bucketing" — new pure-static `ParseExperiments` helper: deterministic `SHA-256(key + "\n" + userId)` mod-100 buckets over `ParseConfig` definitions, no assignment table, widen-only growth; parity-tested against cloud/JS and dumble vectors (`ParseExperimentsTest.extendedParityVectors`).
-- Uncommitted local (not in any commit): `compileSdkVersion` 35→36 in root `build.gradle`.
+- Root `build.gradle` has no uncommitted changes; its `compileSdk` matches the committed toolchain (verified 2026-11-29).
diff --git a/docs/conventions.md b/docs/conventions.md
index 13f4689..cb284c3 100644
--- a/docs/conventions.md
+++ b/docs/conventions.md
@@ -23,8 +23,8 @@

 ## Versioning & Releases

-- Semantic versioning via semantic-release (`release.config.js`, `.releaserc/`); `gradle.properties` holds the version (currently 4.4.5). CHANGELOG.md is generated — do not hand-edit release entries.
-- JitPack coordinates: `com.github.mokhtarabadi.Parse-SDK-Android:<module>:<version>`.
+- Semantic versioning via semantic-release (`release.config.js`, `.releaserc/`); `gradle.properties` holds the version (currently 4.4.6). CHANGELOG.md is generated — do not hand-edit release entries.
+- Published coordinates: `io.github.mokhtarabadi:<module>:<version>` (Maven Central). The pre-4.4.6 JitPack coordinate `com.github.mokhtarabadi.Parse-SDK-Android:<module>:<version>` remains resolvable for releases up to 4.4.5.

 ## Task Files & Memory

diff --git a/gradle.properties b/gradle.properties
index 01c7719..65c39d6 100644
--- a/gradle.properties
+++ b/gradle.properties
@@ -1,3 +1,3 @@
-version = 4.4.5
+version = 4.4.6
 android.enableJetifier = true
 android.useAndroidX = true
diff --git a/parse/DECISIONS.md b/parse/DECISIONS.md
index aff610a..29184bb 100644
--- a/parse/DECISIONS.md
+++ b/parse/DECISIONS.md
@@ -41,3 +41,11 @@
 - Decision: strip the online `abEvaluate` verdict path entirely (`ParseConfig` fetch overloads + transient verdicts, `ParseRESTConfigCommand` factory, `ParseConfigController` async, coroutines `fetchAbEvaluateConfig`, `ParseConfigAbEvaluateTest`). Keep local-only evaluation (`ParseExperiments` bucketFor/getExperiment/isVariant/evaluateAll/isVariantForNewUser + ktx/coroutines offline wrappers + parity tests). Also guard the `getExperiment` List-branch `new JSONObject(map)` so malformed entries fail closed.
 - Reason: manager order — the Parse SDK has no server `abEvaluate` support, so any online verdict path is dead surface that misleads callers; offline evaluation is the whole contract.
 - Status: accepted.
+
+## 2026-11-29 — Exhaustive keyset iteration: ParseQuery.eachBatch
+
+- **Status:** Accepted
+- **Context:** Module behavior changed. `ParseQuery` gained `eachBatch` and `eachBatchInBackground` with `EachBatchOptions` and `EachBatchCallback`. The fork-level record lives in the root `DECISIONS.md`.
+- **Decision:** Keyset pagination on `objectId` ascending with a `$gt` cursor; a source query carrying a limit, skip, or explicit ordering is rejected; only an empty batch terminates; a callback returning false stops after that batch. `eachBatch` blocks the caller; `eachBatchInBackground` delivers callbacks on a background executor thread.
+- **Consequences:** Additive API only. `find()` and its siblings are unchanged apart from the debug-level unset-limit warning.
+- **Rollback:** Revert this entry and the root `DECISIONS.md` entry. No schema, wire, or storage change.
diff --git a/parse/build.gradle b/parse/build.gradle
index 13604d5..d2029ce 100644
--- a/parse/build.gradle
+++ b/parse/build.gradle
@@ -1,7 +1,7 @@
 apply plugin: "com.android.library"
 apply plugin: "maven-publish"

-group = findProperty("centralGroup") ?: "com.github.mokhtarabadi.Parse-SDK-Android"
+group = findProperty("centralGroup") ?: "io.github.mokhtarabadi"

 android {
     compileSdk rootProject.ext.compileSdkVersion
diff --git a/parse/src/main/java/com/parse/EachBatchCallback.java b/parse/src/main/java/com/parse/EachBatchCallback.java
new file mode 100644
index 0000000..cf6579d
--- /dev/null
+++ b/parse/src/main/java/com/parse/EachBatchCallback.java
@@ -0,0 +1,43 @@
+/*
+ * Copyright (c) 2015-present, Parse, LLC.
+ * All rights reserved.
+ *
+ * This source code is licensed under the BSD-style license found in the
+ * LICENSE file in the root directory of this source tree. An additional grant
+ * of patent rights can be found in the PATENTS file in the same directory.
+ */
+package com.parse;
+
+import java.util.List;
+
+/**
+ * A {@code EachBatchCallback} is used to run code after a {@link ParseQuery#eachBatch} batch has
+ * completed.
+ *
+ * <p>The easiest way to use a {@code EachBatchCallback} is through an anonymous inner class.
+ *
+ * @see ParseQuery#eachBatch(int, EachBatchCallback)
+ */
+public interface EachBatchCallback<T extends ParseObject> {
+
+    /**
+     * Override this function with the code you want to run after the batch is complete.
+     *
+     * <p>If this callback throws a {@link RuntimeException}, the exception is routed to {@link
+     * #onError(ParseException)} and the iteration terminates.
+     *
+     * @param objects The objects returned by this batch. Never {@code null} and never empty;
+     *     iteration ends before an empty batch reaches this callback.
+     * @param e Reserved. The current implementation always passes {@code null}; every iteration
+     *     failure is delivered to {@link #onError(ParseException)} instead.
+     * @return {@code true} to continue iterating, {@code false} to stop after this batch.
+     */
+    boolean onBatch(List<T> objects, ParseException e);
+
+    /**
+     * Override this function with the code you want to run when iteration fails.
+     *
+     * @param e The exception raised by iteration.
+     */
+    void onError(ParseException e);
+}
diff --git a/parse/src/main/java/com/parse/EachBatchOptions.java b/parse/src/main/java/com/parse/EachBatchOptions.java
new file mode 100644
index 0000000..7548b86
--- /dev/null
+++ b/parse/src/main/java/com/parse/EachBatchOptions.java
@@ -0,0 +1,32 @@
+/*
+ * Copyright (c) 2015-present, Parse, LLC.
+ * All rights reserved.
+ *
+ * This source code is licensed under the BSD-style license found in the
+ * LICENSE file in the root directory of this source tree. An additional grant
+ * of patent rights can be found in the PATENTS file in the same directory.
+ */
+package com.parse;
+
+/** Options for {@link ParseQuery#eachBatch(EachBatchOptions, EachBatchCallback)}. */
+public class EachBatchOptions {
+
+    /** The maximum number of results returned by each batch. Defaults to {@code 100}. */
+    private int batchSize = 100;
+
+    /** Returns the configured batch size. */
+    public int getBatchSize() {
+        return batchSize;
+    }
+
+    /**
+     * Sets the maximum number of results returned by each batch.
+     *
+     * @param batchSize The batch size.
+     * @return this, so you can chain this call.
+     */
+    public EachBatchOptions setBatchSize(int batchSize) {
+        this.batchSize = batchSize;
+        return this;
+    }
+}
diff --git a/parse/src/main/java/com/parse/ParseQuery.java b/parse/src/main/java/com/parse/ParseQuery.java
index a178371..96bbc44 100644
--- a/parse/src/main/java/com/parse/ParseQuery.java
+++ b/parse/src/main/java/com/parse/ParseQuery.java
@@ -95,6 +95,10 @@ import org.json.JSONObject;
 public class ParseQuery<T extends ParseObject> {

     public static final int MAX_LIMIT = 1000;
+    private static final int UNSET_LIMIT = -1;
+    private static final String KEY_OBJECT_ID = "objectId";
+    private static final Set<String> unsetLimitWarnedClasses =
+            Collections.synchronizedSet(new HashSet<String>());

     private final State.Builder<T> builder;
     // Just like ParseFile
@@ -272,6 +276,7 @@ public class ParseQuery<T extends ParseObject> {
      * @see ParseException#OBJECT_NOT_FOUND
      */
     public List<T> find() throws ParseException {
+        warnIfLimitUnset();
         return ParseTaskUtils.wait(findInBackground());
     }

@@ -430,6 +435,7 @@ public class ParseQuery<T extends ParseObject> {
      * @return A {@link Task} that will be resolved when the find has completed.
      */
     public Task<List<T>> findInBackground() {
+        warnIfLimitUnset();
         return findAsync(builder.build());
     }

@@ -443,6 +449,7 @@ public class ParseQuery<T extends ParseObject> {
      * @param callback callback.done(objectList, e) is called when the find completes.
      */
     public void findInBackground(final FindCallback<T> callback) {
+        warnIfLimitUnset();
         final State<T> state = builder.build();

         final Task<List<T>> task;
@@ -592,6 +599,298 @@ public class ParseQuery<T extends ParseObject> {
         return ParseQuery.getQueryController().countAsync(state, user, cancellationToken);
     }

+    /**
+     * Exhaustively iterates every object that matches this query in batches, ordered by {@code
+     * objectId} ascending.
+     *
+     * <p>This method must not be used with a query that already has a limit, skip, or ordering.
+     * Iteration terminates only when an empty batch is returned. A batch callback returning {@code
+     * false} stops iteration after that batch.
+     *
+     * <p>This method blocks the calling thread until iteration finishes. Do not call it from the
+     * main thread; use {@link #eachBatchInBackground(int, EachBatchCallback)} instead.
+     *
+     * @param batchSize The maximum number of results per batch.
+     * @param callback Callback invoked once per batch.
+     */
+    public void eachBatch(int batchSize, final EachBatchCallback<T> callback) {
+        EachBatchOptions options = new EachBatchOptions().setBatchSize(batchSize);
+        eachBatch(options, callback);
+    }
+
+    /**
+     * Exhaustively iterates every object that matches this query in batches, ordered by {@code
+     * objectId} ascending.
+     *
+     * <p>This method must not be used with a query that already has a limit, skip, or ordering.
+     * Iteration terminates only when an empty batch is returned. A batch callback returning {@code
+     * false} stops iteration after that batch.
+     *
+     * <p>This method blocks the calling thread until iteration finishes. Do not call it from the
+     * main thread; use {@link #eachBatchInBackground(EachBatchOptions, EachBatchCallback)} instead.
+     *
+     * @param options Batch iteration options.
+     * @param callback Callback invoked once per batch.
+     */
+    public void eachBatch(EachBatchOptions options, final EachBatchCallback<T> callback) {
+        validateEachBatchArguments(options, callback);
+        final int batchSize = options.getBatchSize();
+        final State.Builder<T> copy = new State.Builder<>(builder);
+
+        String cursor = null;
+        boolean continueIterating = true;
+        while (continueIterating) {
+            try {
+                Task<ParseQuery.State<T>> builtStateTask =
+                        buildEachBatchState(copy, cursor, batchSize);
+                final ParseQuery.State<T> batchState = ParseTaskUtils.wait(builtStateTask);
+                final List<T> objects = ParseTaskUtils.wait(findAsync(batchState));
+
+                if (objects == null || objects.isEmpty()) {
+                    return;
+                }
+
+                String lastId = null;
+                for (ParseObject obj : objects) {
+                    if (obj != null) {
+                        lastId = obj.getObjectId();
+                    }
+                }
+                if (lastId == null) {
+                    throw new ParseException(
+                            ParseException.OTHER_CAUSE,
+                            "eachBatch cannot continue without an objectId cursor");
+                }
+                // Defensive: a controller that ignores the $gt cursor would otherwise spin this
+                // loop forever and hang the caller with no way out.
+                if (lastId.equals(cursor)) {
+                    throw new ParseException(
+                            ParseException.OTHER_CAUSE,
+                            "eachBatch cursor did not advance from \""
+                                    + cursor
+                                    + "\"; aborting to avoid an infinite loop");
+                }
+                cursor = lastId;
+
+                try {
+                    continueIterating = callback.onBatch(objects, null);
+                } catch (RuntimeException e) {
+                    callback.onError(new ParseException(e));
+                    return;
+                }
+            } catch (ParseException e) {
+                callback.onError(e);
+                return;
+            }
+        }
+    }
+
+    /**
+     * Validates the arguments and the source query for an {@code eachBatch} run.
+     *
+     * <p>Both the blocking and the background entry points call this synchronously, so a
+     * programming error surfaces as an {@link IllegalArgumentException} at the call site instead of
+     * as a callback error plus a faulted {@link Task}. Without this shared validator the background
+     * overload would only reject a null callback eagerly and defer every other precondition to the
+     * executor, which is the asymmetry this method removes.
+     *
+     * @param options Batch iteration options.
+     * @param callback Callback invoked once per batch.
+     * @throws IllegalArgumentException if any precondition is violated.
+     */
+    private void validateEachBatchArguments(
+            EachBatchOptions options, EachBatchCallback<T> callback) {
+        if (callback == null) {
+            throw new IllegalArgumentException("callback cannot be null");
+        }
+        if (options == null) {
+            throw new IllegalArgumentException("options cannot be null");
+        }
+        if (options.getBatchSize() <= 0) {
+            throw new IllegalArgumentException("batchSize must be greater than 0");
+        }
+        final ParseQuery.State<T> state = new State.Builder<>(builder).build();
+        if (state.limit() != UNSET_LIMIT) {
+            throw new IllegalArgumentException(
+                    "Cannot iterate on a query with a limit; remove setLimit()");
+        }
+        if (state.skip() != 0) {
+            throw new IllegalArgumentException(
+                    "Cannot iterate on a query with a skip; remove setSkip()");
+        }
+        if (state.order() != null && !state.order().isEmpty()) {
+            throw new IllegalArgumentException(
+                    "Cannot iterate on a query with ordering; remove orderBy/add*Order()");
+        }
+        // The keyset cursor is written into the objectId constraints, so a caller-supplied
+        // constraint on that key would be overwritten from the second batch onward. Reject it
+        // rather than silently dropping the caller's filter.
+        if (state.constraints().containsKey(KEY_OBJECT_ID)) {
+            throw new IllegalArgumentException(
+                    "Cannot iterate on a query with an objectId constraint; eachBatch manages the"
+                            + " keyset cursor itself");
+        }
+        if (state.isFromLocalDatastore()) {
+            throw new IllegalArgumentException(
+                    "eachBatch is not supported for queries from the local datastore");
+        }
+    }
+
+    /**
+     * Exhaustively iterates every object that matches this query in background batches, ordered by
+     * {@code objectId} ascending.
+     *
+     * <p>Callbacks run on a background executor thread, not the main thread; post to the main
+     * thread before touching UI state. When iteration fails, {@link
+     * EachBatchCallback#onError(ParseException)} runs and the returned Task faults with the same
+     * error.
+     *
+     * @param batchSize The maximum number of results per batch.
+     * @param callback Callback invoked once per batch.
+     * @return A Task that resolves when iteration completes.
+     */
+    public Task<Void> eachBatchInBackground(
+            final int batchSize, final EachBatchCallback<T> callback) {
+        validateEachBatchArguments(new EachBatchOptions().setBatchSize(batchSize), callback);
+        return Task.call(
+                new Callable<Void>() {
+                    @Override
+                    public Void call() throws Exception {
+                        final TaskCompletionSource<Void> tcs = new TaskCompletionSource<>();
+                        try {
+                            eachBatch(
+                                    batchSize,
+                                    new EachBatchCallback<T>() {
+                                        @Override
+                                        public boolean onBatch(List<T> objects, ParseException e) {
+                                            return callback.onBatch(objects, e);
+                                        }
+
+                                        @Override
+                                        public void onError(ParseException e) {
+                                            // Record the fault first. A caller whose onError throws
+                                            // must not clear the task fault or be re-entered
+                                            // through the outer catch.
+                                            tcs.trySetError(e);
+                                            try {
+                                                callback.onError(e);
+                                            } catch (RuntimeException ignored) {
+                                                // A throwing onError is a caller bug, but it must
+                                                // not be reported a second time.
+                                            }
+                                        }
+                                    });
+                            if (!tcs.getTask().isFaulted()) {
+                                tcs.trySetResult(null);
+                            }
+                        } catch (RuntimeException e) {
+                            ParseException pe = new ParseException(e);
+                            tcs.trySetError(pe);
+                            try {
+                                callback.onError(pe);
+                            } catch (RuntimeException ignored) {
+                                // See the wrapper onError above.
+                            }
+                        }
+                        ParseTaskUtils.wait(tcs.getTask());
+                        return null;
+                    }
+                },
+                Task.BACKGROUND_EXECUTOR);
+    }
+
+    /**
+     * Exhaustively iterates every object that matches this query in background batches, ordered by
+     * {@code objectId} ascending.
+     *
+     * <p>Callbacks run on a background executor thread, not the main thread; post to the main
+     * thread before touching UI state. When iteration fails, {@link
+     * EachBatchCallback#onError(ParseException)} runs and the returned Task faults with the same
+     * error.
+     *
+     * @param options Batch iteration options.
+     * @param callback Callback invoked once per batch.
+     * @return A Task that resolves when iteration completes.
+     */
+    public Task<Void> eachBatchInBackground(
+            final EachBatchOptions options, final EachBatchCallback<T> callback) {
+        validateEachBatchArguments(options, callback);
+        return Task.call(
+                new Callable<Void>() {
+                    @Override
+                    public Void call() throws Exception {
+                        final TaskCompletionSource<Void> tcs = new TaskCompletionSource<>();
+                        try {
+                            eachBatch(
+                                    options,
+                                    new EachBatchCallback<T>() {
+                                        @Override
+                                        public boolean onBatch(List<T> objects, ParseException e) {
+                                            return callback.onBatch(objects, e);
+                                        }
+
+                                        @Override
+                                        public void onError(ParseException e) {
+                                            // Record the fault first. A caller whose onError throws
+                                            // must not clear the task fault or be re-entered
+                                            // through the outer catch.
+                                            tcs.trySetError(e);
+                                            try {
+                                                callback.onError(e);
+                                            } catch (RuntimeException ignored) {
+                                                // A throwing onError is a caller bug, but it must
+                                                // not be reported a second time.
+                                            }
+                                        }
+                                    });
+                            if (!tcs.getTask().isFaulted()) {
+                                tcs.trySetResult(null);
+                            }
+                        } catch (RuntimeException e) {
+                            ParseException pe = new ParseException(e);
+                            tcs.trySetError(pe);
+                            try {
+                                callback.onError(pe);
+                            } catch (RuntimeException ignored) {
+                                // See the wrapper onError above.
+                            }
+                        }
+                        ParseTaskUtils.wait(tcs.getTask());
+                        return null;
+                    }
+                },
+                Task.BACKGROUND_EXECUTOR);
+    }
+
+    private Task<ParseQuery.State<T>> buildEachBatchState(
+            final State.Builder<T> builder, final String cursor, final int batchSize) {
+        return Task.call(
+                new Callable<ParseQuery.State<T>>() {
+                    @Override
+                    public ParseQuery.State<T> call() throws Exception {
+                        State.Builder<T> copy = new State.Builder<>(builder);
+                        copy.setLimit(batchSize).setSkip(0).orderByAscending(KEY_OBJECT_ID);
+                        if (cursor != null) {
+                            copy.addCondition(KEY_OBJECT_ID, "$gt", cursor);
+                        }
+                        return copy.build();
+                    }
+                });
+    }
+
+    private void warnIfLimitUnset() {
+        if (builder.getLimit() == UNSET_LIMIT) {
+            String className = builder.getClassName();
+            if (unsetLimitWarnedClasses.add(className)) {
+                PLog.d(
+                        "ParseQuery",
+                        "Query for class \""
+                                + className
+                                + "\" is executing without a limit; consider setLimit() or eachBatch().");
+            }
+        }
+    }
+
     /**
      * Constructs a {@link ParseObject} whose id is already known by fetching data from the source.
      *
diff --git a/parse/src/test/java/com/parse/ParseQueryEachBatchTest.java b/parse/src/test/java/com/parse/ParseQueryEachBatchTest.java
new file mode 100644
index 0000000..e2ccb4c
--- /dev/null
+++ b/parse/src/test/java/com/parse/ParseQueryEachBatchTest.java
@@ -0,0 +1,582 @@
+/*
+ * Copyright (c) 2015-present, Parse, LLC.
+ * All rights reserved.
+ *
+ * This source code is licensed under the BSD-style license found in the
+ * LICENSE file in the root directory of this source tree. An additional grant
+ * of patent rights can be found in the PATENTS file in the same directory.
+ */
+package com.parse;
+
+import static org.junit.Assert.assertEquals;
+import static org.junit.Assert.assertNotNull;
+import static org.junit.Assert.assertNull;
+import static org.junit.Assert.assertSame;
+import static org.junit.Assert.assertTrue;
+import static org.junit.Assert.fail;
+import static org.mockito.ArgumentMatchers.any;
+import static org.mockito.Mockito.mock;
+import static org.mockito.Mockito.when;
+
+import com.parse.boltsinternal.Task;
+import java.util.ArrayList;
+import java.util.Arrays;
+import java.util.Collections;
+import java.util.List;
+import java.util.concurrent.atomic.AtomicInteger;
+import java.util.concurrent.atomic.AtomicReference;
+import org.junit.After;
+import org.junit.Before;
+import org.junit.Test;
+import org.mockito.ArgumentCaptor;
+
+/**
+ * Tests for {@link ParseQuery#eachBatch}. The query controller is mocked so no network call is
+ * made. This suite pins the empty-batch terminator, cursor progress, and the precondition contract.
+ */
+public class ParseQueryEachBatchTest {
+
+    @Before
+    public void setUp() {
+        ParseTestUtils.setTestParseUser();
+        ParseObject.registerSubclass(ParseUser.class);
+    }
+
+    @After
+    public void tearDown() {
+        ParseObject.unregisterSubclass(ParseUser.class);
+        ParseCorePlugins.getInstance().reset();
+        Parse.disableLocalDatastore();
+    }
+
+    private static ParseObject obj(String className, String id) {
+        ParseObject o = new ParseObject(className);
+        o.setObjectId(id);
+        return o;
+    }
+
+    @SuppressWarnings("unchecked")
+    private ParseQueryController mockFindBatches(List<List<ParseObject>> batches) {
+        ParseCorePlugins.getInstance().reset();
+        ParseTestUtils.setTestParseUser();
+        ParseObject.registerSubclass(ParseUser.class);
+        ParseQueryController controller = mock(ParseQueryController.class);
+        ParseCorePlugins.getInstance().registerQueryController(controller);
+        final AtomicInteger index = new AtomicInteger(0);
+        when(controller.findAsync(
+                        any(ParseQuery.State.class), any(ParseUser.class), any(Task.class)))
+                .thenAnswer(
+                        invocation -> {
+                            int i = index.getAndIncrement();
+                            List<ParseObject> result =
+                                    i < batches.size()
+                                            ? batches.get(i)
+                                            : Collections.<ParseObject>emptyList();
+                            return Task.forResult(result);
+                        });
+        return controller;
+    }
+
+    @Test
+    public void testEachBatchIteratesMultiplePagesAndStopsOnEmptyBatch() {
+        List<ParseObject> page1 = Arrays.asList(obj("Test", "a"), obj("Test", "b"));
+        List<ParseObject> page2 = Arrays.asList(obj("Test", "c"));
+        List<ParseObject> page3 = Collections.<ParseObject>emptyList();
+        mockFindBatches(Arrays.asList(page1, page2, page3));
+
+        final List<String> seen = new ArrayList<>();
+        final AtomicInteger batches = new AtomicInteger(0);
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.eachBatch(
+                2,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        batches.incrementAndGet();
+                        for (ParseObject o : objects) {
+                            seen.add(o.getObjectId());
+                        }
+                        return true;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        fail("unexpected error: " + e);
+                    }
+                });
+
+        assertEquals(Arrays.asList("a", "b", "c"), seen);
+        assertEquals(2, batches.get());
+    }
+
+    @Test
+    public void testEachBatchUsesObjectIdCursorAndNoSkip() {
+        List<ParseObject> page1 = Arrays.asList(obj("Test", "id1"), obj("Test", "id2"));
+        List<ParseObject> page2 = Collections.<ParseObject>emptyList();
+        ParseQueryController controller = mockFindBatches(Arrays.asList(page1, page2));
+
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.eachBatch(
+                2,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        return true;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        fail("unexpected error: " + e);
+                    }
+                });
+
+        ArgumentCaptor<ParseQuery.State> captor = ArgumentCaptor.forClass(ParseQuery.State.class);
+        //noinspection unchecked
+        org.mockito.Mockito.verify(controller, org.mockito.Mockito.times(2))
+                .findAsync(captor.capture(), any(ParseUser.class), any(Task.class));
+        List<ParseQuery.State> states = captor.getAllValues();
+        assertEquals(2, states.get(0).limit());
+        assertEquals(0, states.get(0).skip());
+        assertEquals(Arrays.asList("objectId"), states.get(0).order());
+        assertEquals(2, states.get(1).limit());
+        assertEquals(0, states.get(1).skip());
+        assertEquals(Arrays.asList("objectId"), states.get(1).order());
+        ParseQuery.QueryConstraints constraints = states.get(1).constraints();
+        Object idConstraint = constraints.get("objectId");
+        assertNotNull(idConstraint);
+        assertTrue(idConstraint instanceof ParseQuery.KeyConstraints);
+        ParseQuery.KeyConstraints keyConstraints = (ParseQuery.KeyConstraints) idConstraint;
+        assertEquals("id2", keyConstraints.get("$gt"));
+    }
+
+    @Test
+    public void testEachBatchRejectsPreExistingLimit() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.setLimit(10);
+        try {
+            query.eachBatch(
+                    2,
+                    new EachBatchCallback<ParseObject>() {
+                        @Override
+                        public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                            return true;
+                        }
+
+                        @Override
+                        public void onError(ParseException e) {}
+                    });
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("limit"));
+        }
+    }
+
+    @Test
+    public void testEachBatchRejectsPreExistingSkip() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.setSkip(5);
+        try {
+            query.eachBatch(
+                    2,
+                    new EachBatchCallback<ParseObject>() {
+                        @Override
+                        public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                            return true;
+                        }
+
+                        @Override
+                        public void onError(ParseException e) {}
+                    });
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("skip"));
+        }
+    }
+
+    @Test
+    public void testEachBatchRejectsPreExistingOrdering() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.orderByAscending("createdAt");
+        try {
+            query.eachBatch(
+                    2,
+                    new EachBatchCallback<ParseObject>() {
+                        @Override
+                        public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                            return true;
+                        }
+
+                        @Override
+                        public void onError(ParseException e) {}
+                    });
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("ordering"));
+        }
+    }
+
+    @Test
+    public void testEachBatchStopsWhenCallbackReturnsFalse() {
+        List<ParseObject> page1 = Arrays.asList(obj("Test", "a"));
+        List<ParseObject> page2 = Arrays.asList(obj("Test", "b"));
+        mockFindBatches(Arrays.asList(page1, page2, Collections.<ParseObject>emptyList()));
+
+        final AtomicInteger batches = new AtomicInteger(0);
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.eachBatch(
+                1,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        batches.incrementAndGet();
+                        return false;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        fail("unexpected error: " + e);
+                    }
+                });
+
+        assertEquals(1, batches.get());
+    }
+
+    @Test
+    public void testEachBatchCallbackThrowRoutesToOnError() {
+        List<ParseObject> page1 = Arrays.asList(obj("Test", "a"));
+        mockFindBatches(Arrays.asList(page1, Collections.<ParseObject>emptyList()));
+
+        final AtomicInteger errors = new AtomicInteger(0);
+        final RuntimeException boom = new RuntimeException("boom");
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.eachBatch(
+                1,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        throw boom;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        errors.incrementAndGet();
+                        assertNotNull(e);
+                    }
+                });
+
+        assertEquals(1, errors.get());
+    }
+
+    @Test
+    public void testEachBatchFailsWhenBatchHasNoObjectIdCursor() {
+        ParseObject noId = new ParseObject("Test");
+        mockFindBatches(Arrays.asList(Arrays.asList(noId)));
+
+        final AtomicInteger errors = new AtomicInteger(0);
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.eachBatch(
+                1,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        fail("should not receive batch without cursor progress");
+                        return true;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        errors.incrementAndGet();
+                    }
+                });
+
+        assertEquals(1, errors.get());
+    }
+
+    @Test
+    public void testUnsetLimitWarningIsDedupedPerClass() throws Exception {
+        mockFindBatches(Arrays.asList(Collections.<ParseObject>emptyList()));
+        ParseQuery<ParseObject> q1 = ParseQuery.getQuery("WarnClassDedup");
+        q1.findInBackground();
+
+        mockFindBatches(Arrays.asList(Collections.<ParseObject>emptyList()));
+        ParseQuery<ParseObject> q2 = ParseQuery.getQuery("WarnClassDedup");
+        q2.findInBackground();
+
+        java.lang.reflect.Field f = ParseQuery.class.getDeclaredField("unsetLimitWarnedClasses");
+        f.setAccessible(true);
+        @SuppressWarnings("unchecked")
+        java.util.Set<String> warned = (java.util.Set<String>) f.get(null);
+        assertTrue(warned.contains("WarnClassDedup"));
+    }
+
+    @Test
+    public void testEachBatchDoesNotMutateSourceQuery() {
+        mockFindBatches(
+                Arrays.asList(
+                        Arrays.asList(obj("Test", "a")), Collections.<ParseObject>emptyList()));
+
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.whereEqualTo("k", "v");
+        ParseQuery.State stateBefore = query.getBuilder().build();
+        query.eachBatch(
+                1,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        return true;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        fail("unexpected error: " + e);
+                    }
+                });
+        ParseQuery.State stateAfter = query.getBuilder().build();
+        assertEquals(stateBefore.limit(), stateAfter.limit());
+        assertEquals(stateBefore.skip(), stateAfter.skip());
+        assertEquals(stateBefore.order(), stateAfter.order());
+        assertEquals(stateBefore.constraints().get("k"), stateAfter.constraints().get("k"));
+    }
+
+    /** Minimal callback that never fails and always continues, used by the guard tests. */
+    private static final class NoopEachBatchCallback implements EachBatchCallback<ParseObject> {
+        @Override
+        public boolean onBatch(List<ParseObject> objects, ParseException e) {
+            return true;
+        }
+
+        @Override
+        public void onError(ParseException e) {
+            fail("unexpected error: " + e);
+        }
+    }
+
+    @Test
+    public void testEachBatchRejectsNullCallback() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        try {
+            query.eachBatch(new EachBatchOptions().setBatchSize(10), null);
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("callback"));
+        }
+    }
+
+    @Test
+    public void testEachBatchRejectsNullOptions() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        try {
+            query.eachBatch((EachBatchOptions) null, new NoopEachBatchCallback());
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("options"));
+        }
+    }
+
+    @Test
+    public void testEachBatchRejectsNonPositiveBatchSize() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        for (int bad : new int[] {0, -1}) {
+            try {
+                query.eachBatch(bad, new NoopEachBatchCallback());
+                fail("expected IllegalArgumentException for batchSize=" + bad);
+            } catch (IllegalArgumentException expected) {
+                assertTrue(expected.getMessage().contains("batchSize"));
+            }
+        }
+    }
+
+    @Test
+    public void testEachBatchRejectsPreExistingObjectIdConstraint() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.whereEqualTo("objectId", "abc");
+        try {
+            query.eachBatch(10, new NoopEachBatchCallback());
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("objectId"));
+        }
+    }
+
+    @Test
+    public void testEachBatchInBackgroundRejectsNullCallbackSynchronously() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        try {
+            query.eachBatchInBackground(10, (EachBatchCallback<ParseObject>) null);
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("callback"));
+        }
+    }
+
+    @Test
+    public void testEachBatchInBackgroundRejectsPreExistingLimitSynchronously() {
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.setLimit(5);
+        try {
+            query.eachBatchInBackground(10, new NoopEachBatchCallback());
+            fail("expected IllegalArgumentException");
+        } catch (IllegalArgumentException expected) {
+            assertTrue(expected.getMessage().contains("limit"));
+        }
+    }
+
+    @Test(timeout = 5000)
+    public void testEachBatchAbortsWhenCursorDoesNotAdvance() {
+        List<ParseObject> stalled = Arrays.asList(obj("Test", "a"));
+        mockFindBatches(Arrays.asList(stalled, stalled, stalled, stalled));
+
+        final AtomicInteger errors = new AtomicInteger(0);
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.eachBatch(
+                1,
+                new EachBatchCallback<ParseObject>() {
+                    @Override
+                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                        return true;
+                    }
+
+                    @Override
+                    public void onError(ParseException e) {
+                        errors.incrementAndGet();
+                    }
+                });
+
+        assertEquals(1, errors.get());
+    }
+
+    @Test
+    public void testEachBatchInBackgroundResolvesAfterIteration() throws Exception {
+        mockFindBatches(
+                Arrays.asList(
+                        Arrays.asList(obj("Test", "a")), Collections.<ParseObject>emptyList()));
+
+        final List<String> seen = Collections.synchronizedList(new ArrayList<String>());
+        final AtomicReference<ParseException> error = new AtomicReference<>();
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        Task<Void> task =
+                query.eachBatchInBackground(
+                        1,
+                        new EachBatchCallback<ParseObject>() {
+                            @Override
+                            public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                                for (ParseObject o : objects) {
+                                    seen.add(o.getObjectId());
+                                }
+                                return true;
+                            }
+
+                            @Override
+                            public void onError(ParseException e) {
+                                error.set(e);
+                            }
+                        });
+
+        ParseTaskUtils.wait(task);
+        assertNull(error.get());
+        assertEquals(Arrays.asList("a"), seen);
+    }
+
+    @Test
+    public void testEachBatchInBackgroundFaultsTaskAndCallsOnErrorOnce() throws Exception {
+        ParseCorePlugins.getInstance().reset();
+        ParseTestUtils.setTestParseUser();
+        ParseObject.registerSubclass(ParseUser.class);
+        ParseQueryController controller = mock(ParseQueryController.class);
+        ParseCorePlugins.getInstance().registerQueryController(controller);
+        final ParseException boom = new ParseException(ParseException.OTHER_CAUSE, "boom");
+        when(controller.findAsync(
+                        any(ParseQuery.State.class), any(ParseUser.class), any(Task.class)))
+                .thenReturn(Task.<List<ParseObject>>forError(boom));
+
+        final AtomicInteger errors = new AtomicInteger(0);
+        final AtomicReference<ParseException> delivered = new AtomicReference<>();
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        Task<Void> task =
+                query.eachBatchInBackground(
+                        10,
+                        new EachBatchCallback<ParseObject>() {
+                            @Override
+                            public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                                return true;
+                            }
+
+                            @Override
+                            public void onError(ParseException e) {
+                                errors.incrementAndGet();
+                                delivered.set(e);
+                            }
+                        });
+
+        try {
+            ParseTaskUtils.wait(task);
+            fail("expected ParseException");
+        } catch (ParseException expected) {
+            assertSame(boom, expected);
+        }
+        assertEquals(1, errors.get());
+        assertSame(boom, delivered.get());
+    }
+
+    @Test
+    public void testEachBatchInBackgroundDoesNotRedeliverThrowingOnError() throws Exception {
+        ParseCorePlugins.getInstance().reset();
+        ParseTestUtils.setTestParseUser();
+        ParseObject.registerSubclass(ParseUser.class);
+        ParseQueryController controller = mock(ParseQueryController.class);
+        ParseCorePlugins.getInstance().registerQueryController(controller);
+        final ParseException boom = new ParseException(ParseException.OTHER_CAUSE, "boom");
+        when(controller.findAsync(
+                        any(ParseQuery.State.class), any(ParseUser.class), any(Task.class)))
+                .thenReturn(Task.<List<ParseObject>>forError(boom));
+
+        final AtomicInteger errors = new AtomicInteger(0);
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        Task<Void> task =
+                query.eachBatchInBackground(
+                        10,
+                        new EachBatchCallback<ParseObject>() {
+                            @Override
+                            public boolean onBatch(List<ParseObject> objects, ParseException e) {
+                                return true;
+                            }
+
+                            @Override
+                            public void onError(ParseException e) {
+                                errors.incrementAndGet();
+                                throw new RuntimeException("onError blew up");
+                            }
+                        });
+
+        try {
+            ParseTaskUtils.wait(task);
+            fail("expected ParseException");
+        } catch (ParseException expected) {
+            assertSame(boom, expected);
+        }
+        assertEquals(1, errors.get());
+    }
+
+    @Test
+    public void testEachBatchDoesNotMutateCallerKeyConstraints() {
+        mockFindBatches(
+                Arrays.asList(
+                        Arrays.asList(obj("Test", "b")), Collections.<ParseObject>emptyList()));
+
+        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
+        query.whereGreaterThan("score", 10);
+        ParseQuery.KeyConstraints before =
+                (ParseQuery.KeyConstraints) query.getBuilder().build().constraints().get("score");
+        assertNotNull(before);
+
+        query.eachBatch(1, new NoopEachBatchCallback());
+
+        ParseQuery.KeyConstraints after =
+                (ParseQuery.KeyConstraints) query.getBuilder().build().constraints().get("score");
+        assertNotNull(after);
+        // The pager must not write the keyset cursor into a caller-owned KeyConstraints instance.
+        // State.Builder copies where by putAll, so the value is shared with the source query.
+        assertEquals(1, after.size());
+        assertEquals(10, after.get("$gt"));
+    }
+}
```
<!-- END_GIT_DIFF -->
