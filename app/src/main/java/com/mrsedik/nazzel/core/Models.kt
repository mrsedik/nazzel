package com.mrsedik.nazzel.core

enum class FormatKind { VIDEO, AUDIO, IMAGE }

data class MediaFormat(
    val id: String,
    val label: String,
    val ext: String,
    val kind: FormatKind,
    val sizeBytes: Long?,
    val selector: String
)

data class MediaInfo(
    val url: String,
    val title: String,
    val uploader: String?,
    val thumbnail: String?,
    val durationSec: Int?,
    val formats: List<MediaFormat>
)

enum class JobStatus { QUEUED, RUNNING, DONE, FAILED, CANCELED }

data class DownloadJob(
    val id: String,
    val title: String,
    val url: String,
    val formatLabel: String,
    val progress: Float = 0f,
    val status: JobStatus = JobStatus.QUEUED,
    val filePath: String? = null,
    val savedUri: String? = null,
    val savedLocation: String? = null,
    val error: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
