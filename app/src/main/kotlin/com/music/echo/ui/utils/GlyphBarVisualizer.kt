package echo.music.iad1tya.ui.utils

import android.content.ComponentName
import android.content.Context
import android.media.audiofx.Visualizer
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import kotlin.math.hypot
import kotlin.math.log10
import timber.log.Timber

/**
 * Pure audio FFT band extraction shared by [GlyphBarVisualizerController] and unit tests.
 *
 * Returns [bandCount] brightness levels in `0..[maxLight]` ordered bass-first (index 0 = bass,
 * index `bandCount - 1` = treble). Android's [Visualizer] FFT layout stores DC at index 0,
 * Nyquist at index 1, and interleaved `(real, imag)` pairs starting at index 2.
 */
fun computeGlyphBandLevels(
  fft: ByteArray,
  bandCount: Int = 6,
  maxLight: Int = GLYPH_MAX_LIGHT,
): IntArray {
  val levels = IntArray(bandCount)
  if (bandCount <= 0 || maxLight <= 0 || fft.size < 4) return levels

  val binCount = (fft.size / 2) - 1
  if (binCount <= 0) return levels

  // Logarithmically distribute frequency bins so bass kicks and vocals feel responsive.
  val ranges = computeLogBandRanges(binCount, bandCount)
  for (band in 0 until bandCount) {
    val (startBin, endBin) = ranges[band]
    var energySum = 0.0
    var count = 0
    for (bin in startBin..endBin) {
      val idx = (bin + 1) * 2
      if (idx + 1 >= fft.size) break
      val re = fft[idx].toDouble()
      val im = fft[idx + 1].toDouble()
      energySum += hypot(re, im)
      count++
    }
    if (count == 0) continue
    val avgMag = energySum / count
    // Convert magnitude (~0..128) to perceived loudness curve with slight bass noise floor gating.
    val db = if (avgMag > 0.6) 20.0 * log10(avgMag) else -10.0
    val normalized = ((db - 8.0) / 30.0).coerceIn(0.0, 1.0)
    // Apply gentle curve so quiet passages still shimmer softly while peaks hit full brightness.
    val curved = normalized * normalized
    levels[band] = (curved * maxLight).toInt().coerceIn(0, maxLight)
  }
  return levels
}

private fun computeLogBandRanges(binCount: Int, bandCount: Int): List<Pair<Int, Int>> {
  val result = ArrayList<Pair<Int, Int>>(bandCount)
  var prevEnd = 0
  for (band in 0 until bandCount) {
    val fraction = (band + 1).toDouble() / bandCount.toDouble()
    val rawEnd = (Math.pow(binCount.toDouble(), fraction)).toInt().coerceIn(prevEnd + 1, binCount)
    val start = prevEnd.coerceAtMost(binCount - 1)
    val end = (rawEnd - 1).coerceIn(start, binCount - 1)
    result.add(start to end)
    prevEnd = (end + 1).coerceAtMost(binCount)
  }
  return result
}

/**
 * Smoothly blends new target LED levels against the previous frame with fast attack and slower
 * exponential release so the Glyph Bar feels fluid instead of jittery.
 */
fun smoothGlyphLevels(
  previous: IntArray,
  target: IntArray,
  attack: Float = 0.68f,
  release: Float = 0.30f,
): IntArray {
  val out = IntArray(target.size)
  for (i in target.indices) {
    val prev = previous.getOrElse(i) { 0 }.toFloat()
    val next = target[i].toFloat()
    val factor = if (next >= prev) attack else release
    out[i] = (prev + (next - prev) * factor).toInt().coerceAtLeast(0)
  }
  return out
}

const val GLYPH_MAX_LIGHT = 4000

/**
 * Abstraction for controlling Nothing Phone Glyph Bar hardware LEDs.
 */
interface GlyphHardwareBackend {
  val isAvailable: Boolean
  val bandCount: Int
  fun connect(onReady: () -> Unit, onDisconnected: () -> Unit)
  fun renderLevels(levels: IntArray)
  fun turnOffAndDisconnect()
}

/**
 * Pure-reflection adapter over Nothing's official `com.nothing.ketchum` SDK so the app compiles
 * cleanly with zero hard SDK imports even if the AAR is absent, and gracefully no-ops on non-Nothing
 * devices. Supports Nothing Phone (4a) (`DEVICE_25111`, 6-LED Glyph Bar `A_1..A_6`) plus other
 * Glyph-equipped Nothing models.
 */
class ReflectionGlyphBackend(private val context: Context) : GlyphHardwareBackend {
  private val appContext = context.applicationContext

  private data class DeviceMapping(val deviceCode: String, val channelsBottomToTop: IntArray)

  private val sdkClasses = runCatching {
    val managerCls = Class.forName("com.nothing.ketchum.GlyphManager")
    val callbackCls = Class.forName("com.nothing.ketchum.GlyphManager\$Callback")
    val builderCls = Class.forName("com.nothing.ketchum.GlyphFrame\$Builder")
    val commonCls = Class.forName("com.nothing.ketchum.Common")
    val glyphCls = Class.forName("com.nothing.ketchum.Glyph")
    SdkClasses(managerCls, callbackCls, builderCls, commonCls, glyphCls)
  }.getOrNull()

  private class SdkClasses(
    val managerCls: Class<*>,
    val callbackCls: Class<*>,
    val builderCls: Class<*>,
    val commonCls: Class<*>,
    val glyphCls: Class<*>,
  )

  private val deviceMapping: DeviceMapping? by lazy { resolveDeviceMapping() }

  override val isAvailable: Boolean
    get() = sdkClasses != null && deviceMapping != null

  override val bandCount: Int
    get() = deviceMapping?.channelsBottomToTop?.size ?: 6

  @Volatile private var glyphManager: Any? = null
  @Volatile private var sessionOpen = false
  @Volatile private var getBuilderMethod: Method? = null
  @Volatile private var toggleMethod: Method? = null
  @Volatile private var turnOffMethod: Method? = null
  @Volatile private var closeSessionMethod: Method? = null
  @Volatile private var unInitMethod: Method? = null
  @Volatile private var buildChannelMethod: Method? = null
  @Volatile private var buildMethod: Method? = null

  private fun resolveDeviceMapping(): DeviceMapping? {
    val sdk = sdkClasses ?: return null
    return runCatching {
      fun checkCommon(name: String): Boolean =
        runCatching { sdk.commonCls.getMethod(name).invoke(null) as? Boolean ?: false }
          .getOrDefault(false)

      fun glyphConst(field: String): String? =
        runCatching { sdk.glyphCls.getField(field).get(null) as? String }.getOrNull()

      fun codeIndices(innerClass: String, fields: List<String>): IntArray {
        val cls = Class.forName("com.nothing.ketchum.Glyph\$$innerClass")
        return fields.mapNotNull { name ->
          runCatching { cls.getField(name).getInt(null) }.getOrNull()
        }.toIntArray()
      }

      when {
        // Nothing Phone (4a): Glyph Bar A_1 (top) .. A_6 (bottom). Order bottom-to-top for VU meter.
        checkCommon("is25111") -> {
          val code = glyphConst("DEVICE_25111") ?: return null
          val channels = codeIndices("Code_25111", listOf("A_6", "A_5", "A_4", "A_3", "A_2", "A_1"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        // Nothing Phone (4b): 4-LED Glyph Bar A_1 (top) .. A_4 (bottom).
        checkCommon("is25131") -> {
          val code = glyphConst("DEVICE_25131") ?: return null
          val channels = codeIndices("Code_25131", listOf("A_4", "A_3", "A_2", "A_1"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        // Nothing Phone (3a) / (3a) Pro: use main vertical bar segment A_11 (bottom) .. A_1 (top).
        checkCommon("is24111") -> {
          val code = glyphConst("DEVICE_24111") ?: return null
          val channels =
            codeIndices("Code_24111", listOf("A_11", "A_9", "A_7", "A_5", "A_3", "A_1"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        // Nothing Phone (2): map D1 bar segments bottom-to-top.
        checkCommon("is22111") -> {
          val code = glyphConst("DEVICE_22111") ?: return null
          val channels =
            codeIndices("Code_22111", listOf("D1_1", "D1_2", "D1_4", "D1_5", "D1_7", "D1_8"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        // Nothing Phone (1): map D1 bar segments bottom-to-top.
        checkCommon("is20111") -> {
          val code = glyphConst("DEVICE_20111") ?: return null
          val channels =
            codeIndices("Code_20111", listOf("D1_1", "D1_2", "D1_4", "D1_5", "D1_7", "D1_8"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        // Nothing Phone (2a) / (2a) Plus: map A/B/C accents.
        checkCommon("is23111") -> {
          val code = glyphConst("DEVICE_23111") ?: return null
          val channels = codeIndices("Code_23111", listOf("C1", "C5", "C9", "C13", "C19", "C24"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        checkCommon("is23113") -> {
          val code = glyphConst("DEVICE_23113") ?: return null
          val channels = codeIndices("Code_23113", listOf("C1", "C5", "C9", "C13", "C19", "C24"))
          if (channels.isNotEmpty()) DeviceMapping(code, channels) else null
        }
        else -> null
      }
    }.getOrNull()
  }

  override fun connect(onReady: () -> Unit, onDisconnected: () -> Unit) {
    val sdk = sdkClasses ?: return onDisconnected()
    val mapping = deviceMapping ?: return onDisconnected()
    if (glyphManager != null && sessionOpen) {
      onReady()
      return
    }

    runCatching {
      val manager = sdk.managerCls.getMethod("getInstance", Context::class.java).invoke(null, appContext)
        ?: return onDisconnected()
      glyphManager = manager

      getBuilderMethod = sdk.managerCls.getMethod("getGlyphFrameBuilder")
      toggleMethod = sdk.managerCls.getMethod("toggle", Class.forName("com.nothing.ketchum.GlyphFrame"))
      turnOffMethod = sdk.managerCls.getMethod("turnOff")
      closeSessionMethod = sdk.managerCls.getMethod("closeSession")
      unInitMethod = sdk.managerCls.getMethod("unInit")
      buildChannelMethod = sdk.builderCls.getMethod("buildChannel", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
      buildMethod = sdk.builderCls.getMethod("build")

      val registerMethod = sdk.managerCls.getMethod("register", String::class.java)
      val openSessionMethod = sdk.managerCls.getMethod("openSession")

      val callback = Proxy.newProxyInstance(
        sdk.callbackCls.classLoader,
        arrayOf(sdk.callbackCls),
      ) { _, method, args ->
        when (method.name) {
          "onServiceConnected" -> {
            runCatching {
              registerMethod.invoke(manager, mapping.deviceCode)
              openSessionMethod.invoke(manager)
              sessionOpen = true
              onReady()
            }.onFailure { err ->
              Timber.tag(TAG).w(err, "Failed to open Nothing Glyph session")
              sessionOpen = false
              onDisconnected()
            }
          }
          "onServiceDisconnected" -> {
            sessionOpen = false
            runCatching { closeSessionMethod?.invoke(manager) }
            onDisconnected()
          }
          "toString" -> "GlyphCallbackProxy"
          "hashCode" -> System.identityHashCode(this)
          "equals" -> args?.firstOrNull() === this
        }
        null
      }

      sdk.managerCls.getMethod("init", sdk.callbackCls).invoke(manager, callback)
    }.onFailure { err ->
      Timber.tag(TAG).w(err, "Failed to initialize Nothing GlyphManager")
      turnOffAndDisconnect()
      onDisconnected()
    }
  }

  override fun renderLevels(levels: IntArray) {
    val manager = glyphManager ?: return
    val mapping = deviceMapping ?: return
    if (!sessionOpen) return

    runCatching {
      val builder = getBuilderMethod?.invoke(manager) ?: return
      val chMethod = buildChannelMethod ?: return
      val channels = mapping.channelsBottomToTop
      for (i in channels.indices) {
        val brightness = levels.getOrElse(i) { 0 }.coerceIn(0, GLYPH_MAX_LIGHT)
        if (brightness > 0) {
          chMethod.invoke(builder, channels[i], brightness)
        }
      }
      val frame = buildMethod?.invoke(builder) ?: return
      toggleMethod?.invoke(manager, frame)
    }.onFailure { err ->
      Timber.tag(TAG).d(err, "Glyph frame update skipped")
    }
  }

  override fun turnOffAndDisconnect() {
    val manager = glyphManager ?: return
    sessionOpen = false
    runCatching { turnOffMethod?.invoke(manager) }
    runCatching { closeSessionMethod?.invoke(manager) }
    runCatching { unInitMethod?.invoke(manager) }
    glyphManager = null
  }

  private companion object {
    const val TAG = "GlyphBarBackend"
  }
}

/**
 * Coordinates Android's audio [Visualizer] with [GlyphHardwareBackend].
 *
 * Always starts inactive; allocates no audio capture or Glyph service binding until [start] is
 * called manually by the user, and releases everything immediately on [stop].
 */
class GlyphBarVisualizerController(
  private val backend: GlyphHardwareBackend,
) {
  private var visualizer: Visualizer? = null
  private var activeSessionId: Int = -1
  private var smoothedLevels: IntArray = IntArray(backend.bandCount)
  private var isRunning = false

  val isAvailable: Boolean
    get() = backend.isAvailable

  fun start(audioSessionId: Int, onUnavailable: () -> Unit = {}) {
    if (!backend.isAvailable) {
      onUnavailable()
      return
    }
    if (audioSessionId <= 0) return
    if (isRunning && activeSessionId == audioSessionId) return

    stop()
    isRunning = true
    activeSessionId = audioSessionId
    smoothedLevels = IntArray(backend.bandCount)

    backend.connect(
      onReady = {
        if (!isRunning) {
          backend.turnOffAndDisconnect()
          return@connect
        }
        attachVisualizer(audioSessionId)
      },
      onDisconnected = {
        releaseVisualizer()
        if (isRunning) {
          isRunning = false
          onUnavailable()
        }
      },
    )
  }

  private fun attachVisualizer(sessionId: Int) {
    releaseVisualizer()
    runCatching {
      val vis = Visualizer(sessionId).apply {
        val range = Visualizer.getCaptureSizeRange()
        captureSize = 256.coerceIn(range[0], range[1])
        scalingMode = Visualizer.SCALING_MODE_NORMALIZED
        val rate = minOf(Visualizer.getMaxCaptureRate(), 20_000)
        setDataCaptureListener(
          object : Visualizer.OnDataCaptureListener {
            override fun onWaveFormDataCapture(
              v: Visualizer?,
              waveform: ByteArray?,
              samplingRate: Int,
            ) = Unit

            override fun onFftDataCapture(
              v: Visualizer?,
              fft: ByteArray?,
              samplingRate: Int,
            ) {
              if (!isRunning || fft == null) return
              val raw = computeGlyphBandLevels(fft, backend.bandCount, GLYPH_MAX_LIGHT)
              val smoothed = smoothGlyphLevels(smoothedLevels, raw)
              smoothedLevels = smoothed
              backend.renderLevels(smoothed)
            }
          },
          rate,
          false,
          true,
        )
        enabled = true
      }
      visualizer = vis
    }.onFailure { err ->
      Timber.tag(TAG).w(err, "Failed to attach Visualizer to audio session $sessionId")
    }
  }

  fun stop() {
    isRunning = false
    activeSessionId = -1
    smoothedLevels = IntArray(backend.bandCount)
    releaseVisualizer()
    backend.turnOffAndDisconnect()
  }

  private fun releaseVisualizer() {
    runCatching {
      visualizer?.enabled = false
      visualizer?.setDataCaptureListener(null, 0, false, false)
      visualizer?.release()
    }
    visualizer = null
  }

  private companion object {
    const val TAG = "GlyphBarVisualizer"
  }
}
