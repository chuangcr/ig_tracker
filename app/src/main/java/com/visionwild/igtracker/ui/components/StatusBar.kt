package com.visionwild.igtracker.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.visionwild.igtracker.R
import com.visionwild.igtracker.ui.theme.*
import com.visionwild.igtracker.viewmodel.FetchState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FetchStatusBar(
    fetchState: FetchState,
    lastFetchedAt: Long = 0L,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null
) {
    AnimatedVisibility(
        visible = fetchState !is FetchState.Idle,
        enter = slideInVertically() + fadeIn(),
        exit = slideOutVertically() + fadeOut(),
        modifier = modifier
    ) {
        when (fetchState) {
            is FetchState.Fetching -> FetchingBar(message = fetchState.message, onCancel = onCancel)
            is FetchState.Done -> DoneBar(lastFetchedAt = lastFetchedAt)
            is FetchState.Error -> ErrorBar(message = fetchState.message)
            else -> {}
        }
    }
}

@Composable
private fun FetchingBar(message: String, onCancel: (() -> Unit)?) {
    val c = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceElevated)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = AccentPurple
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.weight(1f)
            )
            if (onCancel != null) {
                Surface(
                    onClick = onCancel,
                    shape = RoundedCornerShape(8.dp),
                    color = c.surfaceCard
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = AccentRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_cancel_sync),
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentRed
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = AccentPurple,
            trackColor = c.surface
        )
    }
}

@Composable
private fun DoneBar(lastFetchedAt: Long) {
    val timestampLabel = formatTimestamp(lastFetchedAt)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StatusOnline.copy(alpha = 0.15f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = StatusOnline,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.status_sync_done),
                style = MaterialTheme.typography.bodyMedium,
                color = StatusOnline
            )
            if (timestampLabel != null) {
                Text(
                    text = stringResource(R.string.status_last_updated, timestampLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusOnline.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun ErrorBar(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StatusError.copy(alpha = 0.15f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Error,
            contentDescription = null,
            tint = StatusError,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = StatusError
        )
    }
}

private val timestampFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

private fun formatTimestamp(epochMs: Long): String? {
    if (epochMs <= 0L) return null
    return timestampFormatter.format(Date(epochMs))
}
