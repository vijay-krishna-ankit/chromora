package com.chromora.app.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.chromora.app.R
import com.chromora.app.ActionButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun AccountSection(model: AccountViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var key by remember { mutableStateOf("") }
    var savedKey by remember { mutableStateOf<String?>(null) }
    var showKey by remember { mutableStateOf(false) }
    val verifiedLabel by produceState<String?>(initialValue = null, state.verifiedAt) {
        value = state.verifiedAt?.let { timestamp -> withContext(Dispatchers.Default) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
        } }
    }
    LaunchedEffect(state.connected, state.verifiedAt) {
        if (state.connected) {
            try {
                savedKey = model.readVerifiedKey() ?: throw IllegalStateException("Missing saved key")
                key = ""
                showKey = false
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { savedKey = null; model.savedKeyReadFailed() }
        } else {
            savedKey = null
            showKey = false
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (state.connected) "Connected" else if (state.stored) "Saved key needs attention" else "Optional account", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    if (state.connected && verifiedLabel != null) {
                        Text("Verified $verifiedLabel", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("A key can connect your Wallhaven account. NSFW remains off until you explicitly enable it in Filters.")
                    Text("API key", style = MaterialTheme.typography.titleSmall)
                    val verified = state.connected && !state.verificationError
                    val verifiedColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF7CDBA3) else Color(0xFF006D3B)
                    val defaultColors = OutlinedTextFieldDefaults.colors()
                    val fieldColors = if (verified) OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = verifiedColor, unfocusedBorderColor = verifiedColor,
                        disabledBorderColor = verifiedColor, disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) else if (state.connected && state.verificationError) OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.error, disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledLabelColor = MaterialTheme.colorScheme.error
                    ) else defaultColors
                    OutlinedTextField(value = if (state.connected) savedKey.orEmpty() else key,
                        onValueChange = { key = it; model.clearVerificationError() }, enabled = !state.connected && !state.busy,
                        modifier = Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                        label = { Text("Wallhaven API key") }, isError = state.verificationError, colors = fieldColors,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (state.verificationError) Icon(painterResource(R.drawable.ic_error), contentDescription = "Verification error", tint = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") }
                            }
                        })
                    if (state.connected) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionButton(enabled = !state.busy, onClick = model::recheck) { Text("Recheck key") }
                            ActionButton(enabled = !state.busy, onClick = { model.remove(); key = ""; showKey = false }) { Text("Remove key") }
                        }
                    } else {
                        Button(enabled = !state.busy && key.isNotBlank(), onClick = { model.verify(key) }) { Text(if (state.busy) "Verifying…" else "Verify and save") }
                        if (state.stored || state.message?.startsWith("Could not read") == true) {
                            ActionButton(enabled = !state.busy, onClick = { model.remove(); key = ""; showKey = false }) { Text("Remove key") }
                        }
                    }
                    state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (state.verificationError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) }
                    HorizontalDivider()
                    Text("How to get your key", style = MaterialTheme.typography.titleSmall)
                    Text("1. Open Wallhaven account settings and sign in.\n2. Find and copy your API key.\n3. Return here, paste it, then verify and save.")
                    ActionButton(onClick = {
                        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wallhaven.cc/settings/account"))) }
                        catch (_: Exception) { model.message("No browser is available to open Wallhaven settings.") }
                    }) { Text("Open Wallhaven settings") }
                    Text("Your key is encrypted on this device and is only sent to Wallhaven. It is not included in backups.", style = MaterialTheme.typography.bodySmall)
    }
}






