package com.mutenroid.meteosix.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.domain.Place
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.location.formatPlace

@Composable
fun CitiesScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onCitySelected: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val viewModel: CitiesViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val runSearch = {
        keyboard?.hide()
        focusManager.clearFocus()
        viewModel.search()
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("‹") }
                    Text(
                        text = stringResource(R.string.cities_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            if (!state.apiKeyConfigured || state.demoMode) {
                item {
                    Text(
                        text = stringResource(R.string.cities_no_key),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.cities_search_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                )
            }

            item {
                Button(
                    onClick = runSearch,
                    enabled = state.query.isNotBlank() && !state.searching,
                ) {
                    Text(
                        text = if (state.searching) {
                            stringResource(R.string.cities_searching)
                        } else {
                            stringResource(R.string.cities_search)
                        },
                    )
                }
            }

            state.notice?.let { notice ->
                item {
                    Text(
                        text = notice.text,
                        color = if (notice.isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (state.results.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.cities_results),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                itemsIndexed(state.results) { _, place ->
                    ResultRow(place = place, onAdd = { viewModel.add(place) })
                }
            }

            item {
                Text(
                    text = stringResource(R.string.cities_saved),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (state.cities.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.cities_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(state.cities) { index, city ->
                    CityRow(
                        city = city,
                        active = index == state.activeIndex,
                        onSelect = {
                            viewModel.select(index) { onCitySelected() }
                        },
                        onRemove = { viewModel.remove(index) },
                    )
                }
            }
        }
        if (state.searching) {
            BlockingLoadingOverlay()
        }
        }
    }
}

@Composable
private fun ResultRow(place: Place, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatPlace(place.name, place.municipality),
                style = MaterialTheme.typography.bodyLarge,
            )
            place.province?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onAdd) {
            Text(stringResource(R.string.cities_add))
        }
    }
}

@Composable
private fun CityRow(
    city: SavedLocation,
    active: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatPlace(city.name, city.municipality),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (active) {
                Text(
                    text = stringResource(R.string.cities_active),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        TextButton(onClick = onSelect) {
            Text(stringResource(R.string.cities_use))
        }
        TextButton(onClick = onRemove) {
            Text(
                text = stringResource(R.string.cities_delete),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.End,
            )
        }
    }
}
