package com.chromora.app

import android.content.Context
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource

/** Show each hint once after it is dismissed or its accessible snackbar duration expires. */
@Composable
internal fun DiscoveryHint(key: String, message: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("discovery_hints", Context.MODE_PRIVATE) }
    val host = remember(key) { SnackbarHostState() }
    LaunchedEffect(key) {
        if (!preferences.getBoolean(key, false)) {
            host.showSnackbar(message, withDismissAction = true, duration = SnackbarDuration.Long)
            preferences.edit().putBoolean(key, true).apply()
        }
    }
    SnackbarHost(host, modifier = modifier) { data ->
        Snackbar(shape = MaterialTheme.shapes.medium, dismissAction = {
            IconButton(onClick = { data.dismiss() }) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = "Dismiss hint")
            }
        }) { Text(data.visuals.message) }
    }
}
