package ru.bars33.diary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionJarTest {

    @Test
    fun detectsSessionCookieNames() {
        assertTrue(SessionJar("sessionid=abc; other=1").hasSession)
        assertTrue(SessionJar("sessionid_ss=abc").hasSession)
        assertTrue(SessionJar("sessionId=abc").hasSession)
        assertFalse(SessionJar("csrftoken=abc; other=1").hasSession)
        assertFalse(SessionJar("").hasSession)
        assertFalse(SessionJar("sessionid=").hasSession)
    }

    @Test
    fun setCookieMergesAndDeletes() {
        val jar = SessionJar("a=1")
        jar.mergeSetCookies(
            listOf(
                "b=2; Path=/; HttpOnly",
                "a=; Max-Age=0",
                "c=3; Expires=Wed, 21 Oct 2099 07:28:00 GMT"
            )
        )
        assertEquals("b=2; c=3", jar.header)
        assertEquals("2", jar.get("b"))
        assertNull(jar.get("a"))
    }

    @Test
    fun temporaryCookieDoesNotOverridePersistentOne() {
        val jar = SessionJar()
        jar.mergeSetCookies(listOf("sessionid=real; Max-Age=86400; Path=/"))
        jar.mergeSetCookies(listOf("sessionid=temp", "sessionid=temp"))
        assertEquals("real", jar.get("sessionid"))
    }

    @Test
    fun persistentCookieOverridesTemporaryOne() {
        val jar = SessionJar()
        jar.mergeSetCookies(listOf("sessionid=temp"))
        jar.mergeSetCookies(listOf("sessionid=real; Max-Age=86400"))
        assertEquals("real", jar.get("sessionid"))
    }

    @Test
    fun putAllReplacesCookiesFromWebView() {
        val jar = SessionJar("csrftoken=old; sessionid=old")
        jar.putAll("csrftoken=new; sessionid=new; other=1")
        assertEquals("new", jar.get("sessionid"))
        assertEquals("new", jar.get("csrftoken"))
        assertEquals("1", jar.get("other"))
    }

    @Test
    fun expiredCookieIsIgnored() {
        val jar = SessionJar()
        jar.mergeSetCookies(listOf("sessionid=gone; Expires=Wed, 21 Oct 2001 07:28:00 GMT"))
        assertFalse(jar.hasSession)
        assertEquals("", jar.header)
    }

    @Test
    fun expiredCookieWithFutureDateIsKept() {
        val jar = SessionJar()
        jar.mergeSetCookies(listOf("sessionid=ok; Expires=Wed, 21 Oct 2099 07:28:00 GMT"))
        assertTrue(jar.hasSession)
        assertEquals("sessionid=ok", jar.header)
    }

    @Test
    fun parseCookieMapHandlesValuesWithEquals() {
        val map = SessionJar.parseCookieMap("sessionid=a=b=c; x=1")
        assertEquals("a=b=c", map["sessionid"])
        assertEquals("1", map["x"])
    }
}
