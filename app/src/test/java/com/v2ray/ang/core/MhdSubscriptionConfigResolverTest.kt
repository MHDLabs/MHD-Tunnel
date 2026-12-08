package com.v2ray.ang.core

import org.junit.jupiter.api.Assertions.assertEquals
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class MhdSubscriptionConfigResolverTest {

    @Test
    fun selectsAggregateAndPreservesRoutingSemantics() {
        val resolved = MhdSubscriptionConfigResolver.resolve(validSubscription())

        assertEquals("aggregate", resolved.get("remarks").asString)
        assertEquals("block", resolved.getAsJsonArray("outbounds")[3].asJsonObject.get("tag").asString)
        assertEquals(
            "proxy-2",
            resolved.getAsJsonObject("routing")
                .getAsJsonArray("balancers")[0].asJsonObject
                .get("fallbackTag").asString
        )
        assertEquals(
            "block",
            resolved.getAsJsonObject("routing")
                .getAsJsonArray("rules")[1].asJsonObject
                .get("outboundTag").asString
        )
    }

    @Test
    fun rejectsAggregateWithoutHevSocksInbound() {
        val invalid = validSubscription().replace("\"port\": 10808", "\"port\": 10809")
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(invalid)
        }
    }

    @Test
    fun rejectsBalancerWhenAnySelectorDoesNotMatch() {
        val invalid = validSubscription().replace(
            "\"selector\": [\"proxy\"]",
            "\"selector\": [\"proxy\", \"missing\"]"
        )
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(invalid)
        }
    }

    @Test
    fun rejectsUnknownOutboundReferences() {
        val invalid = validSubscription().replace(
            "\"outboundTag\": \"block\"",
            "\"outboundTag\": \"missing\""
        )
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(invalid)
        }
    }

    @Test
    fun rejectsSubscriptionWithoutAggregate() {
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve("""[{"outbounds":[{"tag":"proxy"}]}]""")
        }
    }

    @Test
    fun rejectsDanglingFallbackTag() {
        val invalid = validSubscription().replace("\"fallbackTag\": \"proxy-2\"", "\"fallbackTag\": \"missing\"")
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(invalid)
        }
    }

    @Test
    fun rejectsUnknownBalancerReferences() {
        val invalid = validSubscription().replace("\"balancerTag\": \"all-proxies\"", "\"balancerTag\": \"missing\"")
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(invalid)
        }
    }

    @Test
    fun rejectsNonStringFallbackTag() {
        val invalid = validSubscription().replace(
            "\"fallbackTag\": \"proxy-2\"",
            "\"fallbackTag\": 12"
        )
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(invalid)
        }
    }

    @Test
    fun rejectsNonArrayRoutingRules() {
        // Mutate the parsed JSON instead of a string replace: the rules value
        // must actually become a non-array object for this test to exercise
        // the resolver's array check (a non-matching string replace is a no-op).
        val root = JsonParser.parseString(validSubscription()).asJsonArray
        val aggregate = root.first {
            it.asJsonObject.get("remarks").asString == "aggregate"
        }.asJsonObject
        aggregate.getAsJsonObject("routing").add("rules", JsonObject())
        assertThrows(IllegalArgumentException::class.java) {
            MhdSubscriptionConfigResolver.resolve(root.toString())
        }
    }

    private fun validSubscription() = """
        [
          {
            "remarks": "standalone",
            "outbounds": [{"tag": "proxy"}]
          },
          {
            "remarks": "aggregate",
            "inbounds": [
              {
                "listen": "127.0.0.1",
                "port": 10808,
                "protocol": "mixed",
                "settings": {"auth": "noauth", "udp": true},
                "tag": "mixed-in"
              }
            ],
            "outbounds": [
              {"tag": "proxy-1"},
              {"tag": "proxy-2"},
              {"tag": "direct"},
              {"tag": "block"}
            ],
            "routing": {
              "balancers": [
                {
                  "tag": "all-proxies",
                  "selector": ["proxy"],
                  "fallbackTag": "proxy-2"
                }
              ],
              "rules": [
                {"type": "field", "balancerTag": "all-proxies", "network": "tcp"},
                {"type": "field", "outboundTag": "block", "network": "udp"}
              ]
            },
            "observatory": {
              "subjectSelector": ["proxy"],
              "probeURL": "https://www.gstatic.com/generate_204",
              "probeInterval": "30s"
            }
          }
        ]
    """.trimIndent()
}
