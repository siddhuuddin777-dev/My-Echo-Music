package echo.music.iad1tya.ui.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Single root-level Battery Saver state provided once in `MainActivity` so glass surfaces, player
 * backgrounds, thumbnails, and lyric lines never register duplicate BroadcastReceivers.
 */
val LocalIsPowerSaveMode = staticCompositionLocalOf { false }

/**
 * Single root-level foreground + interactive screen state provided once in `MainActivity`.
 * False when the app is backgrounded or the display is turned off, so GPU-heavy animations and
 * lyric frame clocks suspend immediately to save battery.
 */
val LocalIsAppInForeground = staticCompositionLocalOf { true }

/**
 * Observes Android Battery Saver ([PowerManager.isPowerSaveMode]) reactively so expensive
 * animated blurs and visual effects can immediately fall back to pure `#000000` AMOLED pitch black.
 * Call once at the root and pass through [LocalIsPowerSaveMode].
 */
@Composable
fun rememberIsPowerSaveMode(): State<Boolean> {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val powerManager = remember(context) {
    runCatching { context.getSystemService(PowerManager::class.java) }.getOrNull()
  }
  val state = remember(powerManager) {
    mutableStateOf(powerManager?.isPowerSaveMode == true)
  }

  DisposableEffect(context, lifecycleOwner, powerManager) {
    if (powerManager == null) {
      return@DisposableEffect onDispose {}
    }

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
          state.value = powerManager.isPowerSaveMode
        }
      }
    }

    val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.registerReceiver(
        context,
        receiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
    } else {
      context.registerReceiver(receiver, filter)
    }

    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        state.value = powerManager.isPowerSaveMode
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    state.value = powerManager.isPowerSaveMode

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  return state
}

/**
 * Tracks whether both the Activity lifecycle is started/resumed AND the screen is interactive
 * (`PowerManager.isInteractive`), pausing GPU animations when backgrounded or display is off.
 * Call once at the root and pass through [LocalIsAppInForeground].
 */
@Composable
fun rememberIsAppInForeground(): State<Boolean> {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val powerManager = remember(context) {
    runCatching { context.getSystemService(PowerManager::class.java) }.getOrNull()
  }
  val state = remember(lifecycleOwner, powerManager) {
    val started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    val screenOn = powerManager?.isInteractive != false
    mutableStateOf(started && screenOn)
  }

  DisposableEffect(context, lifecycleOwner, powerManager) {
    var isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    var isScreenOn = powerManager?.isInteractive != false
    state.value = isStarted && isScreenOn

    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START,
        Lifecycle.Event.ON_RESUME -> {
          isStarted = true
          isScreenOn = powerManager?.isInteractive != false
          state.value = isStarted && isScreenOn
        }
        Lifecycle.Event.ON_STOP,
        Lifecycle.Event.ON_PAUSE -> {
          if (event == Lifecycle.Event.ON_STOP) isStarted = false
          state.value = isStarted && isScreenOn
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        when (intent?.action) {
          Intent.ACTION_SCREEN_OFF -> {
            isScreenOn = false
            state.value = false
          }
          Intent.ACTION_SCREEN_ON -> {
            isScreenOn = true
            state.value = isStarted && isScreenOn
          }
        }
      }
    }
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_SCREEN_OFF)
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    } else {
      context.registerReceiver(receiver, filter)
    }

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  return state
}

/**
 * Single root-level reduced-motion flag provided once in `MainActivity`.
 * True whenever Battery Saver ([LocalIsPowerSaveMode]) OR Android's system "Remove animations"
 * accessibility setting (`ANIMATOR_DURATION_SCALE == 0f`) is active.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Observes Android's system animation scale (`Settings.Global.ANIMATOR_DURATION_SCALE`).
 * Returns true when animations are disabled via Developer Options or Accessibility "Remove
 * animations". Call once at the root and combine with [LocalIsPowerSaveMode] into
 * [LocalReducedMotion].
 */
@Composable
fun rememberSystemReducedMotion(): State<Boolean> {
  val context = LocalContext.current
  val contentResolver = context.contentResolver
  val state = remember(contentResolver) {
    val scale =
      runCatching {
          android.provider.Settings.Global.getFloat(
            contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
          )
        }
        .getOrDefault(1f)
    mutableStateOf(scale == 0f)
  }

  DisposableEffect(contentResolver) {
    val uri =
      android.provider.Settings.Global.getUriFor(
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
      )
    val observer =
      object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
          val scale =
            runCatching {
                android.provider.Settings.Global.getFloat(
                  contentResolver,
                  android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                  1f,
                )
              }
              .getOrDefault(1f)
          state.value = scale == 0f
        }
      }
    runCatching { contentResolver.registerContentObserver(uri, false, observer) }
    onDispose { runCatching { contentResolver.unregisterContentObserver(observer) } }
  }

  return state
}

