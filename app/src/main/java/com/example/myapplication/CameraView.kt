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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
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

    // Pose Detector chỉ được tạo 1 lần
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
            val previewView = PreviewView(ctx)
            startCamera(
                context = ctx,
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                lensFacing = lensFacing,
                poseDetector = poseDetector,
                cameraExecutor = cameraExecutor,
                onPoseDetected = onPoseDetected,
                onDimensionsChanged = onDimensionsChanged
            )
            previewView
        },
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
        },
        modifier = Modifier.fillMaxSize()
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun startCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    lensFacing: Int,
    poseDetector: com.google.mlkit.vision.pose.PoseDetector,
    cameraExecutor: java.util.concurrent.Executor,
    onPoseDetected: (Pose) -> Unit,
    onDimensionsChanged: (Int, Int) -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    cameraProviderFuture.addListener({
        val cameraProvider = cameraProviderFuture.get()

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        val imageAnalyzer = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(cameraExecutor) { imageProxy ->
                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                    val image = imageProxy.image
                    if (image != null) {
                        val analysisWidth: Int
                        val analysisHeight: Int
                        if (rotationDegrees == 90 || rotationDegrees == 270) {
                            analysisWidth = imageProxy.height
                            analysisHeight = imageProxy.width
                        } else {
                            analysisWidth = imageProxy.width
                            analysisHeight = imageProxy.height
                        }
                        onDimensionsChanged(analysisWidth, analysisHeight)

                        val processImage = InputImage.fromMediaImage(image, rotationDegrees)
                        poseDetector.process(processImage)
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
            Log.e("CameraView", "Use case binding failed", exc)
        }
    }, ContextCompat.getMainExecutor(context))
}