package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CallRecord
import com.example.data.model.CallTag
import com.example.data.model.CallType
import com.example.ui.components.AddCallDialog
import com.example.ui.components.CallLogCard
import com.example.ui.components.EditCallDialog
import com.example.ui.components.FilterChipRow
import com.example.ui.components.HeroHeader
import com.example.ui.viewmodel.CallViewModel

@Composable
fun DashboardScreen(
    viewModel: CallViewModel,
    onNavigateToDetail: (CallRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredRecords by viewModel.filteredCallRecords.collectAsState()
    val stats by viewModel.callStats.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedType by viewModel.selectedTypeFilter.collectAsState()
    val selectedTag by viewModel.selectedTagFilter.collectAsState()
    val selectedDateRange by viewModel.selectedDateRange.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    var editingRecord by remember { mutableStateOf<CallRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_call")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log Manual Call")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 80.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero Banner Header
            item {
                HeroHeader(
                    stats = stats,
                    onSyncSystemLog = { viewModel.syncSystemCallLogs() },
                    onSeedSampleData = { viewModel.seedSampleData() },
                    onAddManualCall = { showAddDialog = true }
                )
            }

            // Filter and Search Row
            item {
                FilterChipRow(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.searchQuery.value = it },
                    selectedType = selectedType,
                    onSelectType = { viewModel.selectedTypeFilter.value = it },
                    selectedTag = selectedTag,
                    onSelectTag = { viewModel.selectedTagFilter.value = it },
                    selectedDateRange = selectedDateRange,
                    onSelectDateRange = { viewModel.selectedDateRange.value = it }
                )
            }

            // List Title
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Call History (${filteredRecords.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (selectedType != null || selectedTag != null || searchQuery.isNotBlank()) {
                        Text(
                            text = "Filtered Results",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Call Records List or Empty State
            if (filteredRecords.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneDisabled,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No call history found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try adjusting your search query, sync system call logs, or load sample entries.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.seedSampleData() }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Sample History")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredRecords,
                    key = { it.id }
                ) { record ->
                    CallLogCard(
                        record = record,
                        onClick = { onNavigateToDetail(record) },
                        onEditNote = { editingRecord = record },
                        onToggleBlock = { viewModel.toggleBlockNumber(record.phoneNumber, record.isBlocked) },
                        onToggleSpam = { viewModel.toggleSpamFlag(record.phoneNumber, record.isSpamFlagged) },
                        onDelete = { viewModel.deleteCallRecord(record.id) }
                    )
                }
            }
        }
    }

    // Edit Call Dialog
    editingRecord?.let { record ->
        EditCallDialog(
            record = record,
            onDismiss = { editingRecord = null },
            onSave = { note, tag, setReminder, reminderNote ->
                viewModel.updateCallNoteAndTag(record.id, note, tag)
                if (setReminder) {
                    viewModel.setFollowUpReminder(record.id, System.currentTimeMillis() + 86400000, reminderNote)
                } else {
                    viewModel.clearReminder(record.id)
                }
                editingRecord = null
            }
        )
    }

    // Add Call Dialog
    if (showAddDialog) {
        AddCallDialog(
            onDismiss = { showAddDialog = false },
            onSave = { phone, name, type, durationMins, note, tag ->
                viewModel.addManualCallRecord(phone, name, type, durationMins, note, tag)
                showAddDialog = false
            }
        )
    }
}
