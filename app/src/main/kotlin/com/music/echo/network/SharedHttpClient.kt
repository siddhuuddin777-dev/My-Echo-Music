package echo.music.iad1tya.network

import com.music.innertube.YouTube
import com.music.innertube.models.IpVersion
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Protocol

/**
 * Thread-safe TTL DNS cache with dynamic [IpVersion] filtering (reads [YouTube.ipVersion] live on
 * every lookup instead of capturing a stale snapshot or calling runBlocking).
 */
class CachingDns(
  private val delegate: Dns = Dns.SYSTEM,
  private val ttlMs: Long = DEFAULT_TTL_MS,
  private val ipVersionProvider: () -> IpVersion = { YouTube.ipVersion },
  private val nowMs: () -> Long = System::currentTimeMillis,
) : Dns {
  private class CacheEntry(val addresses: List<InetAddress>, val expiresAtMs: Long)

  private val cache = ConcurrentHashMap<String, CacheEntry>()

  override fun lookup(hostname: String): List<InetAddress> {
    val now = nowMs()
    val cached = cache[hostname]
    val rawAddresses =
      if (cached != null && now < cached.expiresAtMs && cached.addresses.isNotEmpty()) {
        cached.addresses
      } else {
        val resolved = delegate.lookup(hostname)
        if (resolved.isNotEmpty()) {
          if (cache.size > MAX_CACHE_ENTRIES) {
            pruneExpired(now)
          }
          cache[hostname] = CacheEntry(resolved, now + ttlMs)
        }
        resolved
      }
    return filterByIpVersion(rawAddresses, ipVersionProvider())
  }

  private fun pruneExpired(now: Long) {
    cache.entries.removeIf { now >= it.value.expiresAtMs }
    if (cache.size > MAX_CACHE_ENTRIES) {
      cache.clear()
    }
  }

  fun clear() {
    cache.clear()
  }

  companion object {
    const val DEFAULT_TTL_MS = 5 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 256

    internal fun filterByIpVersion(
      addresses: List<InetAddress>,
      ipVersion: IpVersion,
    ): List<InetAddress> =
      when (ipVersion) {
        IpVersion.IPV4 -> addresses.filterIsInstance<Inet4Address>().ifEmpty { addresses }
        IpVersion.IPV6 -> addresses.filterIsInstance<Inet6Address>().ifEmpty { addresses }
        IpVersion.AUTO -> addresses
      }
  }
}

/**
 * Shared application [OkHttpClient] with HTTP/2, connection pooling, TTL DNS caching, and dynamic
 * proxy selection. Derive specialized clients via `.newBuilder()` so they reuse the same
 * [ConnectionPool], [okhttp3.Dispatcher], and [CachingDns].
 */
object SharedHttpClient {
  val dns: CachingDns = CachingDns()

  private val dynamicProxySelector: ProxySelector =
    object : ProxySelector() {
      override fun select(uri: URI?): List<Proxy> {
        val proxy = YouTube.proxy
        return if (proxy != null) listOf(proxy) else listOf(Proxy.NO_PROXY)
      }

      override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
    }

  val base: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
      .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
      .dns(dns)
      .proxySelector(dynamicProxySelector)
      .proxyAuthenticator { _, response ->
        YouTube.proxyAuth?.let { auth ->
          response.request.newBuilder().header("Proxy-Authorization", auth).build()
        }
      }
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()
  }

  /** Derived client tuned for ExoPlayer audio streaming & range requests. */
  val streaming: OkHttpClient by lazy {
    base
      .newBuilder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  /** Derived client tuned for artwork / thumbnail loading via Coil. */
  val images: OkHttpClient by lazy {
    base
      .newBuilder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .build()
  }
}
