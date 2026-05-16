package com.visionwild.igtracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.visionwild.igtracker.R
import com.visionwild.igtracker.ui.components.UserCard
import com.visionwild.igtracker.ui.theme.*
import com.visionwild.igtracker.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val newFollowers by viewModel.newFollowers.collectAsState()
    val lostFollowers by viewModel.lostFollowers.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.changes_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = c.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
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
        if (newFollowers.isEmpty() && lostFollowers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = c.textDisabled,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.changes_empty),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = c.textDisabled,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (newFollowers.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = stringResource(R.string.new_followers),
                            count = newFollowers.size,
                            color = AccentGreen
                        )
                    }
                    items(newFollowers, key = { "new_${it.pk}" }) { user ->
                        UserCard(
                            user = user,
                            trailingContent = {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AccentGreen.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_new),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AccentGreen,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        )
                    }
                }

                if (lostFollowers.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(
                            title = stringResource(R.string.lost_followers),
                            count = lostFollowers.size,
                            color = AccentRed
                        )
                    }
                    items(lostFollowers, key = { "lost_${it.pk}" }) { user ->
                        UserCard(
                            user = user,
                            trailingContent = {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AccentRed.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_lost),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AccentRed,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, color: androidx.compose.ui.graphics.Color) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        )
        Text(
            text = stringResource(R.string.unit_person_count, count),
            style = MaterialTheme.typography.bodySmall.copy(color = color)
        )
    }
}
