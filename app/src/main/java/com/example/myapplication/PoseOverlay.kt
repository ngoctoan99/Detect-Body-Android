package com.example.myapplication

import androidx.camera.core.CameraSelector
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
val landmarkColor = Color(0xFF4CAF50)
val connectionColor = Color(0xFF2196F3)
@Composable
fun PoseOverlay(
    pose: Pose?,
    lensFacing: Int,
    imageWidth: Int,
    imageHeight: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        pose?.let { currentPose ->
            drawConnections(currentPose.allPoseLandmarks, lensFacing, imageWidth, imageHeight)
            currentPose.allPoseLandmarks.forEach { landmark ->
                if (landmark.inFrameLikelihood > 0.5f) {
                    drawCircle(
                        color = landmarkColor,
                        radius = 8.dp.toPx(),
                        center = landmarkToOffset(landmark, lensFacing, imageWidth, imageHeight)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawConnections(
    landmarks: List<PoseLandmark>,
    lensFacing: Int,
    imageWidth: Int,
    imageHeight: Int
) {
    val connections = listOf(
        Pair(PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER),
        Pair(PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP),
        Pair(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_HIP),
        Pair(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_HIP),
        Pair(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_ELBOW),
        Pair(PoseLandmark.LEFT_ELBOW, PoseLandmark.LEFT_WRIST),
        Pair(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_ELBOW),
        Pair(PoseLandmark.RIGHT_ELBOW, PoseLandmark.RIGHT_WRIST),
        Pair(PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE),
        Pair(PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE),
        Pair(PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE),
        Pair(PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE)
    )

    connections.forEach { (startId, endId) ->
        val startLandmark = landmarks.find { it.landmarkType == startId }
        val endLandmark = landmarks.find { it.landmarkType == endId }

        if (startLandmark != null && endLandmark != null &&
            startLandmark.inFrameLikelihood > 0.5f && endLandmark.inFrameLikelihood > 0.5f
        ) {
            drawLine(
                color = landmarkColor,
                start = landmarkToOffset(startLandmark, lensFacing, imageWidth, imageHeight),
                end = landmarkToOffset(endLandmark, lensFacing, imageWidth, imageHeight),
                strokeWidth = 8.dp.toPx()
            )
        }
    }
}

private fun DrawScope.landmarkToOffset(
    landmark: PoseLandmark,
    lensFacing: Int,
    imageWidth: Int,
    imageHeight: Int
): Offset {
    if (imageWidth == 0 || imageHeight == 0) return Offset.Zero

    val scaleX = size.width / imageWidth.toFloat()
    val scaleY = size.height / imageHeight.toFloat()
    val x = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
        size.width - (landmark.position.x * scaleX)
    } else {
        landmark.position.x * scaleX
    }
    val y = landmark.position.y * scaleY
    return Offset(x, y)
}