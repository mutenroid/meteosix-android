package com.mutenroid.meteosix.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mutenroid.meteosix.R

@Composable
fun FirstStepsScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val subject = stringResource(R.string.first_steps_email_subject)
    val body = stringResource(R.string.first_steps_email_body)

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = onBack) { Text("‹") }
            Text(
                text = stringResource(R.string.first_steps_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.first_steps_body),
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(
                onClick = {
                    uriHandler.openUri(
                        "mailto:administracion-web.meteogalicia@xunta.gal" +
                            "?subject=${Uri.encode(subject)}" +
                            "&body=${Uri.encode(body)}",
                    )
                },
            ) {
                Text(stringResource(R.string.first_steps_request))
            }
            Text(
                text = stringResource(R.string.first_steps_where),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
