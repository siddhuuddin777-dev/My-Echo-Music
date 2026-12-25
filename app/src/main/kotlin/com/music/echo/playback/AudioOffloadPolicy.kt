package echo.music.iad1tya.playback

/**
 * Policy governing low-power ExoPlayer Audio Offload on devices like Snapdragon 7s Gen 4.
 *
 * Audio Offload moves audio decoding to the dedicated low-power DSP whenever no real-time PCM
 * consumer (Glyph/visualizer, crossfade/automix, or active DSP processors) requires CPU PCM frames.
 */
object AudioOffloadPolicy {
  fun shouldEnableOffload(
    offloadPreference: Boolean,
    crossfadeEnabled: Boolean,
    automixActive: Boolean = false,
    glyphVisualizerActive: Boolean = false,
  ): Boolean {
    return offloadPreference && !crossfadeEnabled && !automixActive && !glyphVisualizerActive
  }
}
