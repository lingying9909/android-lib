package com.ling.solow.manager.download

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.ling.solow.manager.file.AgingFileManager
import com.ling.solow.manager.file.FileManagerFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Random
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DownloadManager : CoroutineScope by CoroutineScope(Dispatchers.IO + SupervisorJob()) {
    private val executor = Executors.newFixedThreadPool(3)

    private val queuingTaskMap = ConcurrentHashMap<String, Boolean>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)      // 连接超时
        .readTimeout(0, TimeUnit.SECONDS)         // 读取超时（重要！）
        .writeTimeout(30, TimeUnit.SECONDS)        // 写入超时
        .callTimeout(0, TimeUnit.SECONDS)        // 整个调用超时
        .retryOnConnectionFailure(true)     // 连接失败重试
        .build()

    private val _downloadStates = mutableStateMapOf<Int, DownloadState>()
    val downloadStates: SnapshotStateMap<Int, DownloadState> = _downloadStates

    companion object {
        private const val BUFFER_SIZE = 8192

        @Volatile
        private var instance: DownloadManager? = null

        fun getInstance(): DownloadManager {
            return instance ?: synchronized(this) {
                instance ?: DownloadManager().also { instance = it }
            }
        }
    }

    private lateinit var fileMgr: AgingFileManager

    private lateinit var download_dir: String
    private var max_size: Long = 0
    private var max_age: Int = 0

    fun init(download_dir: String, max_size: Long, max_age: Int) {
        this.max_size = max_size
        this.max_age = max_age

        launch {
            this@DownloadManager.download_dir = download_dir.ifEmpty { "/download" }
            fileMgr = FileManagerFactory.createAgingFileManager(download_dir, max_size, max_age)
        }
    }

    fun init(context: Context, max_size: Long, max_age: Int) {
        this.max_size = max_size
        this.max_age = max_age

        launch {
            this@DownloadManager.download_dir = context.filesDir.absolutePath + "/download"
            fileMgr = FileManagerFactory.createAgingFileManager(download_dir, max_size, max_age)
        }
    }

    fun init(context: Context) {
        launch {
            this@DownloadManager.download_dir = context.filesDir.absolutePath + "/download"
            fileMgr = FileManagerFactory.createAgingFileManager(download_dir, max_size, max_age)
        }
    }

    fun enqueue(task: DownloadTask) {
        if (queuingTaskMap[task.url] == true) {
            Timber.d("${task.url} is already in down queue. Ignore!")
            return
        } else {
            queuingTaskMap[task.url] = true
            Timber.d("submit task[${task.url}]")
        }

        executor.submit { download(task) }
    }

    fun clearTask(taskId: Int, filePath: String) {
        launch {
            _downloadStates.remove(taskId)

            File(filePath).apply {
                if (exists()){
                    // 删除旧文件
                    val result = delete()
                    Timber.d("Downloaded file($filePath) delete=$result")
                } else {
                    Timber.w("$filePath not exist.Ignore.")
                }
            }
        }
    }

    private fun download(task: DownloadTask) {
        Timber.d("start download task url=${task.url}")

        val request = Request.Builder().url(task.url)
            .addHeader("Connection", "keep-alive")
            .addHeader("Accept-Encoding", "identity")
            .build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: Call, e: IOException) {
                queuingTaskMap.remove(task.url)
                task.onError?.let { it(e) }
            }

            override fun onResponse(call: Call, response: Response) {
                queuingTaskMap.remove(task.url)
                if (!response.isSuccessful) {
                    task.onError?.let { it(IOException("${response.code} ${response.message} : Failed to download ${task.url}")) }
                    return
                }

                task.onResponseSuccessful?.let { it() }

                var saveName: String? = task.fileName
                if (saveName.isNullOrBlank()) {
                    saveName =
                        response.header("Content-Disposition")?.substringAfter("filename=")
                            ?.replace("\"", "")
                    if (saveName?.isNotBlank() == true) {
                        task.fileName = saveName
                    }
                }
                if (saveName.isNullOrBlank()) {
                    saveName = "${Random().nextLong()}.apk"
                    task.fileName = saveName
                }

                val downloadFile = File(download_dir, "${saveName}.tmp")
                val body = response.body
                val contentLength = body.contentLength()
                val inputStream = body.byteStream()
                val outputStream = FileOutputStream(downloadFile)

                try {
                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int
                    var totalRead: Long = 0

                    _downloadStates[task.id] = DownloadState.Downloading(0, contentLength)
                    task.onProgress?.let { it(0, contentLength) }

                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
//                        val progress = ((totalRead * 100) / contentLength).toInt()
                        _downloadStates[task.id] =
                            DownloadState.Downloading(totalRead, contentLength)
                        task.onProgress?.let { it(totalRead, contentLength) }
                    }

                    // 下载完成后改名
                    val destFile = File(download_dir, saveName).apply {
                        if (exists()) delete() // 删除旧文件
                    }
                    if (downloadFile.renameTo(destFile)) {
                        _downloadStates[task.id] = DownloadState.Completed(destFile.absolutePath)
                        task.onSuccess?.let { it(destFile.absolutePath) }
                    } else {
                        task.onError?.let { it(IOException("Failed to rename file")) }
                    }
                } catch (e: Exception) {
                    _downloadStates[task.id] = DownloadState.Failed(e)
                    task.onError?.let { it(e) }
                } finally {
                    inputStream.close()
                    outputStream.close()

                    fileMgr.processAging()
                }
            }
        })
    }
}


