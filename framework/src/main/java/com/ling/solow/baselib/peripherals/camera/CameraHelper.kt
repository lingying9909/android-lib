package com.ling.solow.baselib.peripherals.camera

import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.util.Range
import android.util.Size
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalLensFacing
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import kotlin.math.abs

class CameraHelper {
    companion object {
        private const val TAG = "CameraHelper"
        private const val isDebug: Boolean = true

        val _resolutionSelector_faceDetector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(
                AspectRatioStrategy(
                    AspectRatio.RATIO_16_9,
                    AspectRatioStrategy.FALLBACK_RULE_AUTO,
                )
            )
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(1280, 720),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        val _resolutionSelector_poseLandmarker: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(
                AspectRatioStrategy(
                    AspectRatio.RATIO_4_3,
                    AspectRatioStrategy.FALLBACK_RULE_AUTO,
                )
            )
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(640, 480),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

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

    interface OnSetupCallback {
        fun onFinish()
        fun onException(e: Exception)
    }

    interface OnBindListener {
        fun onPreviewBuild(preview: Preview)
        fun onImageAnalyzerBuild(imageAnalyzer: ImageAnalysis)
        fun onImageCaptureBuild(imageCapture: ImageCapture)
    }

    private var isSetup: Boolean = false

    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraFacing: Int = CameraSelector.LENS_FACING_FRONT

    // Reusable UseCases
    private var previewer: Preview? = null
    private var imageAnalyzer: ImageAnalysis? = null
    private var imageCapturer: ImageCapture? = null
    private var videoRecoder: VideoCapture<Recorder>? = null
    private var recording: Recording? = null

    private lateinit var cameraSelector: CameraSelector

    fun getCameraFacing(): Int {
        return cameraFacing
    }

    fun hasSetup(): Boolean {
        return isSetup
    }

    fun release() {
        cameraProvider?.unbindAll()
    }

    suspend fun setUpCamera(context: Context, callback: OnSetupCallback) {
        isSetup = false
        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener(
            {
                try {
                    // CameraProvider
                    cameraProvider = cameraProviderFuture.get()

                    selectAvailableCamera()

                    isSetup = true
                    callback.onFinish()
                } catch (e: ExecutionException) {
                    Timber.e("camera set ExecutionException:$e")
                    callback.onException(e)
                } catch (e: InterruptedException) {
                    Timber.e("camera set InterruptedException:$e")
                    callback.onException(e)
                } catch(e: IllegalStateException) {
                    Timber.e("camera set IllegalStateException:$e")
                    callback.onException(e)
                } catch (e: Exception) {
                    Timber.e("找到Camera异常:$e")
                    callback.onException(e)
                }
            }, ContextCompat.getMainExecutor(context)
        )
    }

    @OptIn(ExperimentalLensFacing::class)
    private fun selectAvailableCamera() {
        // CameraProvider
        val cameraProvider = cameraProvider
            ?: throw IllegalStateException("Camera initialization failed.")

        try {
            if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                cameraFacing = CameraSelector.LENS_FACING_FRONT
                cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                Timber.d("selectCamera - cameraSelector default=" + CameraSelector.LENS_FACING_FRONT)
            } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                cameraFacing = CameraSelector.LENS_FACING_BACK
                cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                Timber.d("selectCamera - cameraSelector default=" + CameraSelector.LENS_FACING_BACK
                )
            } else {
                val priorityList = listOf(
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
                        Timber.tag(TAG).w("selectCamera - $lensFacing cannot use.")
                    } catch (e: ExecutionException) {
                        Timber.e("Future concurrency error:${e.localizedMessage}")
                    } catch (e: Exception) {
                        Timber.e("找到Camera错误原因:${e.localizedMessage}")
                    }
                }

                if (isFound) {
                    Timber.tag(TAG).d("selectCamera - cameraSelector lensFacing=$cameraFacing")
                } else {
                    Timber.e("selectCamera - No camera can be used.")
                }
            }
        } catch (e: IllegalArgumentException) {
            Timber.tag(TAG)
                .e("selectCamera - CameraSelector bind failed. No device to use.${e.localizedMessage}")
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
        }
    }

    fun bindCameraUseCases(lifecycleOwner: LifecycleOwner, vararg useCases: UseCase):Boolean {
        if (!isSetup) {
            Timber.tag(TAG).d("bindCameraUseCases - Camera is not setup. Need wait....")
            return false
        }

        val cameraProvider = cameraProvider
            ?: return false

        cameraProvider.unbindAll()

        if (useCases.isEmpty()) {
            return false
        }

        // 不需要
//        useCases.forEach { useCase ->
//            if (cameraProvider.isBound(useCase) == true) {
//                cameraProvider.unbind(useCase)
//            }
//        }

        try {
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, *useCases
            )

            Timber.tag(TAG).d("bindCameraUseCases - CameraUseCases rebind success.")
            showClosestRate()
            return true
        } catch (e: IllegalArgumentException) {
            Timber.tag(TAG)
                .e("bindCameraUseCases - CameraSelector bind failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }

        return false
    }

    fun rebindCameraUseCases(
        lifecycleOwner: LifecycleOwner, useDefaultPreview: Boolean,
        useDefaultImageAnalyzer: Boolean, useDefaultImageCapturer: Boolean,
        listener: OnBindListener?) {
        if (!isSetup) {
            Timber.tag(TAG).d("rebindCameraUseCases - Camera is not setup. Need wait....")
            return
        }

        val cameraProvider = cameraProvider
            ?: return

        // Must unbind the use-cases before rebinding them
        cameraProvider.unbindAll()

        if (!(useDefaultPreview || useDefaultImageAnalyzer || useDefaultImageCapturer)) {
            return
        }

        if (useDefaultPreview) {
            previewer?.let { listener?.onPreviewBuild(it) } ?: {
                previewer = Preview.Builder()
                    .build().also {
                        listener?.onPreviewBuild(it)
                    }
            }
        }

        if (useDefaultImageAnalyzer) {
            imageAnalyzer?.let { listener?.onImageAnalyzerBuild(it) } ?: {
                imageAnalyzer = ImageAnalysis.Builder().run {
                    setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    build()
                }.also {
                    listener?.onImageAnalyzerBuild(it)
                }
            }
        }

        if (useDefaultImageCapturer) {
            imageCapturer?.let { listener?.onImageCaptureBuild(it) } ?: {
                imageCapturer = ImageCapture.Builder().run {
                    setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    build()
                }.also {
                    listener?.onImageCaptureBuild(it)
                }
            }
        }

        val useCaseGroup: UseCaseGroup = UseCaseGroup.Builder()
            .apply { if (useDefaultImageAnalyzer) imageAnalyzer?.let { addUseCase(it) } }
            .apply { if (useDefaultPreview) previewer?.let { addUseCase(it) } }
            .apply { if (useDefaultImageCapturer) imageCapturer?.let { addUseCase(it) } }
            .build()

        try {
            // A variable number of use-cases can be passed here -
            // camera provides access to CameraControl & CameraInfo
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, useCaseGroup
            ).also { camera ->
                camera.cameraInfo.cameraState.observe(lifecycleOwner) { state ->
                    if (state.error != null) {
                        Timber.tag(TAG)
                            .e("rebindCameraUseCases - Got error ${state.type}: ${state.error}")
                    }
                }
            }

            Timber.tag(TAG).d("rebindCameraUseCases - CameraUseCases configure success.")
        } catch (e: IllegalArgumentException) {
            Timber.tag(TAG)
                .e("rebindCameraUseCases - CameraSelector bind failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }

        showClosestRate()
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun rebindCameraUseCases(
        lifecycleOwner: LifecycleOwner,
        useDefaultPreview: Boolean,
        useDefaultImageAnalyzer: Boolean,
        useDefaultImageCapturer: Boolean,
        listener: OnBindListener?,
        aspectRatioStrategy: AspectRatioStrategy,
        size: Size,
        rotation: Int,
        imageRange: Range<Int>
    ) {
        if (!isSetup) {
            Timber.tag(TAG).d("rebindCameraUseCases - Camera is not setup. Need wait....")
            return
        }

        val cameraProvider = cameraProvider
            ?: return

        // Must unbind the use-cases before rebinding them
        cameraProvider.unbindAll()

        if (!(useDefaultPreview || useDefaultImageAnalyzer || useDefaultImageCapturer)) {
            return
        }

        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        if (useDefaultPreview) {
            // Preview. Only using the 4:3 ratio because this is the closest to our models
            previewer = Preview.Builder()
                .setResolutionSelector(resolutionSelector)
                .setTargetRotation(rotation)
//                        setTargetAspectRatio(AspectRatio.RATIO_4_3)
//                        setTargetResolution(Size(1280, 720))
                .build().also {
                    listener?.onPreviewBuild(it)
                }
        }

        if (useDefaultImageAnalyzer) {
            // ImageAnalysis. Using RGBA 8888 to match how our models work
            imageAnalyzer = ImageAnalysis.Builder().run {
                Camera2Interop.Extender<ImageAnalysis>(this).apply {
                    setCaptureRequestOption(
                        CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                        imageRange
                    )
                }
                setResolutionSelector(resolutionSelector)
//                        setTargetAspectRatio(AspectRatio.RATIO_4_3)
//                        setTargetResolution(Size(1280, 720))
                setTargetRotation(rotation)
                setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                build()
            }.also {
                listener?.onImageAnalyzerBuild(it)
            }
        }

        if (useDefaultImageCapturer) {
            imageCapturer = ImageCapture.Builder().run {
                setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                build()
            }.also {
                listener?.onImageCaptureBuild(it)
            }
        }

        val useCaseGroup: UseCaseGroup = UseCaseGroup.Builder()
            .apply { if (useDefaultImageAnalyzer) imageAnalyzer?.let { addUseCase(it) } }
            .apply { if (useDefaultPreview) previewer?.let { addUseCase(it) } }
            .apply { if (useDefaultImageCapturer) imageCapturer?.let { addUseCase(it) } }
            .build()

        try {
            // A variable number of use-cases can be passed here -
            // camera provides access to CameraControl & CameraInfo
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, useCaseGroup
            ).also { camera ->
                camera.cameraInfo.cameraState.observe(lifecycleOwner) { state ->
                    if (state.error != null) {
                        Timber.tag(TAG)
                            .e("rebindCameraUseCases - Got error ${state.type}: ${state.error}")
                    }
                }
            }

            Timber.tag(TAG).d("rebindCameraUseCases - CameraUseCases configure success.")
        } catch (e: IllegalArgumentException) {
            Timber.tag(TAG)
                .e("rebindCameraUseCases - CameraSelector bind failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }

        showClosestRate()
    }

    fun dynamicAddBindCameraUseCases(lifecycleOwner: LifecycleOwner, vararg useCases: UseCase) {
        dynamicAddBindCameraUseCases(lifecycleOwner, cameraSelector, *useCases)
    }

    fun dynamicAddBindCameraUseCases(lifecycleOwner: LifecycleOwner, cameraExpected: CameraSelector?, vararg useCases: UseCase) {
        if (!isSetup) {
            Timber.tag(TAG).d("rebindCameraUseCases - Camera is not setup. Need wait....")
            return
        }

        val cameraProvider = cameraProvider
            ?: return
        val cameraSelector = cameraExpected?:this.cameraSelector

        if (!cameraProvider.hasCamera(cameraSelector)) {
            throw IllegalAccessException("Camera cannot access.")
        }

        // Must unbind the use-cases before rebinding them
        cameraProvider.unbindAll()

        val useCaseGroup: UseCaseGroup = UseCaseGroup.Builder()
            .apply { imageAnalyzer?.let { if (cameraProvider.isBound(it)) addUseCase(it) } }
            .apply { previewer?.let { if (cameraProvider.isBound(it)) addUseCase(it) } }
            .apply { imageCapturer?.let { if (cameraProvider.isBound(it)) addUseCase(it) } }
            .apply { videoRecoder?.let { if (cameraProvider.isBound(it)) addUseCase(it) } }
            .apply { useCases.forEach {useCase -> addUseCase(useCase) }}
            .build()

        try {
            // A variable number of use-cases can be passed here -
            // camera provides access to CameraControl & CameraInfo
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, useCaseGroup
            ).also { camera ->
                camera.cameraInfo.cameraState.observe(lifecycleOwner) { state ->
                    if (state.error != null) {
                        Timber.tag(TAG)
                            .e("rebindCameraUseCases - Got error ${state.type}: ${state.error}")
                    }
                }
            }

            Timber.tag(TAG).d("rebindCameraUseCases - CameraUseCases configure success.")
        } catch (e: IllegalArgumentException) {
            Timber.tag(TAG)
                .e("rebindCameraUseCases - CameraSelector bind failed. No device to use.${e.localizedMessage}")
        } catch (e: ExecutionException) {
            Timber.e("Future concurrency error:${e.localizedMessage}")
        } catch (e: Exception) {
            Timber.e("找到Camera错误原因:${e.localizedMessage}")
        }

        showClosestRate()
    }

    fun getPreviewer(): Preview? {
        return previewer
    }

    fun getImageAnalyzer(): ImageAnalysis? {
        return imageAnalyzer
    }

    fun getImageCapturer(): ImageCapture? {
        return imageCapturer
    }

    fun getVideoRecoder(): VideoCapture<Recorder>? {
        return videoRecoder
    }

    fun newPreviewer(aspectRatioStrategy: AspectRatioStrategy,
                     size: Size,
                     rotation: Int): Preview {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        val preview = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(rotation)
//                        setTargetAspectRatio(AspectRatio.RATIO_4_3)
//                        setTargetResolution(Size(1280, 720))
            .build()

        previewer = preview
        return preview
    }

    fun newDefaultPreviewer(): Preview {
        val preview = Preview.Builder().build()
        previewer = preview
        return preview
    }

    fun newImageAnalyzer(aspectRatioStrategy: AspectRatioStrategy,
                         rotation: Int): ImageAnalysis {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy).build()
        val imageAnalysis = ImageAnalysis.Builder().run {
            setResolutionSelector(resolutionSelector)
            setTargetRotation(rotation)
            setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            build()
        }

        imageAnalyzer = imageAnalysis
        return imageAnalysis
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun newImageAnalyzer(aspectRatioStrategy: AspectRatioStrategy,
                         size: Size,
                         rotation: Int,
                         imageRange: Range<Int>): ImageAnalysis {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        val imageAnalysis = ImageAnalysis.Builder().run {
            Camera2Interop.Extender<ImageAnalysis>(this).apply {
                setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                    imageRange
                )
            }
            setResolutionSelector(resolutionSelector)
//                        setTargetAspectRatio(AspectRatio.RATIO_4_3)
//                        setTargetResolution(Size(1280, 720))
            setTargetRotation(rotation)
            setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            build()
        }

        imageAnalyzer = imageAnalysis
        return imageAnalysis
    }

    fun newDefaultImageAnalyzer(): ImageAnalysis {
        val imageAnalysis = ImageAnalysis.Builder().build()
        imageAnalyzer = imageAnalysis
        return imageAnalysis
    }

    fun newImageCapturer(aspectRatioStrategy: AspectRatioStrategy,
                         size: Size,
                         rotation: Int): ImageCapture {
        val resolutionSelector: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectRatioStrategy)
            .setResolutionStrategy(
                ResolutionStrategy(
                    size,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                )
            )
            .build()

        val imageCapture = ImageCapture.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(rotation)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
            .build()

        imageCapturer = imageCapture
        return imageCapture
    }

    fun newDefaultImageCapture(): ImageCapture {
        val imageCapture = ImageCapture.Builder().build()
        imageCapturer = imageCapture
        return imageCapture
    }

    fun newDefaultVideoRecoder(): VideoCapture<Recorder> {
        val videoCapture = VideoCapture.withOutput<Recorder>(Recorder.Builder().build())
        videoRecoder = videoCapture
        return videoCapture
    }

    fun takePicture(outFilePath: String, executor: Executor, callback: ImageCapture.OnImageSavedCallback) {
        val outputFileOptions = ImageCapture.OutputFileOptions.Builder(File(outFilePath)).build()
        imageCapturer?.takePicture(outputFileOptions, executor, callback)
    }

    fun takePicture(executor: Executor, callback: ImageCapture.OnImageCapturedCallback) {
        imageCapturer?.takePicture(executor, callback)
    }

    fun startVideoRecording(context: Context, storeDirPath: String, executor: Executor, listener: Consumer<VideoRecordEvent>): File {
        val outputFileName = "video_${System.currentTimeMillis()}.mp4"
        val outputFile = File(storeDirPath, outputFileName)
        val outputFileOptions = FileOutputOptions.Builder(outputFile).build()

        recording = videoRecoder?.output?.prepareRecording(context, outputFileOptions)?.start(executor, listener)

        return outputFile
    }

    fun stopVideoRecording() {
        recording?.stop()
        recording = null
    }

    /**
     * 显示动态选择最佳帧率
     */
    private fun showClosestRate() {
        if (!isDebug) {
            return
        }
        val targetFrameRate = 60
        val frameRateRanges = camera?.cameraInfo?.supportedFrameRateRanges
        val closestRate = frameRateRanges
            ?.flatMap { listOf(it.lower, it.upper) }
            ?.distinct()
            ?.minBy { abs(it - targetFrameRate) }

        Timber.tag("Camera").d("Optimal frame rate: $closestRate FPS")
    }
}
