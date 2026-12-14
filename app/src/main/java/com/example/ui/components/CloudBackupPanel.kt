package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AuthSessionState
import com.example.i18n.AppStrings
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.AppCheckProviderKind
import com.example.util.SecurityGuard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudSyncStatusPill(
    sessionState: AuthSessionState,
    isOnline: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor, icon, label) = when {
        sessionState.isSyncingCloud -> QuadState(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            Icons.Default.CloudUpload,
            strings.cloudSyncingMsg
        )
        !isOnline || sessionState.pendingCloudSync -> QuadState(
            HarvestGoldContainer,
            HarvestGold,
            Icons.Default.CloudOff,
            strings.cloudOfflineQueuedStatus
        )
        sessionState.isCloudLinked && sessionState.lastCloudBackupEpochMs > 0L -> QuadState(
            LeafOptimalContainer,
            LeafOptimal,
            Icons.Default.CloudDone,
            strings.cloudSyncedStatus
        )
        else -> QuadState(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Default.CloudUpload,
            strings.cloudLocalOnlyStatus
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.55f)),
        modifier = modifier
            .heightIn(min = 34.dp)
            .testTag("cloud_sync_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (sessionState.isSyncingCloud) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = fgColor)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class QuadState<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun GoogleSecurityTrustBadge(
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val secStatus by SecurityGuard.status.collectAsStateWithLifecycle()
    val providerTag = when (secStatus.providerKind) {
        AppCheckProviderKind.PLAY_INTEGRITY -> "Play Integrity"
        AppCheckProviderKind.RECAPTCHA_ENTERPRISE -> "reCAPTCHA Enterprise"
        AppCheckProviderKind.DEBUG_ATTESTATION -> "App Check Attestation"
        AppCheckProviderKind.INITIALIZING -> "Integrity Guard"
        AppCheckProviderKind.UNAVAILABLE -> "Local Guard"
    }

    Surface(
        color = LeafOptimalContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, LeafOptimal.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("google_security_status_badge")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = strings.secBadgeTitle,
                tint = LeafOptimal,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${strings.secBadgeTitle} ($providerTag)",
                    style = MaterialTheme.typography.labelLarge,
                    color = LeafOptimal,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.secBadgeSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.secBadgeDetails,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudBackupPanel(
    sessionState: AuthSessionState,
    isOnline: Boolean,
    strings: AppStrings,
    onBackupNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onExportBackupJson: (Uri) -> Unit,
    onImportBackupJson: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackupJson(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackupJson(uri)
    }

    val lastBackupLabel = if (sessionState.lastCloudBackupEpochMs > 0L) {
        val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        "${strings.cloudLastBackupPrefix} ${fmt.format(Date(sessionState.lastCloudBackupEpochMs))}"
    } else {
        strings.cloudNeverBackedUp
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_backup_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GoogleSecurityTrustBadge(strings = strings)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.cloudBackupTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.cloudBackupSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CloudSyncStatusPill(
                    sessionState = sessionState,
                    isOnline = isOnline,
                    strings = strings,
                    onClick = onBackupNow
                )
                Text(
                    text = lastBackupLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onBackupNow,
                    enabled = !sessionState.isSyncingCloud,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_backup_now_btn")
                ) {
                    if (sessionState.isSyncingCloud) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(strings.cloudBackupNowBtn)
                }

                OutlinedButton(
                    onClick = onRestoreCloud,
                    enabled = !sessionState.isSyncingCloud && sessionState.isCloudLinked && isOnline,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_restore_now_btn")
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.cloudRestoreBtn)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportLauncher.launch("mushcraft_backup_$stamp.json")
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_export_json_btn")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.cloudExportJsonBtn)
                }

                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_import_json_btn")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.cloudImportJsonBtn)
                }
            }
        }
    }
}
