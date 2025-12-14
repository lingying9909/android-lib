package com.ling.solow.manager.download

sealed class DownloadState {
    object Idle : DownloadState()
    data class Downloading(val progress: Long, val total: Long) : DownloadState()
    object Paused : DownloadState()
    object Canceled : DownloadState()
    data class  Completed(val savePath: String) : DownloadState()
    data class Failed(val e: Exception) : DownloadState()
}