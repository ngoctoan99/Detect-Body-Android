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
    imageWidth: Int,imageHeight: Int,
    modifier: Modifier = Modifier
) {
    // Reset bộ lọc nếu pose bị mất để tránh bị "nhảy" điểm khi người quay lại frame
    if (pose == null) {
        PoseSmoother.reset()
    }
    Canvas(modifier = modifier) {
        pose?.let { currentPose ->
            // 1. Tính toán tất cả các tọa độ đã làm mượt trước
            val smoothedPoints = currentPose.allPoseLandmarks.associate { landmark ->
                val rawOffset = landmarkToOffset(landmark, lensFacing, imageWidth, imageHeight)
                landmark.landmarkType to PoseSmoother.getSmoothedOffset(landmark.landmarkType, rawOffset)
            }
            // 2. Vẽ Connections dựa trên điểm đã mượt
            drawConnections(currentPose.allPoseLandmarks, smoothedPoints)
            // 3. Vẽ Landmarks
            currentPose.allPoseLandmarks.forEach { landmark ->
                if (landmark.inFrameLikelihood > 0.5f) {
                    val center = smoothedPoints[landmark.landmarkType] ?: Offset.Zero
                    drawCircle(
                        color = landmarkColor,
                        radius = 6.dp.toPx(), // Giảm nhỏ lại một chút trông sẽ tinh tế hơn
                        center = center
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawConnections(
    landmarks: List<PoseLandmark>,
    smoothedPoints: Map<Int, Offset>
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
        val startOffset = smoothedPoints[startId]
        val endOffset = smoothedPoints[endId]

        if (startLandmark != null && endLandmark != null && startOffset != null && endOffset != null &&
            startLandmark.inFrameLikelihood > 0.5f && endLandmark.inFrameLikelihood > 0.5f
        ) {
            drawLine(
                color = connectionColor,
                start = startOffset,
                end = endOffset,
                strokeWidth = 3.dp.toPx()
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