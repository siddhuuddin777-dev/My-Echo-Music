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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Observes Android Battery Saver ([PowerManager.isPowerSaveMode]) reactively so expensive
 * animated blurs and visual effects can immediately fall back to pure `#000000` AMOLED pitch black.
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
