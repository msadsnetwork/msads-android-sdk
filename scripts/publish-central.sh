#!/usr/bin/env bash
# Publish com.msadsnetwork:msads-sdk to Maven Central via the Central Portal (https://central.sonatype.com).
# Needs (env only, never commit): MSADS_SIGNING_KEY, MSADS_SIGNING_PASSWORD, CENTRAL_TOKEN_USER, CENTRAL_TOKEN_PASS.
# Usage: VERSION=0.1.0 scripts/publish-central.sh [--upload]   (without --upload it only builds + checks the bundle)
set -euo pipefail
cd "$(dirname "$0")/.."
: "${VERSION:?set VERSION}"; : "${MSADS_SIGNING_KEY:?}"; : "${MSADS_SIGNING_PASSWORD:?}"
rm -rf msads-sdk/build/repo
./gradlew --no-daemon -q -PmsadsSdkVersion="$VERSION" :msads-sdk:testReleaseUnitTest :msads-sdk:publishReleasePublicationToLocalRepoRepository
D=msads-sdk/build/repo/com/msadsnetwork/msads-sdk/$VERSION
for f in "$D"/*.{aar,pom,jar,module}; do
  [ -f "$f" ] || continue
  [ -f "$f.asc" ] || { echo "missing signature for $f"; exit 1; }
  [ -f "$f.md5" ] || md5sum "$f" | cut -d' ' -f1 > "$f.md5"
  [ -f "$f.sha1" ] || sha1sum "$f" | cut -d' ' -f1 > "$f.sha1"
done
for need in "msads-sdk-$VERSION.aar" "msads-sdk-$VERSION.pom" "msads-sdk-$VERSION-sources.jar" "msads-sdk-$VERSION-javadoc.jar"; do
  [ -f "$D/$need" ] || { echo "missing $need"; exit 1; }
done
BUNDLE=msads-sdk/build/central-bundle-$VERSION.zip
(cd msads-sdk/build/repo && rm -f "../central-bundle-$VERSION.zip" && zip -qr "../central-bundle-$VERSION.zip" "com/msadsnetwork/msads-sdk/$VERSION")
echo "bundle: $BUNDLE"; unzip -l "$BUNDLE" | tail -n +1
if [ "${1:-}" = "--upload" ]; then
  : "${CENTRAL_TOKEN_USER:?}"; : "${CENTRAL_TOKEN_PASS:?}"
  AUTH=$(printf '%s:%s' "$CENTRAL_TOKEN_USER" "$CENTRAL_TOKEN_PASS" | base64 -w0)
  ID=$(curl -sf -H "Authorization: Bearer $AUTH" -F "bundle=@$BUNDLE" \
    "https://central.sonatype.com/api/v1/publisher/upload?name=msads-sdk-$VERSION&publishingType=AUTOMATIC")
  echo "deployment id: $ID"
  for i in $(seq 1 60); do
    S=$(curl -sf -X POST -H "Authorization: Bearer $AUTH" "https://central.sonatype.com/api/v1/publisher/status?id=$ID")
    echo "$S" | python3 -c "import json,sys;d=json.load(sys.stdin);print(d.get('deploymentState'),d.get('errors') or '')"
    echo "$S" | grep -q -E '"deploymentState":"(PUBLISHING|PUBLISHED|FAILED)"' && break; sleep 10
  done
fi
