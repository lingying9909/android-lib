package com.ling.solow.baselib.peripherals.camera

import android.content.Context
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Handler
import android.util.Range
import androidx.annotation.NonNull
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.ExtendableBuilder
import timber.log.Timber

class Camera2Helper(
    context: Context,
    private var handler: Handler?
) {
    enum class CameraMessageType(val value: Int) {
        CAMERA_AVAILABLE(1),
        CAMERA_UNAVAILABLE(2),
        CAMERA_ACCESS_PRIORITIES_CHANGED(3),
        PHYSICAL_CAMERA_AVAILABLE(4),
        PHYSICAL_CAMERA_UNAVAILABLE(5)
    }

    private val cameraManager: CameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private val availabilityCallback by lazy {
        object : CameraManager.AvailabilityCallback() {
            // 当相机变为可用时调用（通常对我们不重要）
            override fun onCameraAvailable(cameraId: String) {
                super.onCameraAvailable(cameraId)
                Timber.d("Camera[$cameraId] report available")
                handler?.apply {
                    sendMessage(obtainMessage(CameraMessageType.CAMERA_AVAILABLE.value, cameraId))
                }
            }

            // 当相机变为不可用时调用（通常对我们不重要）
            override fun onCameraUnavailable(cameraId: String) {
                super.onCameraUnavailable(cameraId)
                Timber.w("Camera[$cameraId] unavailable")
                handler?.apply {
                    sendMessage(obtainMessage(CameraMessageType.CAMERA_UNAVAILABLE.value, cameraId))
                }
            }

            // 关键信号：当相机访问优先级发生变化时调用！
            override fun onCameraAccessPrioritiesChanged() {
                super.onCameraAccessPrioritiesChanged()
                Timber.w("Camera access priorities changed! Another app likely wants the camera.")
//                handler?.apply {
//                    sendMessage(obtainMessage(CameraMessageType.CAMERA_ACCESS_PRIORITIES_CHANGED.value))
//                }
            }

            override fun onPhysicalCameraAvailable(cameraId: String, physicalCameraId: String) {
                super.onPhysicalCameraAvailable(cameraId, physicalCameraId)
                Timber.d("Physical Camera[$physicalCameraId : $cameraId] available")
//                handler?.apply {
//                    sendMessage(obtainMessage(CameraMessageType.PHYSICAL_CAMERA_AVAILABLE.value, Pair(cameraId, physicalCameraId)))
//                }
            }

            override fun onPhysicalCameraUnavailable(cameraId: String, physicalCameraId: String) {
                super.onPhysicalCameraUnavailable(cameraId, physicalCameraId)
                Timber.w("Physical Camera[$physicalCameraId : $cameraId] unavailable")
                handler?.apply {
                    sendMessage(
                        obtainMessage(
                            CameraMessageType.PHYSICAL_CAMERA_UNAVAILABLE.value,
                            Pair(cameraId, physicalCameraId)
                        )
                    )
                }
            }
        }
    }

    init {
        cameraManager.registerAvailabilityCallback(availabilityCallback, handler)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun requestAutoFocus(@NonNull baseBuilder: ExtendableBuilder<*>) {
        Camera2Interop.Extender(baseBuilder).setCaptureRequestOption(
            CaptureRequest.CONTROL_AF_MODE,
            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun requestLockFPSRange(@NonNull baseBuilder: ExtendableBuilder<*>, imageRange: Range<Int>) {
        Camera2Interop.Extender(baseBuilder).setCaptureRequestOption(
            CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
            imageRange
        )
    }

    fun release() {
        handler = null
        cameraManager.unregisterAvailabilityCallback(availabilityCallback)
    }
}