package com.mutenroid.meteosix.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mutenroid.meteosix.BuildConfig
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.data.WeatherData
import com.mutenroid.meteosix.domain.DayForecast
import com.mutenroid.meteosix.domain.ForecastFormat
import com.mutenroid.meteosix.domain.ForecastPoint
import com.mutenroid.meteosix.domain.MADRID
import com.mutenroid.meteosix.domain.SkyCatalog
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.location.formatPlace
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    locations: List<SavedLocation>,
    activeIndex: Int,
    followLocation: Boolean,
    onOpenCities: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val blocking = state is WeatherUiState.Loading || refreshing

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !blocking,
        drawerContent = {
            ModalDrawerSheet {
                LocationsDrawer(
                    locations = locations,
                    activeIndex = if (followLocation) -1 else activeIndex,
                    onSelect = { index ->
                        scope.launch { drawerState.close() }
                        viewModel.selectCity(index)
                    },
                    onManageLocations = {
                        scope.launch { drawerState.close() }
                        onOpenCities()
                    },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    },
                )
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(R.string.app_name)) },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_menu),
                                    contentDescription = stringResource(R.string.nav_menu),
                                )
                            }
                        },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (val current = state) {
                        is WeatherUiState.Loading -> Unit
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

                        is WeatherUiState.Success -> Crossfade(
                            targetState = current.data,
                            animationSpec = tween(durationMillis = 250),
                            label = "weather",
                        ) { data ->
                            WeatherContent(
                                data = data,
                                onRefresh = viewModel::refresh,
                                onSelectCity = viewModel::selectCity,
                            )
                        }
                    }
                }
            }
            if (blocking) {
                BlockingLoadingOverlay()
            }
        }
    }
}

@Composable
private fun LocationsDrawer(
    locations: List<SavedLocation>,
    activeIndex: Int,
    onSelect: (Int) -> Unit,
    onManageLocations: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_locations),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            if (locations.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.cities_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 28.dp),
                    )
                }
            } else {
                itemsIndexed(locations) { index, location ->
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = formatPlace(
                                    location.name,
                                    location.municipality,
                                ),
                            )
                        },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_place),
                                contentDescription = null,
                            )
                        },
                        selected = index == activeIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.padding(
                            NavigationDrawerItemDefaults.ItemPadding,
                        ),
                    )
                }
            }
            item {
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.cities_manage)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_location),
                            contentDescription = null,
                        )
                    },
                    selected = false,
                    onClick = onManageLocations,
                    modifier = Modifier.padding(
                        NavigationDrawerItemDefaults.ItemPadding,
                    ),
                )
            }
        }
        HorizontalDivider()
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.settings_title)) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                )
            },
            badge = {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            selected = false,
            onClick = onOpenSettings,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherContent(
    data: WeatherData,
    onRefresh: () -> Unit,
    onSelectCity: (Int) -> Unit,
) {
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    var dragAmount by remember { mutableFloatStateOf(0f) }

    PullToRefreshBox(
        // El indicador de pull-to-refresh se oculta: durante la carga manda
        // la capa bloqueante, que ya muestra un único spinner.
        isRefreshing = false,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(data.cities.size, data.activeIndex) {
                if (data.cities.size > 1) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAmount = 0f },
                        onHorizontalDrag = { _, amount -> dragAmount += amount },
                        onDragEnd = {
                            when {
                                dragAmount <= -threshold -> {
                                    onSelectCity(nextCityIndex(data))
                                }

                                dragAmount >= threshold -> {
                                    onSelectCity(previousCityIndex(data))
                                }
                            }
                            dragAmount = 0f
                        },
                        onDragCancel = { dragAmount = 0f },
                    )
                }
            },
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { WeatherHeader(data, onRefresh, onSelectCity) }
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
}

@Composable
private fun WeatherHeader(
    data: WeatherData,
    onRefresh: () -> Unit,
    onSelectCity: (Int) -> Unit,
) {
    val name = data.activeName?.takeIf { it.isNotBlank() }
        ?: formatPlace(
            data.forecast.place.name,
            data.forecast.place.municipality,
        ).ifBlank { stringResource(R.string.app_name) }
    val canSwitch = data.cities.size > 1

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        if (canSwitch) {
            TextButton(
                onClick = { onSelectCity(previousCityIndex(data)) },
            ) {
                Text("‹")
            }
            TextButton(
                onClick = { onSelectCity(nextCityIndex(data)) },
            ) {
                Text("›")
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = updatedLabel(data.updatedAt),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(onClick = onRefresh) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = stringResource(R.string.weather_refresh),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }

    if (data.demo) {
        Text(
            text = stringResource(R.string.weather_demo),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
    data.notice?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private fun previousCityIndex(data: WeatherData): Int {
    val size = data.cities.size
    if (size == 0) return -1
    val current = data.activeIndex
    return if (current !in 0 until size) size - 1 else (current - 1 + size) % size
}

private fun nextCityIndex(data: WeatherData): Int {
    val size = data.cities.size
    if (size == 0) return -1
    val current = data.activeIndex
    return if (current !in 0 until size) 0 else (current + 1) % size
}

private fun updatedLabel(epochMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(MADRID)
    val today = ZonedDateTime.now(MADRID).toLocalDate()
    val pattern = if (dateTime.toLocalDate() == today) {
        "HH:mm'h'"
    } else {
        "dd/MM HH:mm'h'"
    }
    return dateTime.format(DateTimeFormatter.ofPattern(pattern))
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.weather_next_hours),
            style = MaterialTheme.typography.titleMedium,
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(data.forecast.hours) { point ->
                HourItem(
                    point = point,
                    solar = data.solar,
                    modifier = Modifier.width(52.dp),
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
            text = "${ForecastFormat.temperature(day.temperatureMax)} / " +
                ForecastFormat.temperature(day.temperatureMin),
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
