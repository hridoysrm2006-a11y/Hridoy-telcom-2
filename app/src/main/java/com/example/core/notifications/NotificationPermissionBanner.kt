package com.example.core.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarmGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldContainer

@Composable
fun RequestPushPermissionEffect() {
    val context = LocalContext.current
    var alreadyPrompted by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (!alreadyPrompted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !HridoyNotificationDispatcher.hasPostNotificationPermission(context)
        ) {
            alreadyPrompted = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun PushNotificationStatusCard(
    isAdmin: Boolean,
    modifier: Modifier = Modifier,
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(HridoyNotificationDispatcher.areSystemNotificationsEnabled(context)) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        enabled = granted && HridoyNotificationDispatcher.areSystemNotificationsEnabled(context)
        if (enabled) {
            HridoyNotificationDispatcher.sendTestPush(context, isAdmin)
            onFeedback("Push notifications enabled.")
        } else {
            onFeedback("Allow notifications in Android App Settings to receive alerts.")
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) EmeraldContainer.copy(alpha = 0.45f) else WarmGoldContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = if (enabled) OnEmeraldContainer else OnWarmGoldContainer,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (enabled) "Push Notifications Active" else "Push Notifications Disabled",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) OnEmeraldContainer else OnWarmGoldContainer
                )
                Text(
                    text = if (enabled) {
                        "Instant status-bar alerts enabled for new updates."
                    } else {
                        "Tap Enable so new memos, dues, and payment updates pop up on your phone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (enabled) {
                OutlinedButton(
                    onClick = {
                        val sent = HridoyNotificationDispatcher.sendTestPush(context, isAdmin)
                        onFeedback(if (sent) "Test push notification sent!" else "Notifications are disabled in system settings.")
                    },
                    modifier = Modifier.testTag("test_push_button")
                ) {
                    Text("Test")
                }
            } else {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            enabled = HridoyNotificationDispatcher.areSystemNotificationsEnabled(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen, contentColor = PureWhite),
                    modifier = Modifier.testTag("enable_push_button")
                ) {
                    Text("Enable")
                }
            }
        }
    }
}
