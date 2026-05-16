package com.visionwild.igtracker.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.visionwild.igtracker.R
import com.visionwild.igtracker.data.model.FollowListType
import com.visionwild.igtracker.ui.components.FetchStatusBar
import com.visionwild.igtracker.ui.components.StatCard
import com.visionwild.igtracker.ui.theme.*
import com.visionwild.igtracker.viewmodel.FetchState
import com.visionwild.igtracker.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToList: (FollowListType) -> Unit,
    onNavigateToChanges: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Log.d("VW_Home", "HomeScreen composing")
    val c = LocalAppColors.current
    val currentUser by viewModel.currentUser.collectAsState()
    val fetchState by viewModel.fetchState.collectAsState()
    val lastFetchedAt by viewModel.lastFetchedAt.collectAsState()
    val followers by viewModel.followers.collectAsState()
    val following by viewModel.following.collectAsState()
    val notFollowingBack by viewModel.notFollowingBack.collectAsState()
    val notFollowedBack by viewModel.notFollowedBack.collectAsState()
    val mutual by viewModel.mutual.collectAsState()
    val newFollowers by viewModel.newFollowers.collectAsState()
    val lostFollowers by viewModel.lostFollowers.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout()
                }) { Text(stringResource(R.string.action_logout), color = AccentRed) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            containerColor = c.surfaceCard
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.brand_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = c.textPrimary
                            )
                        )
                        currentUser?.let {
                            Text(
                                text = "@${it.username}",
                                style = MaterialTheme.typography.labelSmall.copy(color = AccentPurple)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = if (fetchState is FetchState.Fetching) AccentPurple else c.textSecondary
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = c.textSecondary
                        )
                    }
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            Icons.Filled.Logout,
                            contentDescription = stringResource(R.string.action_logout),
                            tint = c.textSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface)
            )
        },
        containerColor = c.surface
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FetchStatusBar(
                fetchState = fetchState,
                lastFetchedAt = lastFetchedAt,
                onCancel = { viewModel.cancelSync() }
            )

            Text(
                text = stringResource(R.string.section_account_overview),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = c.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = stringResource(R.string.followers),
                    count = followers.size,
                    accentColor = AccentBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToList(FollowListType.FOLLOWERS) }
                )
                StatCard(
                    title = stringResource(R.string.following),
                    count = following.size,
                    accentColor = AccentPurple,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToList(FollowListType.FOLLOWING) }
                )
                StatCard(
                    title = stringResource(R.string.mutual),
                    count = mutual.size,
                    accentColor = AccentGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToList(FollowListType.MUTUAL) }
                )
            }

            Text(
                text = stringResource(R.string.section_follow_analysis),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = c.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            )

            AnalysisItem(
                icon = Icons.Filled.PersonOff,
                iconColor = AccentRed,
                title = stringResource(R.string.not_following_back_title),
                subtitle = stringResource(R.string.not_following_back_desc),
                count = notFollowingBack.size,
                onClick = { onNavigateToList(FollowListType.NOT_FOLLOWING_BACK) }
            )

            AnalysisItem(
                icon = Icons.Filled.PersonAdd,
                iconColor = AccentOrange,
                title = stringResource(R.string.not_followed_back_title),
                subtitle = stringResource(R.string.not_followed_back_desc),
                count = notFollowedBack.size,
                onClick = { onNavigateToList(FollowListType.NOT_FOLLOWED_BACK) }
            )

            AnalysisItem(
                icon = Icons.Filled.Favorite,
                iconColor = AccentGreen,
                title = stringResource(R.string.mutual),
                subtitle = stringResource(R.string.mutual_desc),
                count = mutual.size,
                onClick = { onNavigateToList(FollowListType.MUTUAL) }
            )

            Text(
                text = stringResource(R.string.section_recent_changes),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = c.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChangeCard(
                    title = stringResource(R.string.new_followers),
                    count = newFollowers.size,
                    color = AccentGreen,
                    icon = Icons.Filled.TrendingUp,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToChanges
                )
                ChangeCard(
                    title = stringResource(R.string.lost_followers),
                    count = lostFollowers.size,
                    color = AccentRed,
                    icon = Icons.Filled.TrendingDown,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToChanges
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AnalysisItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    count: Int,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = c.surfaceCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = c.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = c.textSecondary)
                )
            }

            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = iconColor,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = c.textDisabled,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ChangeCard(
    title: String,
    count: Int,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = c.surfaceCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(color = c.textSecondary)
            )
        }
    }
}
