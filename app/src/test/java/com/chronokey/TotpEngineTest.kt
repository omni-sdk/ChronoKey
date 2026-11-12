package com.chronokey

import com.chronokey.domain.TotpEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class TotpEngineTest {

    @Test
    fun rfc6238_sha1_vector() {
        // RFC 6238 附录 B，密钥 "12345678901234567890"，T=59s，8 位
        val secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val code = TotpEngine.generate(secret, 59, 30, 8, "SHA1")
        assertEquals("94287082", code)
    }

    @Test
    fun base32_valid() {
        assertEquals(true, TotpEngine.isValidBase32("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"))
        assertEquals(false, TotpEngine.isValidBase32(""))
    }

    @Test
    fun remaining_seconds() {
        assertEquals(30, TotpEngine.remainingSeconds(30, 60))
        assertEquals(1, TotpEngine.remainingSeconds(30, 59))
    }
}