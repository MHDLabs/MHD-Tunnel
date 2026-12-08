package com.v2ray.ang.core

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Resolves the Xray aggregate object from a subscription response that contains
 * several standalone configurations followed by one balancer-based configuration.
 *
 * The selected object is returned without rewriting its routing, DNS, inbound,
 * outbound, or transport settings.
 */
internal object MhdSubscriptionConfigResolver {

    fun resolve(subscription: String): JsonObject {
        val root = JsonParser.parseString(subscription)
        require(root.isJsonArray) { "Subscription root must be a JSON array" }

        val candidates = root.asJsonArray.mapNotNull { element ->
            val config = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val routing = config.get("routing").objectOrNull() ?: return@mapNotNull null
            val balancers = routing.get("balancers").arrayOrNull() ?: return@mapNotNull null
            val observatory = config.get("observatory").objectOrNull() ?: return@mapNotNull null
            if (balancers.size() == 0 || observatory.entrySet().isEmpty()) null else config
        }

        require(candidates.size == 1) {
            "Subscription must contain exactly one Xray aggregate configuration"
        }

        val aggregate = candidates.single().deepCopy()
        validateAggregate(aggregate)
        return aggregate
    }

    private fun validateAggregate(config: JsonObject) {
        val inbounds = config.get("inbounds").arrayOrNull()
            ?: throw IllegalArgumentException("Aggregate configuration has no inbounds array")
        val hasHevSocksInbound = inbounds.any { element ->
            val inbound = element.objectOrNull() ?: return@any false
            val settings = inbound.get("settings").objectOrNull() ?: return@any false
            val protocol = inbound.get("protocol").stringOrNull()
            val listen = inbound.get("listen").stringOrNull()
            val port = inbound.get("port").intOrNull()
            val udp = settings.get("udp").booleanOrNull() == true
            protocol in setOf("mixed", "socks") &&
                listen == "127.0.0.1" &&
                port == HEV_SOCKS_PORT &&
                udp
        }
        require(hasHevSocksInbound) {
            "Aggregate configuration must expose a UDP-enabled loopback SOCKS inbound on port 10808"
        }

        val outbounds = config.get("outbounds").arrayOrNull()
            ?: throw IllegalArgumentException("Aggregate configuration has no outbounds array")
        require(outbounds.size() > 0) { "Aggregate configuration has no outbounds" }

        val outboundTags = outbounds.map { element ->
            val outbound = element.objectOrNull()
                ?: throw IllegalArgumentException("Aggregate outbound must be an object")
            outbound.get("tag").stringOrNull()
                ?: throw IllegalArgumentException("Aggregate outbound is missing its tag")
        }
        require(outboundTags.size == outboundTags.toSet().size) {
            "Aggregate configuration contains duplicate outbound tags"
        }

        val routing = config.get("routing").objectOrNull()
            ?: throw IllegalArgumentException("Aggregate configuration has no routing object")
        val balancers = routing.get("balancers").arrayOrNull()
            ?: throw IllegalArgumentException("Aggregate configuration has no balancers array")
        val balancerTags = mutableSetOf<String>()

        balancers.forEach { element ->
            val balancer = element.objectOrNull()
                ?: throw IllegalArgumentException("Balancer entry must be an object")
            val tag = balancer.get("tag").stringOrNull()
                ?: throw IllegalArgumentException("Balancer is missing its tag")
            require(balancerTags.add(tag)) { "Aggregate configuration contains duplicate balancer tags" }

            val selectors = balancer.get("selector").arrayOrNull()
                ?: throw IllegalArgumentException("Balancer '$tag' has no selector array")
            require(selectors.size() > 0) { "Balancer '$tag' has an empty selector" }
            val selectorValues = selectors.mapNotNull { it.stringOrNull() }
            require(selectorValues.size == selectors.size() && selectorValues.all { selector ->
                selector.isNotBlank() && outboundTags.any { outboundTag ->
                    outboundTag == selector || outboundTag.startsWith(selector)
                }
            }) {
                "Every selector in balancer '$tag' must match at least one outbound"
            }

            if (balancer.has("fallbackTag")) {
                val fallback = balancer.get("fallbackTag").stringOrNull()
                    ?: throw IllegalArgumentException("Balancer '$tag' has an invalid fallbackTag")
                require(fallback in outboundTags) {
                    "Balancer '$tag' fallback does not reference an outbound"
                }
            }
        }

        val rules = if (routing.has("rules")) {
            routing.get("rules").arrayOrNull()
                ?: throw IllegalArgumentException("Routing rules must be an array")
        } else {
            null
        }
        rules?.forEach { element ->
            val rule = element.objectOrNull()
                ?: throw IllegalArgumentException("Routing rule must be an object")

            require(!(rule.has("balancerTag") && rule.has("outboundTag"))) {
                "Routing rule cannot reference both a balancer and an outbound"
            }

            if (rule.has("balancerTag")) {
                val tag = rule.get("balancerTag").stringOrNull()
                    ?: throw IllegalArgumentException("Routing rule has an invalid balancerTag")
                require(tag in balancerTags) {
                    "Routing rule references an unknown balancer"
                }
            }

            if (rule.has("outboundTag")) {
                val tag = rule.get("outboundTag").stringOrNull()
                    ?: throw IllegalArgumentException("Routing rule has an invalid outboundTag")
                require(tag in outboundTags) {
                    "Routing rule references an unknown outbound"
                }
            }
        }

        require(config.get("observatory").objectOrNull() != null) {
            "Aggregate configuration has no observatory object"
        }
    }

    private fun JsonElement?.objectOrNull(): JsonObject? =
        this?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonElement?.arrayOrNull(): JsonArray? =
        this?.takeIf { it.isJsonArray }?.asJsonArray

    private fun JsonElement?.stringOrNull(): String? =
        this?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun JsonElement?.intOrNull(): Int? =
        this?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt

    private fun JsonElement?.booleanOrNull(): Boolean? =
        this?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean

    private const val HEV_SOCKS_PORT = 10808
}
