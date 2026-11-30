# Task 014: Enhance release-central CI/CD

**File:** `tasks/qa/014-enhance-release-central-cicd.md`
**Source:** manager
**Type:** improvement
**Status:** qa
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
```diff
diff --git a/.github/workflows/release-central.yml b/.github/workflows/release-central.yml
index 7951d34..692c2ff 100644
--- a/.github/workflows/release-central.yml
+++ b/.github/workflows/release-central.yml
@@ -19,7 +19,7 @@ on:
 jobs:
   publish-central:
     name: Publish to Central Portal
-    timeout-minutes: 60
+    timeout-minutes: 45
     runs-on: ubuntu-latest
     steps:
       - name: Fetch Sources
@@ -30,7 +30,7 @@ jobs:
         uses: actions/setup-java@v4
         with:
           java-version: '17'
-          distribution: 'adopt'
+          distribution: 'temurin'
       - name: Setup Gradle Dependencies Cache
         uses: actions/cache@v4
         with:
@@ -48,10 +48,12 @@ jobs:
           echo "tag=$TAG version=$VERSION"
           test "$TAG" = "$VERSION" || { echo "Tag $TAG does not match gradle.properties version $VERSION"; exit 1; }
       - name: Build signed Central bundle
+        timeout-minutes: 30
         env:
           SIGNING_KEY: ${{ secrets.SIGNING_KEY }}
           SIGNING_PASSWORD: ${{ secrets.SIGNING_PASSWORD }}
         run: |
+          set -euo pipefail
           cat > "$RUNNER_TEMP/central-init.gradle" <<'EOF'
           allprojects {
               plugins.withId('maven-publish') {
@@ -68,25 +70,47 @@ jobs:
           EOF
           export CENTRAL_BUNDLE_DIR="$RUNNER_TEMP/central-bundle"
           mkdir -p "$CENTRAL_BUNDLE_DIR"
+          echo "::group::Gradle publishAllPublicationsToCentralBundleRepository"
+          START_TS="$(date +%s)"
           ./gradlew publishAllPublicationsToCentralBundleRepository \
             -I "$RUNNER_TEMP/central-init.gradle" \
-            -PcentralGroup=io.github.mokhtarabadi --no-daemon
+            -PcentralGroup=io.github.mokhtarabadi \
+            --no-daemon \
+            --stacktrace \
+            --console=plain \
+            --warning-mode all
+          END_TS="$(date +%s)"
+          echo "::endgroup::"
+          echo "Central bundle build completed in $((END_TS - START_TS))s"
+          find "$CENTRAL_BUNDLE_DIR" -maxdepth 4 -type f | sort | tail -40
       - name: Zip bundle and upload to Portal
         env:
           CENTRAL_PORTAL_USERNAME: ${{ secrets.CENTRAL_PORTAL_USERNAME }}
           CENTRAL_PORTAL_PASSWORD: ${{ secrets.CENTRAL_PORTAL_PASSWORD }}
         run: |
+          set -euo pipefail
           cd "$RUNNER_TEMP/central-bundle"
           zip -qr "$RUNNER_TEMP/central-bundle.zip" io
+          echo "Bundle zip: $(ls -lh "$RUNNER_TEMP/central-bundle.zip" | awk '{print $5, $9}')"
           BEARER="$(printf '%s:%s' "$CENTRAL_PORTAL_USERNAME" "$CENTRAL_PORTAL_PASSWORD" | base64 -w0)"
-          DEPLOYMENT_ID="$(curl -sS -H "Authorization: Bearer $BEARER" \
+          UPLOAD_BODY="$RUNNER_TEMP/upload-response.txt"
+          HTTP_CODE="$(curl -sS -o "$UPLOAD_BODY" -w '%{http_code}' \
+            -H "Authorization: Bearer $BEARER" \
             -F "bundle=@$RUNNER_TEMP/central-bundle.zip" \
             "https://central.sonatype.com/api/v1/publisher/upload?publishingType=USER_MANAGED")"
-          echo "deploymentId=$DEPLOYMENT_ID"
+          DEPLOYMENT_ID="$(tr -d '\r\n' < "$UPLOAD_BODY")"
+          echo "Portal upload HTTP $HTTP_CODE, deploymentId=$DEPLOYMENT_ID"
+          if [ "$HTTP_CODE" -lt 200 ] || [ "$HTTP_CODE" -ge 300 ]; then
+            echo "Portal upload failed (HTTP $HTTP_CODE): $DEPLOYMENT_ID"
+            exit 1
+          fi
+          case "$DEPLOYMENT_ID" in
+            *error*|*"{"*|"") echo "Portal upload failed: $DEPLOYMENT_ID"; exit 1;;
+          esac
           echo "$DEPLOYMENT_ID" > "$RUNNER_TEMP/deployment-id.txt"
           for i in $(seq 1 20); do
             sleep 30
-            STATE="$(curl -sS -H "Authorization: Bearer $BEARER" \
+            STATE="$(curl -sS --fail-with-body -H "Authorization: Bearer $BEARER" \
               "https://central.sonatype.com/api/v1/publisher/status?id=$DEPLOYMENT_ID" \
               | python3 -c 'import json,sys; print(json.load(sys.stdin).get("deploymentState", "UNKNOWN"))')"
             echo "attempt $i: $STATE"
@@ -101,3 +125,17 @@ jobs:
           done
           echo "Timed out waiting for validation; check the deployment card in the portal."
           exit 1
+      - name: Upload release diagnostics
+        if: failure() || cancelled()
+        uses: actions/upload-artifact@v4
+        with:
+          name: release-central-diagnostics
+          if-no-files-found: ignore
+          retention-days: 7
+          path: |
+            ${{ runner.temp }}/central-bundle
+            ${{ runner.temp }}/deployment-id.txt
+            ${{ runner.temp }}/central-init.gradle
+            **/build/reports/problems/**
+            **/build/reports/configuration-cache/**
+
diff --git a/CHANGELOG.md b/CHANGELOG.md
index 026543f..c9c8f32 100644
--- a/CHANGELOG.md
+++ b/CHANGELOG.md
@@ -12,6 +12,11 @@
 - Core: cancellable `ParseQuery` HTTP, background `saveEventually`, cached session token, sticky `ParseExperiments` bucketing.
 - JitPack: `com.github.mokhtarabadi.Parse-SDK-Android:<module>:4.4.5`.

+### Changed
+
+- `release-central.yml`: bounded the job to 45 minutes and the bundle build to 30 minutes, added stacktrace/plain console/warning-mode diagnostics, build timing, upload HTTP-code validation, `--fail-with-body` status polling, and failure/cancel diagnostics artifact upload; switched setup-java distribution to `temurin`.
+- Added `docs/releasing-central.md` with CI behavior, local USER_MANAGED Central Portal publish fallback, and stuck-run troubleshooting.
+
 # [4.4.0](https://github.com/parse-community/Parse-SDK-Android/compare/4.3.0...4.4.0) (2026-03-11)


diff --git a/docs/releasing-central.md b/docs/releasing-central.md
new file mode 100644
index 0000000..a786dbf
--- /dev/null
+++ b/docs/releasing-central.md
@@ -0,0 +1,159 @@
+# Releasing to Maven Central (Sonatype Portal)
+
+This fork publishes `io.github.mokhtarabadi:Parse-SDK-Android` modules to Maven Central through Sonatype Central Portal with **USER_MANAGED** publishing.
+
+## CI Workflow (preferred)
+
+Workflow: `.github/workflows/release-central.yml`
+
+Triggers:
+- Push a version tag that exactly matches `gradle.properties` `version = ...` (example: `4.4.6`)
+- Manual `workflow_dispatch`
+
+Required GitHub Actions secrets:
+- `CENTRAL_PORTAL_USERNAME` - Central Portal user token username
+- `CENTRAL_PORTAL_PASSWORD` - Central Portal user token password
+- `SIGNING_KEY` - armored GPG private key (`gpg --armor --export-secret-keys KEYID`)
+- `SIGNING_PASSWORD` - passphrase for the signing key
+
+The GPG public key must be published to a keyserver (for example `keyserver.ubuntu.com`).
+
+CI behavior:
+- Validates tag matches `gradle.properties`.
+- Builds signed Central bundle with `publishAllPublicationsToCentralBundleRepository`.
+- Zips and uploads bundle to Central Portal with `publishingType=USER_MANAGED`.
+- Polls deployment status; on `VALIDATED`/`PUBLISHED` it exits success and prints that Portal publish is still manual.
+- On failure/cancel, uploads `release-central-diagnostics` artifact (bundle dir, deployment id, init script, Gradle problem/config-cache reports when present).
+
+After CI reports `VALIDATED`, manually press **Publish** on the Central Portal deployment card.
+
+## Local Fallback (USER_MANAGED)
+
+Use when CI is stalled/unavailable. Do not paste secrets into chat or commit them.
+
+### Prerequisites
+
+- JDK 17
+- `zip`, `curl`, `python3`
+- GNU coreutils, or macOS: the bearer token uses `base64 -w0`, which is GNU-only. On macOS drop the `-w0` flag, because BSD `base64` does not wrap stdin output.
+- Env vars set in your shell: `SIGNING_KEY`, `SIGNING_PASSWORD`, `CENTRAL_PORTAL_USERNAME`, `CENTRAL_PORTAL_PASSWORD`
+- Clean working tree on the release commit/tag
+
+Verify env presence only (lengths, no values):
+
+```bash
+python3 - <<'PY'
+import os
+for k in ["CENTRAL_PORTAL_USERNAME","CENTRAL_PORTAL_PASSWORD","SIGNING_KEY","SIGNING_PASSWORD"]:
+    v=os.environ.get(k,"")
+    print(f"{k}: {'set' if v else 'MISSING'} len={len(v)}")
+PY
+```
+
+### Build signed bundle
+
+```bash
+cd /path/to/Parse-SDK-Android
+VERSION="4.4.6"  # set the expected version once, here
+git fetch --tags origin
+git switch --detach "$VERSION"
+test "$(grep '^version = ' gradle.properties | cut -d' ' -f3)" = "$VERSION"  # set expected version
+
+export CENTRAL_BUNDLE_DIR="$(mktemp -d /tmp/central-bundle-XXXXXX)"
+cat > /tmp/central-init.gradle <<'EOF'
+allprojects {
+    plugins.withId('maven-publish') {
+        publishing {
+            repositories {
+                maven {
+                    name = 'centralBundle'
+                    url = uri(System.getenv('CENTRAL_BUNDLE_DIR'))
+                }
+            }
+        }
+    }
+}
+EOF
+
+./gradlew publishAllPublicationsToCentralBundleRepository \
+  -I /tmp/central-init.gradle \
+  -PcentralGroup=io.github.mokhtarabadi \
+  --no-daemon \
+  --stacktrace \
+  --console=plain \
+  --warning-mode all
+```
+
+### Zip and upload
+
+```bash
+cd "$CENTRAL_BUNDLE_DIR"
+zip -qr /tmp/central-bundle.zip io
+
+BEARER="$(printf '%s:%s' "$CENTRAL_PORTAL_USERNAME" "$CENTRAL_PORTAL_PASSWORD" | base64 -w0)"
+DEPLOYMENT_ID="$(curl -sS -H "Authorization: Bearer $BEARER" \
+  -F "bundle=@/tmp/central-bundle.zip" \
+  "https://central.sonatype.com/api/v1/publisher/upload?publishingType=USER_MANAGED")"
+echo "deploymentId=$DEPLOYMENT_ID"
+
+case "$DEPLOYMENT_ID" in
+  *error*|*"{"*|"") echo "Upload failed: $DEPLOYMENT_ID"; exit 1;;
+esac
+printf '%s' "$DEPLOYMENT_ID" > /tmp/central-deployment-id.txt
+```
+
+If upload returns `Invalid token`, regenerate a Central Portal user token and use that token's username/password.
+
+Run the three blocks in one shell, or run this block standalone — it re-derives the bearer token and reads the deployment id from disk.
+
+### Poll status
+
+```bash
+# Re-derive both values so this block also runs in a fresh shell.
+BEARER="$(printf '%s:%s' "$CENTRAL_PORTAL_USERNAME" "$CENTRAL_PORTAL_PASSWORD" | base64 -w0)"
+DEPLOYMENT_ID="$(cat /tmp/central-deployment-id.txt)"
+test -n "$DEPLOYMENT_ID" || { echo "deployment id missing - rerun the upload block"; exit 1; }
+
+for i in $(seq 1 20); do
+  sleep 30
+  STATE="$(curl -sS -H "Authorization: Bearer $BEARER" \
+    "https://central.sonatype.com/api/v1/publisher/status?id=$DEPLOYMENT_ID" \
+    | python3 -c 'import json,sys; print(json.load(sys.stdin).get("deploymentState","UNKNOWN"))')"
+  echo "attempt $i: $STATE"
+  if [ "$STATE" = "VALIDATED" ] || [ "$STATE" = "PUBLISHED" ]; then
+    echo "Bundle accepted ($STATE). Press Publish on the Central deployment card."
+    break
+  fi
+  if [ "$STATE" = "FAILED" ]; then
+    echo "Validation FAILED - check Central deployment card."
+    break
+  fi
+done
+```
+
+After `VALIDATED`, manually press **Publish** in Sonatype Central.
+
+## Observed stall analysis (2026-11-30)
+
+Two tag-triggered runs stalled on `Build signed Central bundle`:
+
+- Run `46357901615` (tag `4.4.6`, 2026-11-30): no actionable progress observed for ~35 minutes; manually cancelled.
+- Run `38210140444` (tag `4.4.5`, 2026-10-12): cancelled after ~36 minutes. Earlier tag/version mismatch failures completed in ~12-13s, so the stall is in the publish/signing/build path, not tag validation.
+
+Leading hypotheses (not yet root-caused with a full CI profile):
+
+- **Cold multi-module publish cost:** `publishAllPublicationsToCentralBundleRepository` signs and publishes all modules from a clean runner; this can be long without warm caches.
+- **Low observability:** before this task the workflow lacked step timing, plain console output, and failure/cancel diagnostics artifacts, making stalls hard to distinguish from slow progress.
+- **No bounded timeout:** before this task the job used GitHub's default 360-minute ceiling, so stalled runs consumed runners until manually cancelled.
+- **External/service sensitivity:** signing, dependency resolution, or repository publishing may wait on network/service conditions; diagnostics and artifact upload reduce blind spots but do not eliminate external dependency risk.
+
+Mitigations applied: job timeout 45m, build-step timeout 30m, `--stacktrace --console=plain --warning-mode all`, build timing/elapsed output, upload HTTP/body validation, `--fail-with-body` on status polling, and failure/cancel diagnostics artifact upload. Use the local USER_MANAGED fallback when CI stalls.
+
+## Troubleshooting
+
+- **Stuck CI build (>35 min):** check Actions live log. If no progress, cancel and use local fallback. Download `release-central-diagnostics` artifact from failed/cancelled run.
+- **CI exits "Timed out waiting for validation":** the upload already succeeded. Do not re-upload, because that creates a second deployment card. Open the Central Portal deployment card, wait for validation, and press Publish when VALIDATED.
+- **Tag/version mismatch:** tag name must equal `gradle.properties` version.
+- **Invalid token:** regenerate Central Portal user token; re-export username/password; retry upload.
+- **FAILED validation:** inspect Central Portal deployment card for POM/signature/metadata errors.
+- **Do not rerun blindly on bad tag:** fix tag/commit first, then rerun.
```
<!-- END_GIT_DIFF -->
