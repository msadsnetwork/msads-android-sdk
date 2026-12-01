# Publishing com.msadsnetwork:msads-sdk to Maven Central

Status (2026-12-01): build, POM metadata, sources + javadoc jars, GPG signing and the bundle script are ready and were
dry-run tested with a throwaway key. Nothing has been uploaded. Blocked on the one-time setup below.

## One-time setup (owner)
1. **Central Portal account:** sign up at https://central.sonatype.com (use partner@msadsnetwork.com).
2. **Namespace `com.msadsnetwork`:** Portal → Namespaces → Add `com.msadsnetwork`. The Portal shows a verification key.
   Add a DNS **TXT** record on `msadsnetwork.com` (host `@`) with that key, then click Verify. The TXT can be removed after.
   (Alternative needing no DNS: namespace `io.github.msadsnetwork`, auto-verified via GitHub login — changes the groupId.)
3. **User token:** Portal → Account → Generate User Token → gives `CENTRAL_TOKEN_USER` / `CENTRAL_TOKEN_PASS`.
4. **Signing key:** `MSADS_SIGNING_PASSWORD=... scripts/gen-signing-key.sh` (ed25519, uploads only the public key to
   keys.openpgp.org; confirm the verification mail on partner@).

## Release
```
VERSION=0.1.0 MSADS_SIGNING_KEY="$(gpg --armor --export-secret-keys <FPR>)" MSADS_SIGNING_PASSWORD=... \
CENTRAL_TOKEN_USER=... CENTRAL_TOKEN_PASS=... scripts/publish-central.sh --upload
```
Then tag `v0.1.0` on GitHub. Consumers: `implementation("com.msadsnetwork:msads-sdk:0.1.0")` from `mavenCentral()`.
