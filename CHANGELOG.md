# Changelog

## Unreleased (staging, 2026-12-01) — not published
- Extract request signing into `Signing.kt` (pure JVM) so it can be unit tested; `Net` behaviour unchanged.
- JVM unit tests: signing (vector from the server's PHP `SdkSignature::canonical`), ad answer parsing, sizes.
- `maven-publish` config (`com.msadsnetwork:msads-sdk`) publishing to a local `build/repo` only.
- Version comes from `-PmsadsSdkVersion=` (default 0.1.0).

## 0.1.0 (2026-11-22)
- Banner, interstitial, rewarded (+ S2S reward callback), debug panel, ownership challenge, sample app.
