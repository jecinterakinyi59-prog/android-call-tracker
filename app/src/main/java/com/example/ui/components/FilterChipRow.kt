package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CallTag
import com.example.data.model.CallType
import com.example.ui.viewmodel.DateRangeFilter

@Composable
fun FilterChipRow(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedType: CallType?,
    onSelectType: (CallType?) -> Unit,
    selectedTag: CallTag?,
    onSelectTag: (CallTag?) -> Unit,
    selectedDateRange: DateRangeFilter,
    onSelectDateRange: (DateRangeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Search text field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search by name, phone, or notes...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_call_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = "Filters",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 2.dp)
            )

            // Direction filters
            FilterChip(
                selected = selectedType == null,
                onClick = { onSelectType(null) },
                label = { Text("All Direction") },
                modifier = Modifier.testTag("filter_chip_all_types")
            )
            CallType.values().forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { onSelectType(if (selectedType == type) null else type) },
                    label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    modifier = Modifier.testTag("filter_chip_${type.name}")
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Date Range
            DateRangeFilter.values().forEach { range ->
                FilterChip(
                    selected = selectedDateRange == range,
                    onClick = { onSelectDateRange(range) },
                    label = { Text(range.label) }
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Tags
            CallTag.values().filter { it != CallTag.NONE }.forEach { tag ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { onSelectTag(if (selectedTag == tag) null else tag) },
                    label = { Text(tag.label) }
                )
            }
        }
    }
}
