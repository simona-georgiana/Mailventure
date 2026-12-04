package com.mailventure.app.ui.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mailventure.app.data.Cities
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.model.City

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerSheet(
    title: String,
    selected: City?,
    onSelect: (City) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val results = remember(query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            Cities.all
        } else {
            Cities.all.filter { city ->
                city.name.contains(trimmed, ignoreCase = true) ||
                    city.country.contains(trimmed, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MvColors.Paper,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            SectionLabel(title)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Choose a city",
                style = MaterialTheme.typography.headlineMedium,
                color = MvColors.Ink,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Search cities or countries",
                        color = MvColors.InkSoft,
                    )
                },
                leadingIcon = {
                    MvIcon(
                        kind = MvIconKind.SEARCH,
                        size = 18.dp,
                        tint = MvColors.InkSoft,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MvColors.Terracotta,
                    unfocusedBorderColor = MvColors.SandDeep,
                    focusedContainerColor = MvColors.Paper,
                    unfocusedContainerColor = MvColors.Paper,
                    cursorColor = MvColors.Terracotta,
                ),
            )
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp),
            ) {
                items(results, key = { it.id }) { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(city) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(24.dp)) {
                            MvIcon(
                                kind = MvIconKind.PIN,
                                size = 17.dp,
                                tint = if (city == selected) {
                                    MvColors.Terracotta
                                } else {
                                    MvColors.InkSoft
                                },
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MvColors.Ink,
                            )
                            Text(
                                text = city.country,
                                style = MaterialTheme.typography.bodySmall,
                                color = MvColors.InkSoft,
                            )
                        }
                        if (city == selected) {
                            MvIcon(
                                kind = MvIconKind.CHECK,
                                size = 18.dp,
                                tint = MvColors.Terracotta,
                            )
                        }
                    }
                }

                if (results.isEmpty()) {
                    item {
                        Text(
                            text = "No cities found.",
                            modifier = Modifier.padding(vertical = 24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MvColors.InkSoft,
                        )
                    }
                }
            }
        }
    }
}
