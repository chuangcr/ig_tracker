package com.visionwild.igtracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.visionwild.igtracker.R
import com.visionwild.igtracker.data.model.FollowListType
import com.visionwild.igtracker.data.model.IgUser
import com.visionwild.igtracker.ui.components.UserCard
import com.visionwild.igtracker.ui.theme.*
import com.visionwild.igtracker.util.formatTrackedDuration
import com.visionwild.igtracker.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowListScreen(
    viewModel: MainViewModel,
    listType: FollowListType,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val users by viewModel.getFlowByType(listType).collectAsState()
    val followerSince by viewModel.followerSince.collectAsState()
    val followingSince by viewModel.followingSince.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    val trackedSinceMap = when (listType) {
        FollowListType.FOLLOWING,
        FollowListType.NOT_FOLLOWING_BACK -> followingSince
        else -> followerSince
    }

    val filtered = remember(users, searchQuery) {
        if (searchQuery.isEmpty()) users
        else users.filter {
            it.username.contains(searchQuery, ignoreCase = true) ||
                it.fullName.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(listType.labelResId),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = c.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = stringResource(R.string.unit_person_count, users.size),
                            style = MaterialTheme.typography.labelSmall.copy(color = c.textSecondary)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = c.textPrimary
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
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(stringResource(R.string.search_placeholder), color = c.textDisabled)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentPurple,
                    unfocusedBorderColor = c.surfaceElevated,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                    cursorColor = AccentPurple,
                    focusedContainerColor = c.surfaceCard,
                    unfocusedContainerColor = c.surfaceCard
                ),
                singleLine = true
            )

            if (filtered.isEmpty()) {
                EmptyState(
                    message = if (searchQuery.isEmpty())
                        stringResource(R.string.empty_no_data)
                    else
                        stringResource(R.string.empty_no_results)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    itemsIndexed(filtered, key = { _, user -> user.pk }) { _, user ->
                        UserCard(
                            user = user,
                            trackedSinceLabel = formatTrackedDuration(trackedSinceMap[user.pk], context)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    val c = LocalAppColors.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.SearchOff,
                contentDescription = null,
                tint = c.textDisabled,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = c.textDisabled,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}
