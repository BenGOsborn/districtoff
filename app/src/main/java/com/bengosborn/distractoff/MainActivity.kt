package com.bengosborn.distractoff

import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.room.Room
import com.bengosborn.distractoff.blockgroupsstore.BlockGroupsStore
import com.bengosborn.distractoff.blockgroupsstore.DistractOffDatabase
import com.bengosborn.distractoff.blockgroupsstore.RoomBlockGroupsStore
import com.bengosborn.distractoff.ui.theme.DistractOffTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val clock = SystemClock()
        val appsProvider = AndroidAppsProvider(applicationContext, clock)
        val database = Room.databaseBuilder(
            applicationContext,
            DistractOffDatabase::class.java,
            "distractoff.db"
        ).build()
        val blockGroupsStore = RoomBlockGroupsStore(database)

        enableEdgeToEdge()
        setContent {
            DistractOffTheme {
                HomeScreen(
                    appsProvider = appsProvider,
                    blockGroupsStore = blockGroupsStore
                )
            }
        }
    }
}

private data class BlockGroupCardState(
    val blockGroup: BlockGroup,
    val apps: List<App>
)

@Composable
private fun HomeScreen(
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
private fun BlockGroupCard(blockGroup: BlockGroupCardState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = blockGroup.blockGroup.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${blockGroup.apps.size} apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                EnabledStatus(disabled = blockGroup.blockGroup.disabled)
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (blockGroup.apps.isEmpty()) {
                Text(
                    text = "No installed apps found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    blockGroup.apps.forEach { app ->
                        AppIcon(app.icon)
                    }
                }
            }
        }
    }
}

@Composable
private fun EnabledStatus(disabled: Boolean) {
    val label = if (disabled) "Disabled" else "Enabled"
    val color = if (disabled) {
        MaterialTheme.colorScheme.outline
    } else {
        Color(0xFF1D7A46)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
    }
}

@Composable
private fun AppIcon(icon: Drawable) {
    val bitmap = remember(icon) {
        icon.toBitmap(width = 96, height = 96).asImageBitmap()
    }

    Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.padding(6.dp)
        )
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
