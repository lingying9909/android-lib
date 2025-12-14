package com.ling.solow.baselib.peripherals.camera

import android.content.Context
import android.content.pm.PackageManager
import android.util.Range
import android.util.Size
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalLensFacing
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoOutput
import androidx.camera.video.VideoRecordEvent
import androidx.concurrent.futures.await
import androidx.core.util.Consumer
import androidx.lifecycle.LifecycleOwner
import com.ling.solow.BuildConfig
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.io.File
import java.util.EnumMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

//typealias OnImageAnalyzerBuild = (imageAnalyzer: ImageAnalysis) -> Unit

class CameraXHelper {
    companion object {
        private const val RATIO_4_3_VALUE = 4.0 / 3.0
        private const val RATIO_16_9_VALUE = 16.0 / 9.0

        val _aspectRatioStrategy_4x3: AspectRatioStrategy = AspectRatioStrategy(
            AspectRatio.RATIO_4_3,
            AspectRatioStrategy.FALLBACK_RULE_AUTO,
        )
        val _aspectRatioStrategy_16x9: AspectRatioStrategy = AspectRatioStrategy(
            AspectRatio.RATIO_16_9,
            AspectRatioStrategy.FALLBACK_RULE_AUTO,
        )

        val _defaultRange: Range<Int> = Range(30, 30)
        val _defaultRotation: Int = Surface.ROTATION_0
    }

    enum class CameraType {
        ANALYSIS, PHOTO, PREVIEW, RECORDING
    }

    data class CameraUseCase(
        val type: CameraType,
        val useCase: UseCase
    )

    private val useCaseMap: EnumMap<CameraType, UseCase> =
        EnumMap<CameraType, UseCase>(CameraType::class.java)

    private var recording: Recording? = null

    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraFacing: Int = CameraSelector.LENS_FACING_FRONT
    private lateinit var cameraSelector: CameraSelector

    private val setupMutex = Mutex()
    private val recordingMutex = Mutex()
    @Volatile
    var isSetup = false
        private set

    fun getCameraFacing(): Int {
        return cameraFacing
    }

    fun release() {
        cameraProvider?.unbindAll()
    }

    fun aspectRatio(width: Int, height: Int): Int {
        val previewRatio = max(width, height).toDouble() / min(width, height)
        if (abs(previewRatio - RATIO_4_3_VALUE) <= abs(previewRatio - RATIO_16_9_VALUE)) {
            return AspectRatio.RATIO_4_3
        }
        return AspectRatio.RATIO_16_9
    }

    suspend fun setUpCamera(context: Context) {
        setupMutex.withLock {
            if (!isSetup) {
                if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                    Timber.e("FEATURE_CAMERA_ANY do not has.....")
                    return
                }
                try {
                    cameraProvider = ProcessCameraProvider.getInstance(context).await()
                    selectAvailableCamera()
                    isSetup = true
                } catch (e: Exception) {
                    Timber.e(e)
                }
            }
        }
    }

    @OptIn(ExperimentalLensFacing::class)
    private fun selectAvailableCamera() {
        val cameraProvider = cameraProvider
            ?: throw IllegalStateException("Camera initialization failed.")

        try {
            if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                cameraFacing = CameraSelector.LENS_FACING_FRONT
                cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                Timber.d("selectCamera - cameraFacing default=${CameraSelector.LENS_FACING_FRONT}")
            } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                cameraFacing = CameraSelector.LENS_FACING_BACK
                cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                Timber.d("selectCamera - cameraFacing default=${CameraSelector.LENS_FACING_BACK}")
            } else {
                val priorityList = arrayOf(
                    CameraSelector.LENS_FACING_BACK,
                    CameraSelector.LENS_FACING_FRONT,
                    CameraSelector.LENS_FACING_EXTERNAL
                )

                var isFound = false
                for (lensFacing in priorityList) {
                    try {
                        cameraSelector =
                            CameraSelector.Builder().requireLensFacing(lensFacing).build()

                        if (cameraProvider.hasCamera(cameraSelector)) {
                            cameraFacing = lensFacing
                            isFound = true

                            break
                        }
                    } catch (e: CameraInfoUnavailableException) {
                        // 设备不可用则跳过
                        Timber.w("selectCamera - $lensFacing cannot use.")
                    } catch (e: ExecutionException) {
                        Timber.e("Future concurrency error:${e.localizedMessage}")
                    } catch (e: Exception) {
                        Timber.e("找到Camera错误原因:${e.localizedMessage}")
                    }
                }

                if (isFound) {
                    Timber.d("selectCamera - cameraSelector lensFacing=$cameraFacing")
                } else {
                    Timber.e("selectCamera - No camera can be used.")
                }
            }
        } catch (e: IllegalArgumentException) {
            Timber.e("selectCamera - CameraSelector bind failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }
    }

    /**
     * 释放指定的UseCase
     */
    fun unbindUseCase(vararg useCases: UseCase?) {
        val cameraProvider = cameraProvider
            ?: return

        useCases.forEach { useCase ->
            cameraProvider.unbind(useCase)
            val entry = useCaseMap.entries.find { it. value == useCase}
            entry?.key?.also { key ->
                useCaseMap.remove(key)
            }
        }
    }

    fun unbindUseCase(vararg cameTypes: CameraType?) {
        val cameraProvider = cameraProvider
            ?: return

        cameTypes.forEach { cameType ->
            val useCase = useCaseMap.remove(cameType)
            useCase?.let {
                Timber.d("Unbind useCase[$cameType] ...")
                cameraProvider.unbind(it)
                Timber.d("UseCase[$cameType] unbound.")
            }
        }
    }

    fun addBindUseCase(lifecycleOwner: LifecycleOwner, cameraType: CameraType, useCase: UseCase):Boolean {
        if (!isSetup) {
            Timber.d("bindCameraUseCases - Camera is not setup. Need wait....")
            return false
        }

        val cameraProvider = cameraProvider
            ?: return false

        if (cameraProvider.isBound(useCase)) {
            Timber.d("cameraType[$cameraType] is already bound")
            return true
        }

        val oldUseCase = useCaseMap[cameraType]
        oldUseCase?.let {
            Timber.d("Unbind old cameraType[$cameraType]")
            cameraProvider.unbind(it)
        }

        useCaseMap[cameraType] = useCase

        try {
            val useCases = useCaseMap.values.toTypedArray()
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, *useCases
            )

            Timber.d("addBindUseCase - CameraUseCases bind success. UseCaseMap[${useCaseMap.size}]=${useCaseMap}")
            showClosestRate()
            return true
        } catch (e: IllegalArgumentException) {
            Timber.e("addBindUseCase - CameraSelector bind failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }

        return false
    }

    fun refreshBoundUseCases(lifecycleOwner: LifecycleOwner):Boolean {
        if (!isSetup) {
            Timber.d("refreshBoundUseCases - Camera is not setup. Need wait....")
            return false
        }

        val cameraProvider = cameraProvider
            ?: return false

        cameraProvider.unbindAll()

        if (useCaseMap.isEmpty()) {
            return true
        }

        try {
            val useCases = useCaseMap.values.toTypedArray()
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, *useCases
            )

            Timber.d("bindCameraUseCases - CameraUseCases refresh success. UseCaseMap[${useCaseMap.size}]=${useCaseMap}")
            showClosestRate()
            return true
        } catch (e: IllegalArgumentException) {
            Timber.e("bindCameraUseCases - CameraSelector refresh failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }

        return false
    }

    fun getUseCase(cameraType: CameraType): UseCase? {
        return useCaseMap.get(cameraType)
    }

    fun previewerBuilder(aspectRatioStrategy: AspectRatioStrategy,
                     size: Size,
                     rotation: Int): Preview.Builder {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        return Preview.Builder().apply {
            setResolutionSelector(resolutionSelector)
            setTargetRotation(rotation)
            // setTargetAspectRatio(AspectRatio.RATIO_4_3)
            // setTargetResolution(Size(1280, 720))
        }
    }

    fun imageAnalyzerBuilder(aspectRatioStrategy: AspectRatioStrategy,
                         rotation: Int): ImageAnalysis.Builder {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy).build()
        return ImageAnalysis.Builder().apply {
            setResolutionSelector(resolutionSelector)
            setTargetRotation(rotation)
            setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        }
    }

    fun imageAnalyzerBuilder(aspectRatioStrategy: AspectRatioStrategy,
                         size: Size,
                         rotation: Int): ImageAnalysis.Builder {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        return ImageAnalysis.Builder().apply {
            setResolutionSelector(resolutionSelector)
//            setTargetAspectRatio(AspectRatio.RATIO_4_3)
//            setTargetFrameRate(imageRange)
//            setTargetResolution(Size(1280, 720))
            setTargetRotation(rotation)
            setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        }
    }

    fun imageCapturerBuilder(aspectRatioStrategy: AspectRatioStrategy,
                         size: Size,
                         rotation: Int): ImageCapture.Builder {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        return ImageCapture.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(rotation)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
    }

    fun videoRecoderBuilder(quality: Quality): Recorder.Builder {
        val qualitySelector = QualitySelector.from(quality)
        return Recorder.Builder()
            .setQualitySelector(qualitySelector)
    }

    fun <T : VideoOutput> newVideoCapture(videoOutput: T): VideoCapture<T> {
        return VideoCapture.withOutput<T>(videoOutput)
    }

    fun takePicture(outputOptions: ImageCapture.OutputFileOptions, executor: Executor, callback: ImageCapture.OnImageSavedCallback): Boolean {
        if (!checkIsSetup()) {
            return false
        }

        val imageCapturer: ImageCapture? = useCaseMap[CameraType.PHOTO] as ImageCapture?
        return imageCapturer?.let {
            it.takePicture(outputOptions, executor, callback)
            true
        } ?: false
    }

    fun takePicture(outFilePath: String, executor: Executor, callback: ImageCapture.OnImageSavedCallback):Boolean {
        if (!checkIsSetup()) {
            return false
        }

        val imageCapturer: ImageCapture? = useCaseMap[CameraType.PHOTO] as ImageCapture?
        return imageCapturer?.let {
            val outputFileOptions = ImageCapture.OutputFileOptions.Builder(File(outFilePath)).build()
            it.takePicture(outputFileOptions, executor, callback)
            true
        } ?: false
    }

    fun takePicture(executor: Executor, callback: ImageCapture.OnImageCapturedCallback): Boolean {
        if (!checkIsSetup()) {
            return false
        }

        val imageCapturer: ImageCapture? = useCaseMap[CameraType.PHOTO] as ImageCapture?
        return imageCapturer?.let {
            it.takePicture(executor, callback)
            true
        } ?: false
    }

    suspend fun startRecording(context: Context, storeDir: File, executor: Executor, listener: Consumer<VideoRecordEvent>): File? {
        if (!checkIsSetup()) {
            return null
        }

        val videoCapture: VideoCapture<*>? = useCaseMap[CameraType.RECORDING] as VideoCapture<*>?
        return videoCapture?.let {
            val output = it.output
            if (output is Recorder) {
                val outputFileName = "video_${System.currentTimeMillis()}.mp4"
                val outputFile = File(storeDir, outputFileName)
                val outputFileOptions = FileOutputOptions.Builder(outputFile).build()
                stopRecording()
                recordingMutex.withLock {
                    recording =
                        output.prepareRecording(context, outputFileOptions).start(executor, listener)
                }
                outputFile
            } else {
                null
            }
        }


    }

    suspend fun stopRecording() {
        recordingMutex.withLock {
            recording?.stop()
            recording = null
        }
    }

    private fun checkIsSetup(): Boolean {
        if (!isSetup) {
            Timber.d("bindCameraUseCases - Camera is not setup. Need wait....")
            return false
        }

        return null != cameraProvider
    }

    /**
     * 显示动态选择最佳帧率
     */
    private fun showClosestRate() {
        if (!BuildConfig.CAMERA_DEBUGGER_ENABLE) {
            return
        }

        val targetFrameRate = 60
        val frameRateRanges = camera?.cameraInfo?.supportedFrameRateRanges
        val closestRate = frameRateRanges
            ?.flatMap { listOf(it.lower, it.upper) }
            ?.distinct()
            ?.minBy { abs(it - targetFrameRate) }

        Timber.d("Optimal frame rate: $closestRate FPS")
    }
}