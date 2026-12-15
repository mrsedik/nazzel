package com.mrsedik.nazzel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrsedik.nazzel.core.DownloadJob
import com.mrsedik.nazzel.core.DownloadRepo
import com.mrsedik.nazzel.core.DownloadService
import com.mrsedik.nazzel.core.JobStatus

@Composable
fun DownloadsScreen() {
    val jobs by DownloadRepo.jobs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "التحميلات",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (jobs.any { it.status == JobStatus.DONE || it.status == JobStatus.FAILED || it.status == JobStatus.CANCELED }) {
                TextButton(onClick = { DownloadRepo.clearFinished() }) {
                    Text("مسح المنتهي")
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (jobs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "مفيش تحميلات لسه.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(jobs, key = { it.id }) { job ->
                    JobCard(job)
                }
            }
        }
    }
}

@Composable
private fun JobCard(job: DownloadJob) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText(job),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when (job.status) {
                    JobStatus.RUNNING, JobStatus.QUEUED -> IconButton(
                        onClick = { DownloadService.cancel(job.id) }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "إلغاء")
                    }

                    JobStatus.DONE -> IconButton(
                        onClick = {
                            val uri = job.savedUri
                            if (uri != null) openSavedUri(context, uri) else job.filePath?.let { openDownloadedFile(context, it) }
                        }
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "فتح")
                    }

                    else -> IconButton(
                        onClick = { DownloadRepo.remove(job.id) }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف")
                    }
                }
            }

            if (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = job.progress,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            (job.savedLocation ?: job.filePath)?.let { path ->
                Text(
                    text = if (job.savedLocation != null) "اتحفظ في: " + job.savedLocation else path,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun statusText(job: DownloadJob): String = when (job.status) {
    JobStatus.QUEUED -> "في الانتظار"
    JobStatus.RUNNING -> "بيحمّل " + (job.progress * 100).toInt() + "%"
    JobStatus.DONE -> "خلص"
    JobStatus.FAILED -> "فشل: " + (job.error ?: "")
    JobStatus.CANCELED -> "اتلغى"
}
