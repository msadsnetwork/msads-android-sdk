#!/usr/bin/env bash
# One-time: create the MS Ads Maven Central signing key and publish its PUBLIC half to keys.openpgp.org.
# Keep the private key + passphrase in a password manager / CI secret, never in the repo.
set -euo pipefail
: "${MSADS_SIGNING_PASSWORD:?set a passphrase in env}"
gpg --batch --pinentry-mode loopback --passphrase "$MSADS_SIGNING_PASSWORD" \
    --quick-gen-key "MS Ads Network (Maven Central signing) <partner@msadsnetwork.com>" ed25519 sign 3y
FPR=$(gpg --list-secret-keys --with-colons partner@msadsnetwork.com | awk -F: '/^fpr/{print $10; exit}')
echo "fingerprint: $FPR"
gpg --keyserver hkps://keys.openpgp.org --send-keys "$FPR"   # then click the verification mail sent to partner@
echo "Export for CI: gpg --armor --pinentry-mode loopback --export-secret-keys $FPR  -> secret MSADS_SIGNING_KEY"
