package com.v2ray.ang.core

import org.junit.jupiter.api.Assertions.assertEquals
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

    private fun validSubscription() = """
        [
          {
            "remarks": "standalone",
            "outbounds": [{"tag": "proxy"}]
          },
          {
            "remarks": "aggregate",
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
