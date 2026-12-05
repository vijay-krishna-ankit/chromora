package com.chromora.app

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import com.chromora.app.viewer.DownloadedImage
import com.chromora.app.viewer.DownloadsViewModel
import com.chromora.app.viewer.downloadJobId
import com.chromora.app.viewer.DOWNLOAD_PROGRESS

@Composable
fun DownloadsScreen(onOpenWallpaper: (String) -> Unit, model: DownloadsViewModel = viewModel()) {
    val images by model.images.collectAsStateWithLifecycle()
    val jobs by model.jobs.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var toDelete by remember { mutableStateOf<DownloadedImage?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { model.refresh() }
    fun open(image: DownloadedImage, share: Boolean) {
        try {
            val intent = if (share) Intent(Intent.ACTION_SEND).setType(image.mime).putExtra(Intent.EXTRA_STREAM, image.uri)
                else Intent(Intent.ACTION_VIEW).setDataAndType(image.uri, image.mime)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData = ClipData.newRawUri("Wallpaper", image.uri)
            context.startActivity(Intent.createChooser(intent, if (share) "Share wallpaper" else "Open wallpaper"))
        } catch (_: Exception) { actionError = "No app could open this image." }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Downloads", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            IconButton(onClick = model::refresh) { Icon(painterResource(R.drawable.ic_refresh), contentDescription = "Refresh downloads") }
        }
        Text("Saved in your selected download folder", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp))
        (error ?: actionError)?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp)) }
        val visibleJobs = jobs.filter { it.state != WorkInfo.State.SUCCEEDED && it.state != WorkInfo.State.CANCELLED }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (images.isEmpty() && visibleJobs.isEmpty() && error == null) item { Text("Downloaded wallpapers will appear here.", modifier = Modifier.padding(16.dp)) }
            items(visibleJobs, key = { it.id.toString() }) { job ->
                val id = downloadJobId(job)
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(id?.let { "Wallpaper $it" } ?: "Wallpaper download", style = MaterialTheme.typography.titleSmall)
                        val progress = job.progress.getInt(DOWNLOAD_PROGRESS, -1)
                        Text(when (job.state) { WorkInfo.State.RUNNING -> if (progress >= 0) "Downloading $progress%" else "Downloading…"; WorkInfo.State.FAILED -> "Download failed"; else -> "Waiting for network or retry" })
                        if (job.state == WorkInfo.State.RUNNING) {
                            if (progress < 0) LinearProgressIndicator(Modifier.fillMaxWidth())
                            else LinearProgressIndicator(progress = { progress.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth())
                        }
                        if (job.state == WorkInfo.State.FAILED && id != null) TextButton(onClick = { onOpenWallpaper(id) }) { Text("Open wallpaper to retry") }
                        else TextButton(onClick = { model.cancel(job.id) }) { Text("Cancel download") }
                    }
                }
            }
            items(images, key = { it.uri.toString() }) { image ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(image.name, style = MaterialTheme.typography.titleSmall)
                        Text(if (image.size > 0) "${image.size / 1024} KB" else "Saved image", style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { open(image, false) }) { Text("Open") }
                            TextButton(onClick = { open(image, true) }) { Text("Share") }
                            TextButton(onClick = { toDelete = image }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
    toDelete?.let { image ->
        AlertDialog(onDismissRequest = { toDelete = null }, title = { Text("Delete downloaded image?") },
            text = { Text("${image.name} will be removed from this device.") },
            confirmButton = { TextButton(onClick = { model.delete(image); toDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } })
    }
}
