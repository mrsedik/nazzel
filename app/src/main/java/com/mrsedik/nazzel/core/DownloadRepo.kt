package com.mrsedik.nazzel.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object DownloadRepo {

    private val _jobs = MutableStateFlow<List<DownloadJob>>(emptyList())
    val jobs = _jobs.asStateFlow()

    fun add(job: DownloadJob) {
        _jobs.value = listOf(job) + _jobs.value
    }

    fun update(id: String, block: (DownloadJob) -> DownloadJob) {
        _jobs.value = _jobs.value.map { if (it.id == id) block(it) else it }
    }

    fun remove(id: String) {
        _jobs.value = _jobs.value.filterNot { it.id == id }
    }

    fun clearFinished() {
        _jobs.value = _jobs.value.filter {
            it.status == JobStatus.QUEUED || it.status == JobStatus.RUNNING
        }
    }

    fun active(): Boolean = _jobs.value.any {
        it.status == JobStatus.QUEUED || it.status == JobStatus.RUNNING
    }
}
