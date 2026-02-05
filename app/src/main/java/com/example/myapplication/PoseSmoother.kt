package com.example.myapplication
import androidx.compose.ui.geometry.Offset

object PoseSmoother {
    private var smoothedLandmarks = mutableMapOf<Int, Offset>()
    private const val SMOOTHING_FACTOR = 0.3f // Giá trị từ 0.1 đến 1.0 (càng nhỏ càng mượt nhưng sẽ có độ trễ)

    fun getSmoothedOffset(id: Int, newOffset: Offset): Offset {
        val oldOffset = smoothedLandmarks[id] ?: newOffset
        val smoothedX = oldOffset.x + (newOffset.x - oldOffset.x) * SMOOTHING_FACTOR
        val smoothedY = oldOffset.y + (newOffset.y - oldOffset.y) * SMOOTHING_FACTOR

        val result = Offset(smoothedX, smoothedY)
        smoothedLandmarks[id] = result
        return result
    }

    fun reset() {
        smoothedLandmarks.clear()
    }
}