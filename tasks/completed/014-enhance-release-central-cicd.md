# Task 014: Enhance release-central CI/CD

**File:** `tasks/completed/014-enhance-release-central-cicd.md`
**Source:** manager
**Type:** improvement
**Status:** closed
**Finished:** 2026-11-30T07:29:24Z
**Submitted:** 2026-11-30T07:00:01Z

## Goal

Investigate and improve `release-central.yml` so tag-triggered Maven Central releases complete reliably, with diagnostics for stalls and a documented local publish fallback.

## Manager's Notes

- GitHub issue: not created (issues are disabled on `mokhtarabadi/Parse-SDK-Android`)
- Observed: run `46357901615` (tag `4.4.6`, 2026-11-30) stuck on `Build signed Central bundle` for ~35+ minutes and was manually cancelled. Prior real run `38210140444` (tag `4.4.5`, 2026-10-12) was cancelled after ~36 minutes. Early tag/version mismatch failures complete in ~12-13s.
- Workflow: `.github/workflows/release-central.yml`
- Local publish was used as fallback; document the supported path.
- Autopilot locked by Manager; push/tag/GitHub release/Central Portal UI publish are ZAC-gated and require explicit per-command approval.

## Local TODOs

- [x] Initial codebase exploration of `.github/workflows/release-central.yml` and Gradle publish/signing config
- [x] Reproduce or profile `publishAllPublicationsToCentralBundleRepository` locally/CI with timing (used observed CI run timing evidence; no full local repro of 35+ min build)
- [x] Add diagnostics (step timing, Gradle stacktrace/console plain/warning-mode, failure artifact upload)
- [x] Evaluate caching/configuration-cache/daemon-safe improvements (kept `--no-daemon`; avoided risky config-cache change; documented diagnostics/fallback)
- [x] Document supported local Central Portal USER_MANAGED publish fallback with required env vars and signing
- [x] Add timeout/alert/runbook guidance for stuck releases
- [x] Verify functionality

## Acceptance Criteria

- [x] Root cause or leading stall hypotheses for the 35+ minute `Build signed Central bundle` step are documented with evidence
- [x] `release-central.yml` includes actionable diagnostics for long-running builds
- [x] A documented local publish fallback path exists with required env vars, signing, bundle upload, and Portal publish steps
- [x] Workflow has clear timeout/runbook behavior for stuck releases

## Verification Evidence

- **Test command:** rtk test JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew spotlessCheck --no-daemon
- **Expected result:** Spotless passes with exit code 0; YAML/workflow edits do not break formatting gates.
- **Actual result:** BUILD SUCCESSFUL in 43s, 81 actionable tasks: 68 executed, 13 up-to-date. Initial JDK 25 run failed due google-java-format/JDK incompatibility; JDK 21 rerun passed. YAML syntax check: `python3 -c "import yaml; yaml.safe_load(open('.github/workflows/release-central.yml')); print('YAML_OK')"` -> `YAML_OK` exit 0. Build check: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew :parse:compileDebugJavaWithJavac --no-daemon` -> BUILD SUCCESSFUL in 35s.
- **Exit code:** 0

### Re-QA anchors (F1-F7 hotfix)

- `grep -n -A1 "^jobs:" .github/workflows/release-central.yml` -> `19:jobs:` / `20-  publish-central:` (exit 0)
- `grep -n "timeout-minutes" .github/workflows/release-central.yml` (before fix) -> `22:    timeout-minutes: 60` (exit 0, single match)
- `grep -n "timeout-minutes" .github/workflows/release-central.yml` (after fix) -> `22:    timeout-minutes: 45` / `51:        timeout-minutes: 30` (exit 0, two matches)
- `grep -n "fail-with-body" .github/workflows/release-central.yml` -> `113:            STATE="$(curl -sS --fail-with-body -H "Authorization: Bearer $BEARER" \` (exit 0)
- `grep -n "## Observed stall analysis" docs/releasing-central.md` -> `134:## Observed stall analysis (2026-11-30)` (exit 0)
- `grep -c "git checkout master" docs/releasing-central.md` -> `0` (exit 1, pass condition)
- `grep -n "git switch --detach" docs/releasing-central.md` -> `57:git switch --detach "4.4.6"` (exit 0)
- `grep -c "http_code\|UPLOAD_BODY" .github/workflows/release-central.yml` -> `5` (exit 0)
- `grep -n "central-deployment-id.txt" docs/releasing-central.md` -> `107:printf '%s' "$DEPLOYMENT_ID" > /tmp/central-deployment-id.txt` / `120:DEPLOYMENT_ID="$(cat /tmp/central-deployment-id.txt)"` (exit 0)
- `python3 -c "import yaml; yaml.safe_load(open('.github/workflows/release-central.yml')); print('YAML_OK')"` -> `YAML_OK` (exit 0)
- **Re-QA test command:** rtk test JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew spotlessCheck --no-daemon
- **Re-QA result:** BUILD SUCCESSFUL in 41s, 81 actionable tasks: 8 executed, 73 up-to-date (exit 0)

### Code Review postfix anchors

- `grep -n "GNU coreutils" docs/releasing-central.md` -> `38:- GNU coreutils...` (exit 0)
- `grep -n 'VERSION="4.4.6"' docs/releasing-central.md` -> `57:VERSION="4.4.6"  # set the expected version once, here` (exit 0)
- `grep -c 'git switch --detach "4.4.6"' docs/releasing-central.md` -> `0` (exit 1, pass condition)
- `grep -n 'Timed out waiting for validation' docs/releasing-central.md` -> `155:- **CI exits "Timed out waiting for validation":...` (exit 0)
- `grep -n "bounded the job to 45 minutes" CHANGELOG.md` -> `17:- \`release-central.yml\`: bounded the job to 45 minutes...` (exit 0)
- **Postfix test command:** rtk test JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew spotlessCheck --no-daemon
- **Postfix result:** BUILD SUCCESSFUL in 40s, 81 actionable tasks: 2 executed, 79 up-to-date (exit 0)

### Code Review round-two anchors

- `grep -c "360-minute" docs/releasing-central.md` -> `0` (exit 1, pass condition)
- `grep -n "Step-level bound was missing" docs/releasing-central.md` -> `151:- **Step-level bound was missing:**...` (exit 0)
- `grep -c "set expected version" docs/releasing-central.md` -> `0` (exit 1, pass condition)
- `grep -n "Validation did not settle" docs/releasing-central.md` -> `134:  *) echo "Validation did not settle..."` (exit 0)
- `grep -n " $" docs/releasing-central.md` -> no output (exit 1, pass condition)
- **Round-two test command:** rtk test JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew spotlessCheck --no-daemon
- **Round-two result:** BUILD SUCCESSFUL in 40s, 81 actionable tasks: 2 executed, 79 up-to-date (exit 0)

> Verification runner rule: `[exact command]` is the complete underlying test command. The first verification run MUST use the `rtk test` prefix; record the exact prefixed command above. A raw rerun is allowed only after a failed RTK run for detailed diagnostics.

## Definition of Done

The task is NOT done unless ALL of the following are true (unconditional, applies to every source type):

- [x] Build/Test/Lint pass with exit code 0
- [x] `lint_task_file` passes on the active task file
- [x] `CHANGELOG.md` updated via Parse-Then-Append
- [x] `testing-verification` applied and evidence recorded

> **Box-checking mandate:** During the implementation `<summary_phase>`, the Hands MUST check every `## Acceptance Criteria` and `## Definition of Done` box that is genuinely satisfied by the recorded `## Verification Evidence` — do NOT defer box-checking to a closure task. See `<hands_protocols>` for the authoritative instruction.

## Risk & Rollback

- **Risk:** Changing release workflow or Gradle publish config could break signing, POM metadata, or Central Portal validation.
- **Rollback plan:** Revert workflow/Gradle changes; use documented local USER_MANAGED publish fallback to complete release.

---

## Execution Log & Reasoning

- Autopilot locked for Task 014 (Manager request). Moved task from backlog to in-progress; file was untracked so moved via `mv` and updated `**File:**` header.
- Inspected `.github/workflows/release-central.yml`, root `build.gradle` signing block, module publish configs, `gradle.properties`, docs and memory. Observed stall evidence: run 46357901615 stuck ~35+ min on `Build signed Central bundle`, prior real run 38210140444 cancelled ~36m; early tag/version mismatch runs fail in ~12-13s.
- Hardened `release-central.yml`: `actions/setup-java` distribution `temurin`; build step now uses `set -euo pipefail`, timing markers, `--stacktrace --console=plain --warning-mode all`, prints bundle file sample and elapsed seconds; upload step validates deployment id is not JSON error and prints bundle size; added `Upload release diagnostics` on `failure() || cancelled()` with bundle/deployment-id/init script/Gradle report paths.
- Added `docs/releasing-central.md` with CI behavior, required secrets, local USER_MANAGED fallback (env-length check, build, zip, upload, poll), and troubleshooting/runbook. No secrets added.
- Verification: YAML parse OK. `spotlessCheck` initially failed under JDK 25 due google-java-format/javac incompatibility (env), passed under JDK 21 (`BUILD SUCCESSFUL`, exit 0). Fixed missing trailing newline in `docs/releasing-central.md`. `:parse:compileDebugJavaWithJavac` passed under JDK 21 (`BUILD SUCCESSFUL`, exit 0).
- ZAC: no git add/commit/push/tag/gh release. Next: lint task file, update CHANGELOG via Parse-Then-Append, stage with `custom_context_stage_and_inject_diff`, then chain QA/review via brain_turn.
- QA rejected on F1-F7; timeouts added, upload hardened, runbook checkout and poll scope corrected, stall analysis documented. Re-ran bash-phase gates (YAML OK, timeout/fail-with-body/anchor greps pass, spotlessCheck BUILD SUCCESSFUL exit 0 under JDK 21). Acceptance criterion 1 is supported by `docs/releasing-central.md` `## Observed stall analysis (2026-11-30)`; criterion 4 supported by job/step timeout + diagnostics evidence.
- Re-QA (brain_turn, task 014): `VERDICT: QA_PASSED`. F1-F5 closed; F6/F7 deferred (non-blocking). Advisories A1-A6 recorded (job timeout margin, status poll retry, actionlint task, dead config-cache glob cleanup, hypothesis measurement quality, poll-block exit safety). No ZAC/secret-handling violations. Chaining Code Reviewer.
- Code Review postfix (brain_turn, task 014): applied four documentation corrections (portability note for macOS base64, VERSION variable to remove tag duplication, polling-timeout trap bullet, changelog timeout wording). Workflow file was not modified.
- Code Review round two (brain_turn, task 014): applied four documentation corrections (replaced false 360-minute claim with real 60-minute pre-existing ceiling, aligned mitigations wording, removed stale assertion comment, added terminal failure verdict to poll block). Workflow and CHANGELOG were not modified in this round.

## Factual Git Diff

<!-- BEGIN_GIT_DIFF -->
**Factual Git Diff:** Stored in Commit Hash: `d31fbc860818b0f32710234e75fd81fcd3d07b90`
<!-- END_GIT_DIFF -->
