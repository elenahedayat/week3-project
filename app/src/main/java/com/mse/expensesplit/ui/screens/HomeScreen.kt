package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.components.SecondaryButton
import com.mse.expensesplit.ui.components.TextInput
import com.mse.expensesplit.ui.theme.Dimens
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme

/**
 * Home screen: list of groups. A group is a trip, flat-share, or any
 * set of people splitting expenses together. Tap a row to open it,
 * tap + to create a new group.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onGroupClick: (String) -> Unit
) {
    val groups = GroupStore.allGroups()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("گروه‌ها") })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true }
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New group")
            }
        }
    ) { padding ->
        if (groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No groups yet.\nTap the + button to create one.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(Dimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.ListItemSpacing)
            ) {
                items(groups, key = { it.id }) { group ->
                    GroupRow(group = group, onClick = { onGroupClick(group.id) })
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateGroupDialog(
            onConfirm = { name ->
                GroupStore.createGroup(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

/**
 * One row of the home list: a 64dp surface row with the group name and the
 * member/expense summary, matching the Figma `GroupRow` component.
 */
@Composable
fun GroupRow(
    group: Group,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.RowHeight)
                .padding(horizontal = Dimens.spacingMd),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${group.members.size} members · ${group.expenses.size} expenses",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreateGroupDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.847f) // 332dp at the 392dp reference viewport.
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingLg),
                horizontalAlignment = Alignment.CenterHorizontally,
                // TextInput already has an 8dp top inset for its floating label;
                // 8dp gaps keep the visible borders at Figma's 16dp spacing.
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                Text("New Group", style = MaterialTheme.typography.titleLarge)
                TextInput(
                    label = "Group name",
                    value = name,
                    onValueChange = { name = it },
                    // Keep the input's natural 64dp height (8dp label inset +
                    // 56dp box); the extra 8dp bottom padding makes the gap to
                    // the buttons 16dp as in the Figma dialog.
                    modifier = Modifier.padding(bottom = Dimens.spacingSm),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                ) {
                    SecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "Create",
                        onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Preview(name = "Home screen empty", showBackground = true)
@Composable
private fun HomeScreenEmptyPreview() {
    ExpenseSplitTheme {
        HomeScreen(onGroupClick = {})
    }
}

@Preview(name = "Group row")
@Composable
private fun GroupRowPreview() {
    ExpenseSplitTheme {
        GroupRow(
            group = Group(
                id = "1",
                name = "Northern trip",
                members = emptyList(),
                expenses = emptyList()
            ),
            onClick = {}
        )
    }
}
