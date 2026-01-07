package com.ling.solow.manager.download


data class DownloadTask(
    val id: Int,
    val url: String,
    var fileName: String,
    val onResponseSuccessful: (() ->Unit)? = null,
    val onProgress: ((Long, Long) -> Unit)? = null,
    val onSuccess: ((filePath: String) -> Unit)? = null,
    val onError: ((Throwable) -> Unit)? = null
)