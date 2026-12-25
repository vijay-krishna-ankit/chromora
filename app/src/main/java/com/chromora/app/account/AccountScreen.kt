package com.chromora.app.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chromora.app.ActionButton
import com.chromora.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun AccountSection(model: AccountViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var savedKey by remember { mutableStateOf<String?>(null) }
    val verifiedLabel by produceState<String?>(initialValue = null, state.verifiedAt) {
        value = state.verifiedAt?.let { timestamp -> withContext(Dispatchers.Default) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
        } }
    }
    LaunchedEffect(state.connected, state.verifiedAt) {
        if (state.connected) {
            try { savedKey = model.readVerifiedKey() ?: throw IllegalStateException("Missing saved key") }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { savedKey = null; model.savedKeyReadFailed() }
        } else savedKey = null
    }
    AccountContent(state, savedKey, verifiedLabel, model::verify, model::recheck, model::remove,
        model::clearVerificationError, onOpenSettings = {
            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wallhaven.cc/settings/account"))) }
            catch (_: Exception) { model.message("No browser is available to open Wallhaven settings.") }
        })
}

@Composable
internal fun AccountContent(state: AccountState, savedKey: String?, verifiedLabel: String?,
    onVerify: (String) -> Unit, onRecheck: () -> Unit, onRemove: () -> Unit,
    onClearError: () -> Unit, onOpenSettings: () -> Unit) {
    var key by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var helpExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.connected) { if (state.connected) { key = ""; showKey = false } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccountStatusCard(state, verifiedLabel)
        AccountCard {
            Text("Wallhaven API key", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = if (state.connected) savedKey.orEmpty() else key,
                onValueChange = { key = it; onClearError() },
                enabled = !state.connected && !state.busy,
                modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                label = { Text("API key") }, isError = state.verificationError,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") } }
            )
            if (state.connected) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionButton(enabled = !state.busy, onClick = onRecheck) { Text(if (state.busy) "Checking…" else "Recheck key") }
                    ActionButton(enabled = !state.busy, onClick = { onRemove(); key = ""; showKey = false }) { Text("Remove key") }
                }
            } else {
                Button(enabled = !state.busy && key.isNotBlank(), onClick = { onVerify(key) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.busy) "Verifying…" else "Verify and save")
                }
                if (state.stored || state.message?.startsWith("Could not read") == true) {
                    ActionButton(enabled = !state.busy, onClick = { onRemove(); key = ""; showKey = false }) { Text("Remove key") }
                }
            }
            state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium,
                color = if (state.verificationError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) }
        }
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth().clickable { helpExpanded = !helpExpanded }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text(if (helpExpanded) "Hide key instructions" else "How to get your key", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Text(if (helpExpanded) "−" else "+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (helpExpanded) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Open Wallhaven account settings and sign in.\n2. Find and copy your API key.\n3. Return here, paste it, then verify and save.", style = MaterialTheme.typography.bodyMedium)
                    ActionButton(onClick = onOpenSettings) { Text("Open Wallhaven settings") }
                }
            }
        }
        AccountCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(painterResource(R.drawable.ic_privacy), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Your key stays private", style = MaterialTheme.typography.titleSmall)
                    Text("Your key is encrypted on this device and is only sent to Wallhaven. It is not included in backups.", style = MaterialTheme.typography.bodySmall)
                    Text("NSFW remains off until you explicitly enable it in Filters.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AccountCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
internal fun AccountStatusCard(state: AccountState, verifiedLabel: String?) {
    val attention = state.verificationError || (!state.connected && state.stored)
    val title = if (attention) { if (state.verificationError) "Key needs attention" else "Saved key needs attention" }
        else if (state.connected) "Connected" else "Not connected"
    val detail = when {
        attention -> "Check your key or try again."
        state.connected && verifiedLabel != null -> "Verified $verifiedLabel"
        state.connected -> "Your Wallhaven account is connected."
        else -> "You can optionally connect your Wallhaven account with an API key."
    }
    val color = if (attention) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val contentColor = if (attention) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Surface(shape = RoundedCornerShape(24.dp), color = color, contentColor = contentColor, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = contentColor.copy(alpha = 0.10f)) {
                Icon(painterResource(if (attention) R.drawable.ic_error else if (state.connected) R.drawable.ic_privacy else R.drawable.ic_account),
                    contentDescription = null, tint = contentColor, modifier = Modifier.padding(14.dp).size(26.dp))
            }
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(detail, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}
