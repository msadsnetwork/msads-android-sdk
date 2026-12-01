package com.msads.sdk

import org.junit.Assert.assertEquals
import org.junit.Test

/** Vectors produced with the server's PHP formula (SdkSignature::canonical + hash_hmac). */
class SigningTest {
    @Test fun emptyBodyHash() =
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Signing.sha256Hex(""))

    @Test fun canonicalLayout() =
        assertEquals("1\nn\n/sdk/v1/ad\n" + Signing.sha256Hex("{}"), Signing.canonical("1", "n", "/sdk/v1/ad", "{}"))

    @Test fun matchesServerVector() = assertEquals(
        "e295554cf1e291b60cb4250560b1a34d241285411b4ae2549db98489da3ca409",
        Signing.sign("sk_test_session_key", "1764601200", "abcDEF0123456789abcDEF0123456789", "/sdk/v1/ad", "{\"test\":1}"),
    )
}
