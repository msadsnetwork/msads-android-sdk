# MS Ads Network Android SDK (0.1.0)

Open-source (Apache-2.0) Android client for MS Ads Network app inventory: **banner**, **interstitial** and **rewarded** ads, plus rewarded server-side verification (S2S callback).

- Docs: https://docs.msadsnetwork.com/publishers/android-sdk.html
- Policy: https://docs.msadsnetwork.com/publishers/app-policy.html (rewarded ads: non-cash, in-app rewards only)
- Support: support@msadsnetwork.com

## Layout

| Path | What |
|---|---|
| `msads-sdk/` | Library module (`com.msads.sdk`), Kotlin, minSdk 21 |
| `msads-sdk-release.aar` | Prebuilt library (in the release zip) |
| `sample/` | Sample app: banner, interstitial, rewarded, debug panel |

## Quick start

```kotlin
MsAds.initialize(context, "msapp_your_app_key_here_000", MsAdsConfig(testMode = true))

banner.adUnitId = "BANNER_UNIT_CODE"; banner.adSize = MSAdsSize.BANNER; banner.loadAd()

val rewarded = MSAdsRewarded(activity).apply {
    adUnitId = "REWARDED_UNIT_CODE"
    listener = object : MSAdsRewardedListener() {
        override fun onUserEarnedReward(amount: Int, type: String) { /* in-app reward only */ }
    }
    loadAd()
}
```

Build: `./gradlew :msads-sdk:assembleRelease :sample:assembleDebug` (JDK 17, Android SDK 34).

The SDK only collects and sends request data. All ad decisions and traffic-quality checks happen on MS Ads servers.

## Install from Maven Central (coming soon)
```kotlin
dependencies { implementation("com.msadsnetwork:msads-sdk:0.1.0") }
```
Until then use the AAR from https://docs.msadsnetwork.com/downloads/msads-sdk-0.1.0.aar. Release process: `MAVEN_CENTRAL.md`.
