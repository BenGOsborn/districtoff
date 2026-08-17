@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.bengosborn.distractoff.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bengosborn.distractoff.lib.App
import com.bengosborn.distractoff.lib.AppsProvider
import com.bengosborn.distractoff.lib.BlockDayOfWeek
import com.bengosborn.distractoff.lib.BlockGroup
import com.bengosborn.distractoff.lib.BlockGroupID
import com.bengosborn.distractoff.lib.BlockRule
import com.bengosborn.distractoff.lib.BlockRuleID
import com.bengosborn.distractoff.lib.BlockTime
import com.bengosborn.distractoff.lib.PackageName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun BlockGroupForm(
    appsProvider: AppsProvider,
    blockGroup: BlockGroup?,
    onDismiss: () -> Unit,
    onSubmit: (BlockGroup) -> Unit
) {
    var name by remember(blockGroup) { mutableStateOf(blockGroup?.name.orEmpty()) }
    var apps by remember { mutableStateOf<List<App>>(emptyList()) }
    var selectedApps by remember(blockGroup) {
        mutableStateOf(blockGroup?.apps?.toSet() ?: emptySet())
    }
    var rules by remember(blockGroup) {
        mutableStateOf(blockGroup?.rules?.map(::NewRuleState) ?: listOf(NewRuleState()))
    }

    LaunchedEffect(appsProvider) {
        apps = withContext(Dispatchers.IO) {
            val currentApp = appsProvider.getCurrentApp()

            appsProvider.getLaunchableApps()
                .filterNot { app -> app.packageName == currentApp.packageName }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (blockGroup == null) "New block group" else "Edit block group",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Name") },
                            singleLine = true
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Rules",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { rules = rules + NewRuleState() }) {
                                Text("Add")
                            }
                        }
                    }

                    items(
                        items = rules,
                        key = { it.id }
                    ) { rule ->
                        RuleEditor(
                            rule = rule,
                            onRuleChange = { updated ->
                                rules = rules.map { existing ->
                                    if (existing.id == updated.id) updated else existing
                                }
                            },
                            onRemove = {
                                rules = rules.filterNot { it.id == rule.id }
                                    .ifEmpty { listOf(NewRuleState()) }
                            }
                        )
                    }

                    item {
                        Text(
                            text = "Apps",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    items(
                        items = apps,
                        key = { it.packageName.value }
                    ) { app ->
                        AppSelectionRow(
                            app = app,
                            selected = selectedApps.contains(app.packageName),
                            onSelectedChange = { selected ->
                                selectedApps = if (selected) {
                                    selectedApps + app.packageName
                                } else {
                                    selectedApps - app.packageName
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        enabled = name.isNotBlank() && selectedApps.isNotEmpty() && rules.all { it.isValid() },
                        onClick = {
                            onSubmit(
                                BlockGroup(
                                    id = blockGroup?.id ?: BlockGroupID(UUID.randomUUID()),
                                    name = name.trim(),
                                    disabled = blockGroup?.disabled ?: false,
                                    apps = selectedApps.toList(),
                                    rules = rules.map { it.toBlockRule() }
                                )
                            )
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSelectionRow(
    app: App,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectedChange(!selected) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = onSelectedChange
        )
        AppIcon(app.icon)
        Text(
            text = app.name,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RuleEditor(
    rule: NewRuleState,
    onRuleChange: (NewRuleState) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlockDayOfWeek.entries.forEach { day ->
                    Row(
                        modifier = Modifier.clickable {
                            onRuleChange(rule.toggleDay(day))
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rule.days.contains(day),
                            onCheckedChange = { onRuleChange(rule.toggleDay(day)) }
                        )
                        Text(day.name.take(3))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeField(
                    modifier = Modifier.weight(1f),
                    label = "Start",
                    value = rule.startTime,
                    onValueChange = { onRuleChange(rule.copy(startTime = it)) }
                )
                TimeField(
                    modifier = Modifier.weight(1f),
                    label = "End",
                    value = rule.endTime,
                    onValueChange = { onRuleChange(rule.copy(endTime = it)) }
                )
            }

            TextButton(onClick = onRemove) {
                Text("Remove rule")
            }
        }
    }
}

@Composable
private fun TimeField(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        placeholder = { Text("09:00") }
    )
}

private data class NewRuleState(
    val id: String = UUID.randomUUID().toString(),
    val days: Set<BlockDayOfWeek> = BlockDayOfWeek.entries.toSet(),
    val startTime: String = "09:00",
    val endTime: String = "17:00",
    val existingRuleID: BlockRuleID? = null
) {
    constructor(blockRule: BlockRule) : this(
        id = blockRule.id.value.toString(),
        days = blockRule.days,
        startTime = blockRule.startTime.toInputString(),
        endTime = blockRule.endTime.toInputString(),
        existingRuleID = blockRule.id
    )

    fun isValid(): Boolean {
        val start = startTime.toBlockTimeOrNull()
        val end = endTime.toBlockTimeOrNull()

        return days.isNotEmpty() && start != null && end != null && start <= end
    }

    fun toBlockRule(): BlockRule {
        return BlockRule(
            id = existingRuleID ?: BlockRuleID(UUID.randomUUID()),
            days = days,
            startTime = requireNotNull(startTime.toBlockTimeOrNull()),
            endTime = requireNotNull(endTime.toBlockTimeOrNull())
        )
    }

    fun toggleDay(day: BlockDayOfWeek): NewRuleState {
        return copy(
            days = if (days.contains(day)) {
                days - day
            } else {
                days + day
            }
        )
    }
}

private fun String.toBlockTimeOrNull(): BlockTime? {
    val parts = split(":")
    if (parts.size !in 2..3) return null

    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    val second = parts.getOrNull(2)?.toIntOrNull() ?: 0

    return runCatching {
        BlockTime(
            hour = hour,
            minute = minute,
            second = second
        )
    }.getOrNull()
}

private fun BlockTime.toInputString(): String {
    return "${hour.toPaddedString()}:${minute.toPaddedString()}:${second.toPaddedString()}"
}

private fun Int.toPaddedString(): String {
    return toString().padStart(2, '0')
}
