package echo.music.iad1tya.playback

import com.music.innertube.models.IpVersion
import echo.music.iad1tya.network.CachingDns
import java.net.InetAddress
import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimizationPoliciesTest {
  @Test
  fun offloadEnabledWhenUserPrefersAndNoActivePcmConsumer() {
    assertTrue(
      AudioOffloadPolicy.shouldEnableOffload(
        offloadPreference = true,
        crossfadeEnabled = false,
        automixActive = false,
        glyphVisualizerActive = false,
      ),
    )
  }

  @Test
  fun offloadDisabledWhenGlyphVisualizerOrCrossfadeOrAutomixActive() {
    assertFalse(
      AudioOffloadPolicy.shouldEnableOffload(
        offloadPreference = true,
        crossfadeEnabled = true,
      ),
    )
    assertFalse(
      AudioOffloadPolicy.shouldEnableOffload(
        offloadPreference = true,
        crossfadeEnabled = false,
        automixActive = true,
      ),
    )
    assertFalse(
      AudioOffloadPolicy.shouldEnableOffload(
        offloadPreference = true,
        crossfadeEnabled = false,
        glyphVisualizerActive = true,
      ),
    )
    assertFalse(
      AudioOffloadPolicy.shouldEnableOffload(
        offloadPreference = false,
        crossfadeEnabled = false,
      ),
    )
  }

  @Test
  fun cachingDnsCachesWithinTtlAndRefreshesAfterExpiry() {
    var lookups = 0
    var now = 1_000L
    val v4 = InetAddress.getByAddress("example.com", byteArrayOf(127, 0, 0, 1))
    val v6 =
      InetAddress.getByAddress(
        "example.com",
        byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1),
      )
    var currentIpVersion = IpVersion.AUTO

    val dns =
      CachingDns(
        delegate =
          Dns {
            lookups++
            listOf(v4, v6)
          },
        ttlMs = 10_000L,
        ipVersionProvider = { currentIpVersion },
        nowMs = { now },
      )

    assertEquals(listOf(v4, v6), dns.lookup("example.com"))
    assertEquals(1, lookups)

    currentIpVersion = IpVersion.IPV4
    assertEquals(listOf(v4), dns.lookup("example.com"))
    assertEquals(1, lookups)

    currentIpVersion = IpVersion.IPV6
    assertEquals(listOf(v6), dns.lookup("example.com"))
    assertEquals(1, lookups)

    now += 15_000L
    dns.lookup("example.com")
    assertEquals(2, lookups)
  }
}
