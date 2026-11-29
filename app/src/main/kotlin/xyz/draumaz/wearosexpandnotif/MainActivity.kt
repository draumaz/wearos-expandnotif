package xyz.draumaz.wearosexpandnotif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        setContent {
            MaterialTheme {
                AppScaffold { SettingsScreen(prefs) }
            }
        }
    }
}

private fun isServiceEnabled(ctx: Context): Boolean {
    val me = ComponentName(ctx, AutoExpandService::class.java)
    val enabled = Settings.Secure.getString(
        ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    // Entries may be written as "pkg/.Class" or "pkg/pkg.Class"; parse rather than compare text.
    return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
}

private var nextId = 1

/** Posts a notification after a short delay, so it arrives while this app is open. */
private fun sendTestNotification(activity: ComponentActivity) {
    // POST_NOTIFICATIONS is only a runtime permission from API 33; below that it is granted.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        return
    }
    val nm = activity.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(
        NotificationChannel("test", "Test", NotificationManager.IMPORTANCE_HIGH),
    )
    val n = NotificationCompat.Builder(activity, "test")
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle("Test notification")
        .setContentText("This opened full screen inside an app.")
        .setStyle(
            NotificationCompat.BigTextStyle().bigText(
                "This opened full screen inside an app, the same way it would on the watch face.",
            ),
        )
        .setAutoCancel(true)
        .build()
    Handler(Looper.getMainLooper()).postDelayed({ nm.notify(nextId++, n) }, 1500)
}

@Composable
private fun SettingsScreen(prefs: Prefs) {
    val ctx = LocalContext.current
    var serviceOn by remember { mutableStateOf(isServiceEnabled(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { serviceOn = isServiceEnabled(ctx) }
    var expand by remember { mutableStateOf(prefs.enabled) }

    val listState = rememberScalingLazyListState()
    ScreenScaffold(scrollState = listState) { padding ->
        ScalingLazyColumn(state = listState, contentPadding = padding) {
            item { ListHeader { Text("wearos-expandnotif") } }

            item {
                if (serviceOn) {
                    Text(
                        if (expand) "Active. New notifications open full screen in any app."
                        else "Paused.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Button(
                        onClick = {
                            runCatching {
                                ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Turn on") },
                        secondaryLabel = { Text("Accessibility settings") },
                    )
                }
            }

            item {
                SwitchButton(
                    checked = expand,
                    onCheckedChange = { expand = it; prefs.enabled = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Auto-expand") },
                )
            }

            item {
                FilledTonalButton(
                    onClick = { sendTestNotification(ctx as ComponentActivity) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Send test") },
                    secondaryLabel = { Text("Arrives in 1.5 s") },
                )
            }
        }
    }
}
