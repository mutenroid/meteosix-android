package com.mutenroid.meteosix.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.data.WeatherData
import com.mutenroid.meteosix.domain.DayForecast
import com.mutenroid.meteosix.domain.ForecastFormat
import com.mutenroid.meteosix.domain.ForecastPoint
import com.mutenroid.meteosix.domain.SkyCatalog
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.location.formatPlace

@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    onOpenCities: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val current = state) {
                is WeatherUiState.Loading -> LoadingContent()
                is WeatherUiState.Error -> StateMessage(
                    title = stringResource(R.string.weather_error),
                    body = current.message,
                    action = stringResource(R.string.weather_retry),
                    onAction = viewModel::refresh,
                )

                is WeatherUiState.Empty -> StateMessage(
                    title = stringResource(R.string.weather_empty),
                    body = "",
                    action = stringResource(R.string.weather_retry),
                    onAction = viewModel::refresh,
                )

                is WeatherUiState.Success -> WeatherContent(
                    data = current.data,
                    onRefresh = viewModel::refresh,
                    onOpenCities = onOpenCities,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun WeatherContent(
    data: WeatherData,
    onRefresh: () -> Unit,
    onOpenCities: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            NavigationRow(
                onOpenCities = onOpenCities,
                onOpenSettings = onOpenSettings,
            )
        }
        item { WeatherHeader(data, onRefresh) }
        item { CurrentWeatherCard(data) }
        item { HourlySection(data) }
        item { DailySection(data) }
        item {
            Text(
                text = stringResource(R.string.weather_source),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeatherHeader(data: WeatherData, onRefresh: () -> Unit) {
    val name = formatPlace(
        data.forecast.place.name,
        data.forecast.place.municipality,
    ).ifBlank { stringResource(R.string.app_name) }
    val updated = updatedLabel(data.updatedAt)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(
                    R.string.weather_updated,
                    updated,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (data.demo) {
                Text(
                    text = stringResource(R.string.weather_demo),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            if (data.fromCache) {
                Text(
                    text = stringResource(R.string.weather_offline),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        TextButton(onClick = onRefresh) {
            Text(stringResource(R.string.weather_refresh))
        }
    }
}

@Composable
private fun updatedLabel(epochMillis: Long): String {
    val minutes = ((System.currentTimeMillis() - epochMillis).coerceAtLeast(0L) / 60_000L).toInt()
    return when {
        minutes < 1 -> stringResource(R.string.updated_now)
        minutes < 60 -> stringResource(R.string.updated_minutes, minutes)
        minutes < 1_440 -> stringResource(R.string.updated_hours, minutes / 60)
        else -> stringResource(R.string.updated_more_than_day)
    }
}

@Composable
private fun NavigationRow(
    onOpenCities: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(onClick = onOpenCities) {
            Text(stringResource(R.string.weather_cities))
        }
        TextButton(onClick = onOpenSettings) {
            Text(stringResource(R.string.weather_settings))
        }
    }
}

@Composable
private fun CurrentWeatherCard(data: WeatherData) {
    val current = data.forecast.current
    val isNight = ForecastFormat.isNight(current.epochSeconds, data.solar)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIcon(
                    state = current.sky,
                    isNight = isNight,
                    modifier = Modifier.size(88.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = ForecastFormat.temperature(current.temperature),
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Text(
                        text = stringResource(skyLabelRes(current.sky)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = ForecastFormat.wind(
                            current.windSpeed,
                            current.windDirection,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Detail(
                    label = stringResource(R.string.weather_humidity),
                    value = ForecastFormat.humidity(current.humidity),
                    modifier = Modifier.weight(1f),
                )
                Detail(
                    label = stringResource(R.string.weather_pressure),
                    value = ForecastFormat.pressure(current.pressure),
                    modifier = Modifier.weight(1f),
                )
                Detail(
                    label = stringResource(R.string.weather_precipitation),
                    value = ForecastFormat.precipitation(current.precipitation),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Detail(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = MaterialTheme.typography.titleSmall)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HourlySection(data: WeatherData) {
    var page by rememberSaveable { mutableStateOf(0) }
    val pages = ((data.forecast.hours.size + 7) / 8).coerceAtLeast(1)
    val safePage = page.coerceIn(0, pages - 1)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.weather_next_hours),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { page = (safePage - 1).coerceAtLeast(0) },
                enabled = safePage > 0,
            ) {
                Text("‹")
            }
            Text(
                text = "${safePage + 1}/$pages",
                style = MaterialTheme.typography.labelMedium,
            )
            TextButton(
                onClick = { page = (safePage + 1).coerceAtMost(pages - 1) },
                enabled = safePage < pages - 1,
            ) {
                Text("›")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            data.forecast.hours
                .drop(safePage * 8)
                .take(8)
                .forEach { point ->
                    HourItem(
                        point = point,
                        solar = data.solar,
                        modifier = Modifier.weight(1f),
                    )
                }
        }
    }
}

@Composable
private fun HourItem(
    point: ForecastPoint,
    solar: Map<String, SolarDay>,
    modifier: Modifier = Modifier,
) {
    val isNight = ForecastFormat.isNight(point.epochSeconds, solar)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = ForecastFormat.hour(point.epochSeconds),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
        WeatherIcon(
            state = point.sky,
            isNight = isNight,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = ForecastFormat.temperature(point.temperature),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
        )
        if (ForecastFormat.isTomorrow(point.epochSeconds)) {
            Text(
                text = stringResource(R.string.weather_tomorrow),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun DailySection(data: WeatherData) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.weather_next_days),
            style = MaterialTheme.typography.titleMedium,
        )
        data.forecast.days.take(4).forEach { day ->
            DailyRow(day)
        }
    }
}

@Composable
private fun DailyRow(day: DayForecast) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = ForecastFormat.dayLabel(
                day.epochSeconds,
                todayLabel = stringResource(R.string.today),
                tomorrowLabel = stringResource(R.string.tomorrow),
            ),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        WeatherIcon(
            state = day.sky,
            isNight = false,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = ForecastFormat.precipitation(day.precipitation),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(76.dp),
        )
        Text(
            text = "${ForecastFormat.temperature(day.temperatureMin)} / " +
                ForecastFormat.temperature(day.temperatureMax),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(84.dp),
        )
    }
}

@Composable
private fun WeatherIcon(
    state: String?,
    isNight: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = painterResource(
            weatherIcon(SkyCatalog.iconName(state, isNight)),
        ),
        contentDescription = stringResource(skyLabelRes(state)),
        modifier = modifier,
        tint = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun LoadingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.weather_loading),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun StateMessage(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (body.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAction) {
            Text(action)
        }
    }
}
