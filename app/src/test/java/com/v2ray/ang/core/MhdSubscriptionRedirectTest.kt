package com.v2ray.ang.core

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.IOException

class MhdSubscriptionRedirectTest {

    private val source = "https://subscriptions.example/path/current".toHttpUrl()

    @Test
    fun resolvesRelativeHttpsRedirect() {
        val resolved = resolveHttpsSubscriptionRedirect(source, "../next")
        assertEquals("https://subscriptions.example/next", resolved.toString())
    }

    @Test
    fun allowsHttpsRedirectToAnotherHost() {
        val resolved = resolveHttpsSubscriptionRedirect(source, "https://cdn.example/config")
        assertEquals("https://cdn.example/config", resolved.toString())
    }

    @Test
    fun rejectsHttpsToHttpDowngrade() {
        assertThrows(IOException::class.java) {
            resolveHttpsSubscriptionRedirect(source, "http://subscriptions.example/config")
        }
    }

    @Test
    fun rejectsMissingRedirectLocation() {
        assertThrows(IOException::class.java) {
            resolveHttpsSubscriptionRedirect(source, null)
        }
    }

    @Test
    fun rejectsRedirectWithEmbeddedCredentials() {
        assertThrows(IOException::class.java) {
            resolveHttpsSubscriptionRedirect(source, "https://user:pass@cdn.example/config")
        }
    }
}
