package jp.povo.manager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class JwtTest {

    private fun token(payloadJson: String, withoutPadding: Boolean = true): String {
        val enc = if (withoutPadding) {
            Base64.getUrlEncoder().withoutPadding()
        } else {
            Base64.getUrlEncoder()
        }
        val header = enc.encodeToString("""{"alg":"none"}""".toByteArray())
        val payload = enc.encodeToString(payloadJson.toByteArray())
        return "$header.$payload."
    }

    @Test
    fun `reads exp and falls back to expiry_time`() {
        val withExp = token("""{"exp":1893456000,"external_id":"ext-1"}""")
        assertEquals(1893456000L, Jwt.expiresAtEpochSeconds(withExp))
        assertEquals("ext-1", Jwt.externalId(withExp))
        assertFalse(Jwt.isExpired(withExp, nowEpochSeconds = 1893455999L))
        assertTrue(Jwt.isExpired(withExp, nowEpochSeconds = 1893456000L))

        val withExpiryTime = token("""{"expiry_time":1893457000}""")
        assertEquals(1893457000L, Jwt.expiresAtEpochSeconds(withExpiryTime))
        assertFalse(Jwt.isExpired(withExpiryTime, nowEpochSeconds = 1893456000L))

        val withStringExpiryTime = token("""{"expiry_time":"1893458000"}""")
        assertEquals(1893458000L, Jwt.expiresAtEpochSeconds(withStringExpiryTime))
    }

    @Test
    fun `decodes padded base64url payloads`() {
        val padded = token("""{"exp":1893456001,"x":10}""", withoutPadding = false)
        assertTrue(padded.contains('='))
        assertEquals(1893456001L, Jwt.expiresAtEpochSeconds(padded))
    }

    @Test
    fun `malformed token returns null and counts as expired`() {
        assertNull(Jwt.expiresAtEpochSeconds("not-a-jwt"))
        assertNull(Jwt.externalId("not-a-jwt"))
        assertTrue(Jwt.isExpired("not-a-jwt", nowEpochSeconds = 0L))
    }
}
