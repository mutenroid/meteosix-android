package com.mutenroid.meteosix.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.widget.requestPinWeatherWidget
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    factory: AppViewModelFactory,
    onBack: () -> Unit,
    onFirstSteps: () -> Unit,
) {
    val viewModel: SettingsViewModel = viewModel(factory = factory)
    BackHandler(onBack = onBack)

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val validating by viewModel.validating.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var apiKey by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setFollowLocation(granted)
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        val current = settings
        if (current == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        var days by remember(current.forecastDays) {
            mutableFloatStateOf(current.forecastDays.toFloat())
        }
        var refresh by remember(current.refreshMinutes) {
            mutableFloatStateOf(current.refreshMinutes.toFloat())
        }
        val permissionGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("‹") }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.settings_api_key),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            item {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.settings_api_key_hint)) },
                    singleLine = true,
                    visualTransformation = if (showKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(
                                stringResource(
                                    if (showKey) {
                                        R.string.settings_hide_key
                                    } else {
                                        R.string.settings_show_key
                                    },
                                ),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            viewModel.saveApiKey(apiKey)
                            apiKey = ""
                        },
                        enabled = apiKey.isNotBlank() && !validating,
                    ) {
                        if (validating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.settings_save_key))
                        }
                    }
                    if (current.apiKey != null) {
                        TextButton(onClick = viewModel::clearApiKey) {
                            Text(stringResource(R.string.settings_delete_key))
                        }
                    }
                }
            }

            notice?.let { currentNotice ->
                item {
                    Text(
                        text = currentNotice.text,
                        color = if (currentNotice.isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            item {
                Text(
                    text = if (current.apiKey != null) {
                        stringResource(R.string.settings_key_configured)
                    } else {
                        stringResource(R.string.settings_key_missing)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Text(
                    text = stringResource(R.string.settings_key_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                SettingSwitch(
                    title = stringResource(R.string.settings_demo),
                    subtitle = stringResource(R.string.settings_demo_note),
                    checked = current.demoMode,
                    onCheckedChange = viewModel::setDemoMode,
                )
            }

            item {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "system" to R.string.theme_system,
                        "light" to R.string.theme_light,
                        "dark" to R.string.theme_dark,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = current.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }

            item {
                Text(
                    text = stringResource(
                        R.string.settings_days,
                        days.roundToInt(),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Slider(
                    value = days,
                    onValueChange = { days = it },
                    valueRange = 1f..7f,
                    steps = 5,
                    onValueChangeFinished = {
                        viewModel.setForecastDays(days.roundToInt())
                    },
                )
                Text(
                    text = stringResource(R.string.settings_days_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Text(
                    text = stringResource(
                        R.string.settings_refresh,
                        refresh.roundToInt(),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Slider(
                    value = refresh,
                    onValueChange = { refresh = it },
                    valueRange = 15f..240f,
                    steps = 14,
                    onValueChangeFinished = {
                        viewModel.setRefreshMinutes(refresh.roundToInt())
                    },
                )
                Text(
                    text = stringResource(R.string.settings_refresh_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                SettingSwitch(
                    title = stringResource(R.string.settings_follow),
                    subtitle = stringResource(R.string.settings_follow_note),
                    checked = current.followLocation,
                    onCheckedChange = { enabled ->
                        if (enabled && !permissionGranted) {
                            permissionLauncher.launch(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        } else {
                            viewModel.setFollowLocation(enabled)
                        }
                    },
                )
            }

            if (!permissionGranted && current.followLocation) {
                item {
                    Text(
                        text = stringResource(R.string.settings_permission_missing),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            item {
                TextButton(
                    onClick = { requestPinWeatherWidget(context) },
                ) {
                    Text(stringResource(R.string.widget_add))
                }
            }

            item {
                TextButton(onClick = onFirstSteps) {
                    Text(stringResource(R.string.settings_first_steps))
                }
            }

        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
