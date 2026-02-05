package com.example.myapplication

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Composable
fun CameraView(
    lensFacing: Int,
    onPoseDetected: (Pose) -> Unit,
    onDimensionsChanged: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = AccuratePoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            poseDetector.close()
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                // scaleType này giúp preview tràn màn hình đẹp hơn
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        modifier = Modifier.fillMaxSize(),
        update = { previewView ->
            startCamera(
                context = context,
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                lensFacing = lensFacing,
                poseDetector = poseDetector,
                cameraExecutor = cameraExecutor,
                onPoseDetected = onPoseDetected,
                onDimensionsChanged = onDimensionsChanged
            )
        }
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun startCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    lensFacing: Int,
    poseDetector: PoseDetector,
    cameraExecutor: ExecutorService,
    onPoseDetected: (Pose) -> Unit,
    onDimensionsChanged: (Int, Int) -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    cameraProviderFuture.addListener({
        val cameraProvider = cameraProviderFuture.get()

        // 1. Cấu hình Preview
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        // 2. Cấu hình ImageAnalysis (TỐI ƯU HIỆU NĂNG Ở ĐÂY)
        val imageAnalyzer = ImageAnalysis.Builder()
            // Chỉ định độ phân giải vừa đủ để tăng FPS (ML Kit Pose hoạt động tốt nhất ở ~480x640 hoặc 720p)
//            .setTargetResolution(Size(720, 1280))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .build()
            .also { analyzer ->
                analyzer.setAnalyzer(cameraExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                        // Cập nhật kích thước khung hình cho việc vẽ Overlay
                        val isRotated = rotationDegrees == 90 || rotationDegrees == 270
                        val width = if (isRotated) imageProxy.height else imageProxy.width
                        val height = if (isRotated) imageProxy.width else imageProxy.height
                        onDimensionsChanged(width, height)

                        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

                        poseDetector.process(inputImage)
                            .addOnSuccessListener { pose ->
                                onPoseDetected(pose)
                            }
                            .addOnFailureListener { e ->
                                Log.e("CameraView", "Pose detection failed", e)
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }
            }

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalyzer
            )
        } catch (exc: Exception) {
            Log.e("CameraView", "Binding failed", exc)
        }
    }, ContextCompat.getMainExecutor(context))
}