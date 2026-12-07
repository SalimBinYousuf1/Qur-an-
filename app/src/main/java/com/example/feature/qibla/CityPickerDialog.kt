package com.example.feature.qibla

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.quran.CityEntity
import com.example.data.quran.QuranRepository
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun CityPickerDialog(
    quranRepository: QuranRepository,
    onUseDeviceLocation: () -> Unit,
    onSelectCity: (CityEntity) -> Unit,
    onDismiss: () -> Unit,
    subtitleMessage: String? = null
) {
    val colors = LocalQuranColors.current
    var query by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf<List<CityEntity>>(emptyList()) }

    LaunchedEffect(query) {
        cities = quranRepository.searchCities(query)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = stringResource(R.string.welcome_choose_city),
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                if (subtitleMessage != null) {
                    Text(
                        text = subtitleMessage,
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onUseDeviceLocation)
                        .padding(vertical = 10.dp)
                        .testTag("city_picker_use_location"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.welcome_allow_location),
                        style = QuranTypographyTokens.Label,
                        color = colors.primary
                    )
                }
                HorizontalDivider(color = colors.divider)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search city…", color = colors.textTertiary) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedContainerColor = colors.paper,
                        unfocusedContainerColor = colors.paper,
                        cursorColor = colors.primary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.divider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(cities, key = { it.id }) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCity(city) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.name,
                                style = QuranTypographyTokens.Body,
                                color = colors.textPrimary
                            )
                            Text(
                                text = city.country,
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = colors.textSecondary)
            }
        }
    )
}
