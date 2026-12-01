package com.msads.sdk

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MSAdsAdTest {
    @Test fun parsesBannerAnswer() {
        val a = MSAdsAd(JSONObject("""{"fill":1,"format":"banner","adm":"<div>ad</div>","w":320,"h":50,"test":1,"ttl":600,"click_url":"https://x.test/c"}"""))
        assertEquals("banner", a.format); assertEquals("<div>ad</div>", a.html)
        assertEquals(320, a.width); assertEquals(50, a.height); assertTrue(a.test)
        assertEquals("https://x.test/c", a.clickUrl); assertFalse(a.expired())
    }

    @Test fun rewardDefaults() {
        val test = MSAdsAd(JSONObject("""{"format":"rewarded","adm":"x","test":1}"""))
        assertEquals(5, test.rewardDurationSec); assertEquals("reward", test.rewardType); assertEquals(1, test.rewardAmount); assertNull(test.rewardToken)
        val live = MSAdsAd(JSONObject("""{"format":"rewarded","adm":"x","reward":{"type":"coins","amount":50,"token":"rt_1"}}"""))
        assertEquals(15, live.rewardDurationSec); assertEquals("coins", live.rewardType); assertEquals(50, live.rewardAmount); assertEquals("rt_1", live.rewardToken)
    }

    @Test fun emptyOrNullStringsBecomeNull() {
        val a = MSAdsAd(JSONObject("""{"format":"banner","adm":"","click_url":"null"}"""))
        assertNull(a.html); assertNull(a.clickUrl)
    }

    @Test fun zeroTtlExpires() {
        val a = MSAdsAd(JSONObject("""{"format":"interstitial","adm":"x","ttl":-1}"""))
        assertTrue(a.expired())
    }
}
