# Releasing to Maven Central (Sonatype Portal)

This fork publishes `io.github.mokhtarabadi:Parse-SDK-Android` modules to Maven Central through Sonatype Central Portal with **USER_MANAGED** publishing.

## CI Workflow (preferred)

Workflow: `.github/workflows/release-central.yml`

Triggers:
- Push a version tag that exactly matches `gradle.properties` `version = ...` (example: `4.4.6`)
- Manual `workflow_dispatch`

Required GitHub Actions secrets:
- `CENTRAL_PORTAL_USERNAME` - Central Portal user token username
- `CENTRAL_PORTAL_PASSWORD` - Central Portal user token password
- `SIGNING_KEY` - armored GPG private key (`gpg --armor --export-secret-keys KEYID`)
- `SIGNING_PASSWORD` - passphrase for the signing key

The GPG public key must be published to a keyserver (for example `keyserver.ubuntu.com`).

CI behavior:
- Validates tag matches `gradle.properties`.
- Builds signed Central bundle with `publishAllPublicationsToCentralBundleRepository`.
- Zips and uploads bundle to Central Portal with `publishingType=USER_MANAGED`.
- Polls deployment status; on `VALIDATED`/`PUBLISHED` it exits success and prints that Portal publish is still manual.
- On failure/cancel, uploads `release-central-diagnostics` artifact (bundle dir, deployment id, init script, Gradle problem/config-cache reports when present).

After CI reports `VALIDATED`, manually press **Publish** on the Central Portal deployment card.

## Local Fallback (USER_MANAGED)

Use when CI is stalled/unavailable. Do not paste secrets into chat or commit them.

### Prerequisites

- JDK 17
- `zip`, `curl`, `python3`
- GNU coreutils, or macOS: the bearer token uses `base64 -w0`, which is GNU-only. On macOS drop the `-w0` flag, because BSD `base64` does not wrap stdin output.
- Env vars set in your shell: `SIGNING_KEY`, `SIGNING_PASSWORD`, `CENTRAL_PORTAL_USERNAME`, `CENTRAL_PORTAL_PASSWORD`
- Clean working tree on the release commit/tag

Verify env presence only (lengths, no values):

```bash
python3 - <<'PY'
import os
for k in ["CENTRAL_PORTAL_USERNAME","CENTRAL_PORTAL_PASSWORD","SIGNING_KEY","SIGNING_PASSWORD"]:
    v=os.environ.get(k,"")
    print(f"{k}: {'set' if v else 'MISSING'} len={len(v)}")
PY
```

### Build signed bundle

```bash
cd /path/to/Parse-SDK-Android
VERSION="4.4.6"  # set the expected version once, here
git fetch --tags origin
git switch --detach "$VERSION"
test "$(grep '^version = ' gradle.properties | cut -d' ' -f3)" = "$VERSION"

export CENTRAL_BUNDLE_DIR="$(mktemp -d /tmp/central-bundle-XXXXXX)"
cat > /tmp/central-init.gradle <<'EOF'
allprojects {
    plugins.withId('maven-publish') {
        publishing {
            repositories {
                maven {
                    name = 'centralBundle'
                    url = uri(System.getenv('CENTRAL_BUNDLE_DIR'))
                }
            }
        }
    }
}
EOF

./gradlew publishAllPublicationsToCentralBundleRepository \
  -I /tmp/central-init.gradle \
  -PcentralGroup=io.github.mokhtarabadi \
  --no-daemon \
  --stacktrace \
  --console=plain \
  --warning-mode all
```

### Zip and upload

```bash
cd "$CENTRAL_BUNDLE_DIR"
zip -qr /tmp/central-bundle.zip io

BEARER="$(printf '%s:%s' "$CENTRAL_PORTAL_USERNAME" "$CENTRAL_PORTAL_PASSWORD" | base64 -w0)"
DEPLOYMENT_ID="$(curl -sS -H "Authorization: Bearer $BEARER" \
  -F "bundle=@/tmp/central-bundle.zip" \
  "https://central.sonatype.com/api/v1/publisher/upload?publishingType=USER_MANAGED")"
echo "deploymentId=$DEPLOYMENT_ID"

case "$DEPLOYMENT_ID" in
  *error*|*"{"*|"") echo "Upload failed: $DEPLOYMENT_ID"; exit 1;;
esac
printf '%s' "$DEPLOYMENT_ID" > /tmp/central-deployment-id.txt
```

If upload returns `Invalid token`, regenerate a Central Portal user token and use that token's username/password.

Run the three blocks in one shell, or run this block standalone — it re-derives the bearer token and reads the deployment id from disk.

### Poll status

```bash
# Re-derive both values so this block also runs in a fresh shell.
BEARER="$(printf '%s:%s' "$CENTRAL_PORTAL_USERNAME" "$CENTRAL_PORTAL_PASSWORD" | base64 -w0)"
DEPLOYMENT_ID="$(cat /tmp/central-deployment-id.txt)"
test -n "$DEPLOYMENT_ID" || { echo "deployment id missing - rerun the upload block"; exit 1; }

STATE="UNKNOWN"
for i in $(seq 1 20); do
  sleep 30
  STATUS_BODY="$(mktemp /tmp/central-status-XXXXXX.json)"
  HTTP_CODE="$(curl -sS -o "$STATUS_BODY" -w '%{http_code}' \
    -H "Authorization: Bearer $BEARER" \
    "https://central.sonatype.com/api/v1/publisher/status?id=$DEPLOYMENT_ID")"
  if [ "$HTTP_CODE" -lt 200 ] || [ "$HTTP_CODE" -ge 300 ]; then
    echo "attempt $i: status HTTP $HTTP_CODE (transient), retrying"
    rm -f "$STATUS_BODY"
    continue
  fi
  STATE="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get("deploymentState","UNKNOWN"))' "$STATUS_BODY" 2>/dev/null || echo UNKNOWN)"
  rm -f "$STATUS_BODY"
  echo "attempt $i: $STATE"
  if [ "$STATE" = "VALIDATED" ] || [ "$STATE" = "PUBLISHED" ]; then
    echo "Bundle accepted ($STATE). Press Publish on the Central deployment card."
    break
  fi
  if [ "$STATE" = "FAILED" ]; then
    echo "Validation FAILED - check Central deployment card."
    break
  fi
done
case "$STATE" in
  VALIDATED|PUBLISHED) ;;
  *) echo "Validation did not settle (last state: $STATE) - check the Central deployment card."; exit 1;;
esac
```

After `VALIDATED`, manually press **Publish** in Sonatype Central.

## Observed stall analysis (2026-11-30)

Two tag-triggered runs stalled on `Build signed Central bundle`:

- Run `46357901615` (tag `4.4.6`, 2026-11-30): no actionable progress observed for ~35 minutes; manually cancelled.
- Run `38210140444` (tag `4.4.5`, 2026-10-12): cancelled after ~36 minutes. Earlier tag/version mismatch failures completed in ~12-13s, so the stall is in the publish/signing/build path, not tag validation.

Leading hypotheses (not yet root-caused with a full CI profile):

- **Cold multi-module publish cost:** `publishAllPublicationsToCentralBundleRepository` signs and publishes all modules from a clean runner; this can be long without warm caches.
- **Low observability:** before this task the workflow lacked step timing, plain console output, and failure/cancel diagnostics artifacts, making stalls hard to distinguish from slow progress.
- **Step-level bound was missing:** the job already carried a 60-minute ceiling, so a stalled run could burn an hour of runner time but never six. What was absent was a ceiling on the Gradle publish step itself; this task tightened the job to 45 minutes and gave the publish step a 30-minute limit.
- **External/service sensitivity:** signing, dependency resolution, or repository publishing may wait on network/service conditions; diagnostics and artifact upload reduce blind spots but do not eliminate external dependency risk.

Mitigations applied: job timeout tightened to 45m, build-step timeout 30m, `--stacktrace --console=plain --warning-mode all`, build timing/elapsed output, upload HTTP/body validation, `--fail-with-body` on status polling, and failure/cancel diagnostics artifact upload. Use the local USER_MANAGED fallback when CI stalls.

## Troubleshooting

- **Stuck CI build (>35 min):** check Actions live log. If no progress, cancel and use local fallback. Download `release-central-diagnostics` artifact from failed/cancelled run.
- **CI exits "Timed out waiting for validation":** the upload already succeeded. Do not re-upload, because that creates a second deployment card. Open the Central Portal deployment card, wait for validation, and press Publish when VALIDATED.
- **Tag/version mismatch:** tag name must equal `gradle.properties` version.
- **Invalid token:** regenerate Central Portal user token; re-export username/password; retry upload.
- **FAILED validation:** inspect Central Portal deployment card for POM/signature/metadata errors.
- **Do not rerun blindly on bad tag:** fix tag/commit first, then rerun.
