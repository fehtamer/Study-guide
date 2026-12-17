package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.QuestCategory
import com.example.data.QuestDifficulty
import com.example.data.QuestEntity
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.RpgCard
import com.example.ui.theme.StudyQuestThemeExtras

@Composable
fun QuestsScreen(
    quests: List<QuestEntity>,
    onToggleQuest: (QuestEntity) -> Unit,
    onSaveQuest: (QuestEntity?, String, QuestCategory, QuestDifficulty, Boolean) -> Unit,
    onDeleteQuest: (QuestEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    var selectedCategory by remember { mutableStateOf<QuestCategory?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingQuest by remember { mutableStateOf<QuestEntity?>(null) }

    val filteredQuests = remember(quests, selectedCategory) {
        if (selectedCategory == null) quests
        else quests.filter { QuestCategory.fromString(it.category) == selectedCategory }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingQuest = null
                    editorOpen = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_quest_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create new quest")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Quest Log",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${quests.count { it.isCompletedToday }} of ${quests.size} completed today",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = colors.xpGlow
                    )
                )
                QuestCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = colors.xpGlow
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredQuests.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No quests in this filter yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap + to add a daily habit or study task.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredQuests, key = { it.id }) { quest ->
                        QuestItemCard(
                            quest = quest,
                            onToggle = { onToggleQuest(quest) },
                            onEdit = {
                                editingQuest = quest
                                editorOpen = true
                            },
                            onDelete = { onDeleteQuest(quest) }
                        )
                    }
                }
            }
        }
    }

    if (editorOpen) {
        QuestEditorDialog(
            initialQuest = editingQuest,
            onDismiss = { editorOpen = false },
            onConfirm = { title, category, difficulty, isDaily ->
                onSaveQuest(editingQuest, title, category, difficulty, isDaily)
                editorOpen = false
            }
        )
    }
}

@Composable
private fun QuestItemCard(
    quest: QuestEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = StudyQuestThemeExtras.colors
    val category = QuestCategory.fromString(quest.category)
    val difficulty = QuestDifficulty.fromString(quest.difficulty)
    val borderColor = if (quest.isCompletedToday) {
        colors.xpGlow.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    RpgCard(
        borderColor = borderColor,
        modifier = Modifier
            .alpha(if (quest.isCompletedToday) 0.78f else 1f)
            .testTag("quest_card_${quest.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 48dp accessible check toggle
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggle)
                    .padding(4.dp)
                    .testTag("quest_checkbox_${quest.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (quest.isCompletedToday) colors.xpGlow
                            else MaterialTheme.colorScheme.background
                        )
                        .border(
                            width = 2.dp,
                            color = if (quest.isCompletedToday) colors.xpGlow else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (quest.isCompletedToday) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (quest.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryBadge(category = category)
                    DifficultyBadge(difficulty = difficulty)
                    if (quest.isDailyRecurring) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = "Daily recurring",
                                tint = colors.textMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Daily",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }
                Text(
                    text = "+${difficulty.baseXp} XP • +${difficulty.baseCoins} Coins",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.xpGlow
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_quest_${quest.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit quest",
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_quest_${quest.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete quest",
                    tint = colors.danger,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun QuestEditorDialog(
    initialQuest: QuestEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, QuestCategory, QuestDifficulty, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initialQuest?.title ?: "") }
    var category by remember {
        mutableStateOf(
            initialQuest?.let { QuestCategory.fromString(it.category) } ?: QuestCategory.STUDY
        )
    }
    var difficulty by remember {
        mutableStateOf(
            initialQuest?.let { QuestDifficulty.fromString(it.difficulty) } ?: QuestDifficulty.MEDIUM
        )
    }
    var isDaily by remember { mutableStateOf(initialQuest?.isDailyRecurring ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialQuest == null) "New Quest" else "Edit Quest")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Quest Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quest_title_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }

                Text("Difficulty & Reward", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            label = { Text("${diff.displayName} (${diff.baseXp} XP)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Recurring", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isDaily) "Resets automatically each day" else "One-time quest",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudyQuestThemeExtras.colors.textMuted
                        )
                    }
                    Switch(
                        checked = isDaily,
                        onCheckedChange = { isDaily = it },
                        modifier = Modifier.testTag("quest_daily_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, category, difficulty, isDaily) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_quest_button")
            ) {
                Text(if (initialQuest == null) "Create" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
