package com.litedirts.launcher.core.storage

import com.litedirts.launcher.core.model.InstallProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DownloadTaskStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadTask(
    val id: String,
    val title: String,
    val category: String,
    val status: DownloadTaskStatus = DownloadTaskStatus.QUEUED,
    val progress: InstallProgress = InstallProgress("Queued", 0, 1, title),
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

class DownloadQueueManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class QueuedWork(
        val taskId: String,
        val executor: suspend (isPaused: () -> Boolean, onProgress: (InstallProgress) -> Unit) -> Result<Any?>
    )

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _activeProgress = MutableStateFlow<InstallProgress?>(null)
    val activeProgress: StateFlow<InstallProgress?> = _activeProgress.asStateFlow()

    private val workMap = LinkedHashMap<String, QueuedWork>()
    private val pausedIds = mutableSetOf<String>()
    private var currentJob: Job? = null
    private var currentTaskId: String? = null

    @Synchronized
    fun enqueue(
        id: String,
        title: String,
        category: String,
        executor: suspend (isPaused: () -> Boolean, onProgress: (InstallProgress) -> Unit) -> Result<Any?>
    ): DownloadTask {
        val existing = _tasks.value.firstOrNull { it.id == id && (it.status == DownloadTaskStatus.QUEUED || it.status == DownloadTaskStatus.RUNNING || it.status == DownloadTaskStatus.PAUSED) }
        if (existing != null) return existing

        val task = DownloadTask(id = id, title = title, category = category)
        workMap[id] = QueuedWork(id, executor)
        _tasks.update { list -> list.filterNot { it.id == id } + task }
        pumpQueueIfIdle()
        return task
    }

    @Synchronized
    fun pauseTask(taskId: String) {
        pausedIds.add(taskId)
        updateTask(taskId) { it.copy(status = DownloadTaskStatus.PAUSED) }
    }

    @Synchronized
    fun resumeTask(taskId: String) {
        pausedIds.remove(taskId)
        val existing = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (existing.status == DownloadTaskStatus.PAUSED) {
            updateTask(taskId) {
                it.copy(status = if (currentTaskId == taskId) DownloadTaskStatus.RUNNING else DownloadTaskStatus.QUEUED)
            }
        }
        pumpQueueIfIdle()
    }

    @Synchronized
    fun cancelTask(taskId: String) {
        pausedIds.remove(taskId)
        if (currentTaskId == taskId) {
            currentJob?.cancel()
            currentJob = null
            currentTaskId = null
            _activeProgress.value = null
        }
        updateTask(taskId) {
            it.copy(
                status = DownloadTaskStatus.CANCELLED,
                errorMessage = "Cancelled by user"
            )
        }
        pumpQueueIfIdle()
    }

    @Synchronized
    fun retryTask(taskId: String) {
        if (!workMap.containsKey(taskId)) return
        pausedIds.remove(taskId)
        updateTask(taskId) {
            it.copy(
                status = DownloadTaskStatus.QUEUED,
                errorMessage = null,
                progress = InstallProgress("Queued for retry", 0, 1, it.title)
            )
        }
        pumpQueueIfIdle()
    }

    @Synchronized
    fun clearFinished() {
        _tasks.update { list ->
            list.filter {
                it.status == DownloadTaskStatus.QUEUED ||
                    it.status == DownloadTaskStatus.RUNNING ||
                    it.status == DownloadTaskStatus.PAUSED
            }
        }
    }

    @Synchronized
    private fun pumpQueueIfIdle() {
        if (currentJob?.isActive == true) return
        val nextTask = _tasks.value.firstOrNull { it.status == DownloadTaskStatus.QUEUED } ?: run {
            _activeProgress.value = null
            return
        }
        val work = workMap[nextTask.id] ?: return

        currentTaskId = nextTask.id
        updateTask(nextTask.id) { it.copy(status = DownloadTaskStatus.RUNNING, errorMessage = null) }

        currentJob = scope.launch {
            try {
                val res = work.executor(
                    { pausedIds.contains(nextTask.id) },
                    { progress ->
                        _activeProgress.value = progress
                        updateTask(nextTask.id) { t ->
                            val st = if (pausedIds.contains(nextTask.id)) DownloadTaskStatus.PAUSED else DownloadTaskStatus.RUNNING
                            t.copy(status = st, progress = progress)
                        }
                    }
                )
                if (res.isSuccess) {
                    updateTask(nextTask.id) {
                        it.copy(
                            status = DownloadTaskStatus.COMPLETED,
                            progress = InstallProgress("Completed", 1, 1, it.title),
                            errorMessage = null
                        )
                    }
                } else {
                    val err = res.exceptionOrNull()?.message ?: "Download failed"
                    updateTask(nextTask.id) {
                        it.copy(status = DownloadTaskStatus.FAILED, errorMessage = err)
                    }
                }
            } catch (_: CancellationException) {
                updateTask(nextTask.id) {
                    it.copy(status = DownloadTaskStatus.CANCELLED, errorMessage = "Cancelled")
                }
            } finally {
                synchronized(this@DownloadQueueManager) {
                    pausedIds.remove(nextTask.id)
                    currentJob = null
                    currentTaskId = null
                    _activeProgress.value = null
                    pumpQueueIfIdle()
                }
            }
        }
    }

    private fun updateTask(id: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }
}
