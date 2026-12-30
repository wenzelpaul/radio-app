package de.wellenreiter.radio.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.wellenreiter.radio.R

/** Dialog for the manual update check: shows progress, result or an error. */
@Composable
fun UpdateDialog(
    update: UpdateUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenRelease: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_dialog_title)) },
        text = {
            when (update.status) {
                UpdateStatus.IDLE, UpdateStatus.CHECKING -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.update_checking),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                UpdateStatus.UP_TO_DATE -> {
                    Text(
                        text = stringResource(R.string.update_up_to_date, update.currentVersion),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                UpdateStatus.AVAILABLE -> {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.update_available_body,
                                update.latestVersion.orEmpty(),
                                update.currentVersion,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                UpdateStatus.FAILED -> {
                    Text(
                        text = stringResource(R.string.update_failed),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            when (update.status) {
                UpdateStatus.AVAILABLE -> {
                    TextButton(onClick = { update.releaseUrl?.let(onOpenRelease) }) {
                        Text(stringResource(R.string.update_open_release))
                    }
                }
                UpdateStatus.FAILED -> {
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.retry))
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_close))
            }
        },
    )
}

/** Non-blocking hint shown above the station list when a newer version exists. */
@Composable
fun UpdateBanner(version: String, onOpenRelease: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.update_banner, version),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpenRelease) {
                Text(
                    text = stringResource(R.string.update_banner_action),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
