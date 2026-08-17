package com.bengosborn.distractoff.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bengosborn.distractoff.components.BlockGroupCard
import com.bengosborn.distractoff.components.BlockGroupCardState
import com.bengosborn.distractoff.lib.AppsProvider
import com.bengosborn.distractoff.lib.blockgroupsstore.BlockGroupsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    appsProvider: AppsProvider,
    blockGroupsStore: BlockGroupsStore
) {
    var blockGroups by remember { mutableStateOf<List<BlockGroupCardState>>(emptyList()) }

    LaunchedEffect(appsProvider, blockGroupsStore) {
        blockGroups = withContext(Dispatchers.IO) {
            blockGroupsStore.getBlockGroups().map { blockGroup ->
                BlockGroupCardState(
                    blockGroup = blockGroup,
                    apps = blockGroup.apps.mapNotNull(appsProvider::getAppFromPackageName)
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(top = 28.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = "Block Groups",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${blockGroups.size} configured",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (blockGroups.isEmpty()) {
                item {
                    EmptyBlockGroups()
                }
            } else {
                items(
                    items = blockGroups,
                    key = { it.blockGroup.id.value.toString() }
                ) { blockGroup ->
                    BlockGroupCard(blockGroup)
                }
            }
        }
    }
}

@Composable
private fun EmptyBlockGroups() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "No block groups yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Create a group to see its apps and schedule status here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
