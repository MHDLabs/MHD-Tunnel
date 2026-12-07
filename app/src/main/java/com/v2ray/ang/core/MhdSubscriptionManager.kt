package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.util.LogUtil
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Owns the single built-in profile used by MHD Tunnel.
 *
 * The subscription endpoint is supplied at build time. The validated aggregate
 * configuration is cached in MMKV so a temporary network failure does not
 * prevent a previously configured installation from starting.
 */
object MhdSubscriptionManager {
    const val PROFILE_GUID = "mhd-tunnel-primary"
    private const val MAX_SUBSCRIPTION_BYTES = 4 * 1024 * 1024
    private const val MAX_REDIRECTS = 5

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun hasCachedProfile(): Boolean {
        val raw = MmkvManager.decodeServerRaw(PROFILE_GUID) ?: return false
        if (raw.isBlank()) return false
        return runCatching { MhdSubscriptionConfigResolver.resolve(raw) }.isSuccess &&
            MmkvManager.decodeServerConfig(PROFILE_GUID) != null
    }

    /**
     * Recreates the built-in profile index from a valid cached aggregate, if present.
     * Safe to call after MMKV initialization and before the ViewModel loads profiles.
     */
    fun restoreCachedProfile(): Boolean {
        val raw = MmkvManager.decodeServerRaw(PROFILE_GUID) ?: return false
        if (raw.isBlank()) return false
        return try {
            MhdSubscriptionConfigResolver.resolve(raw)
            ensureProfile()
            MmkvManager.setSelectServer(PROFILE_GUID)
            true
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "MHD cached subscription is invalid (${e.javaClass.simpleName})")
            false
        }
    }

    /**
     * Downloads, validates, and replaces the cached aggregate configuration.
     * Network work must be called from a background dispatcher.
     */
    fun refreshSubscription(): Boolean {
        val url = BuildConfig.MHD_SUBSCRIPTION_URL.trim()
        if (url.isEmpty()) return false
        if (!url.startsWith("https://", ignoreCase = true)) {
            LogUtil.e(AppConfig.TAG, "MHD subscription endpoint must use HTTPS")
            return false
        }

        return try {
            var currentUrl = url
            for (redirectCount in 0..MAX_REDIRECTS) {
                val request = Request.Builder()
                    .url(currentUrl)
                    .header("Cache-Control", "no-cache")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.isRedirect) {
                        if (redirectCount == MAX_REDIRECTS) {
                            throw IOException("Subscription exceeded the redirect limit")
                        }
                        currentUrl = resolveHttpsSubscriptionRedirect(
                            response.request.url,
                            response.header("Location")
                        ).toString()
                    } else {
                        if (!response.isSuccessful) {
                            LogUtil.e(AppConfig.TAG, "MHD subscription request failed (HTTP ${response.code})")
                            return false
                        }

                        val body = response.body ?: throw IOException("Subscription response body is empty")
                        if (body.contentLength() > MAX_SUBSCRIPTION_BYTES) {
                            throw IOException("Subscription response exceeds the size limit")
                        }

                        val downloaded = readLimited(body.byteStream())
                        val aggregate = MhdSubscriptionConfigResolver.resolve(downloaded)
                        val rawConfig = aggregate.toString()

                        ensureProfile()
                        MmkvManager.encodeServerRaw(PROFILE_GUID, rawConfig)
                        check(MmkvManager.decodeServerRaw(PROFILE_GUID) == rawConfig) {
                            "Failed to persist the validated subscription configuration"
                        }
                        MmkvManager.setSelectServer(PROFILE_GUID)
                        return true
                    }
                }
            }
            false
        } catch (e: Exception) {
            // Do not log the request URL or exception message: the endpoint can contain a token.
            LogUtil.e(AppConfig.TAG, "MHD subscription refresh failed (${e.javaClass.simpleName})")
            false
        }
    }

    private fun ensureProfile() {
        val profile = ProfileItem.create(EConfigType.CUSTOM).apply {
            subscriptionId = AppConfig.DEFAULT_SUBSCRIPTION_ID
            remarks = "MHD Tunnel"
        }
        MmkvManager.encodeServerConfig(PROFILE_GUID, profile)
    }

    private fun readLimited(input: java.io.InputStream): String {
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_SUBSCRIPTION_BYTES) {
                    throw IOException("Subscription response exceeds the size limit")
                }
                output.write(buffer, 0, count)
            }
            return output.toString(Charsets.UTF_8.name())
        }
    }
}


/** Resolve one redirect hop without ever allowing a downgrade from HTTPS. */
internal fun resolveHttpsSubscriptionRedirect(currentUrl: HttpUrl, location: String?): HttpUrl {
    if (!currentUrl.isHttps) {
        throw IOException("Subscription redirects must remain on HTTPS")
    }
    val targetUrl = location?.let { currentUrl.resolve(it) }
        ?: throw IOException("Subscription redirect has no valid Location")
    if (!targetUrl.isHttps) {
        throw IOException("Subscription redirects must remain on HTTPS")
    }
    if (targetUrl.username.isNotEmpty() || targetUrl.password.isNotEmpty()) {
        throw IOException("Subscription redirects must not include URL credentials")
    }
    return targetUrl
}
