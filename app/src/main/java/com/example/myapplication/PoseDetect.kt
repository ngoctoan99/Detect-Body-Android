package com.example.myapplication

import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import kotlin.math.abs
import kotlin.math.atan2


enum class Posture {
    SITTING,    STANDING,
    UNKNOWN
}

// Hàm tính góc giữa 3 điểm mốc
private fun getAngle(
    firstPoint: PoseLandmark,
    midPoint: PoseLandmark,
    lastPoint: PoseLandmark
): Double {
    // Sử dụng atan2 để tính góc, kết quả trả về theo Radian
    var angle = Math.toDegrees(
        // Sửa lỗi bằng cách chuyển đổi Float sang Double
        atan2(
            (lastPoint.position.y - midPoint.position.y).toDouble(),
            (lastPoint.position.x - midPoint.position.x).toDouble()
        ) -
                atan2(
                    (firstPoint.position.y - midPoint.position.y).toDouble(),
                    (firstPoint.position.x - midPoint.position.x).toDouble()
                )
    )
    // Đảm bảo góc luôn dương
    angle = abs(angle)
    if (angle > 180) {
        angle = 360 - angle
    }
    return angle
}
fun detectPosture(pose: Pose): Posture {
    // Lấy các điểm mốc cần thiết cho vai, hông, đầu gối và mắt cá chân
    val leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
    val rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)
    val leftHip = pose.getPoseLandmark(PoseLandmark.LEFT_HIP)
    val rightHip = pose.getPoseLandmark(PoseLandmark.RIGHT_HIP)
    val leftKnee = pose.getPoseLandmark(PoseLandmark.LEFT_KNEE)
    val rightKnee = pose.getPoseLandmark(PoseLandmark.RIGHT_KNEE)
    val leftAnkle = pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE)
    val rightAnkle = pose.getPoseLandmark(PoseLandmark.RIGHT_ANKLE)

    // Kiểm tra tất cả các điểm mốc cần thiết có tồn tại và đủ độ tin cậy không
    // Thêm mắt cá chân vào danh sách kiểm tra
    val requiredLandmarks = listOf(
        leftShoulder, rightShoulder, leftHip, rightHip,
        leftKnee, rightKnee, leftAnkle, rightAnkle
    )
    if (requiredLandmarks.any { it == null || it.inFrameLikelihood < 0.6f }) {
        return Posture.UNKNOWN
    }

    // --- Logic mới dựa trên góc đầu gối ---

    // Tính góc của đầu gối (Hông - Đầu gối - Mắt cá chân)
    // Sử dụng !! vì đã kiểm tra null ở trên
    val leftKneeAngle = getAngle(leftHip!!, leftKnee!!, leftAnkle!!)
    val rightKneeAngle = getAngle(rightHip!!, rightKnee!!, rightAnkle!!)

    // Xác định ngưỡng góc cho các tư thế
    val standingThreshold = 160.0 // Góc lớn hơn 160 độ được coi là đứng (chân thẳng)
    val sittingThreshold = 140.0  // Góc nhỏ hơn 140 độ được coi là ngồi (chân gập)

    // Điều kiện để xác định là ĐỨNG
    // Cả hai chân đều phải gần như duỗi thẳng
    if (leftKneeAngle > standingThreshold && rightKneeAngle > standingThreshold) {
        return Posture.STANDING
    }

    // Điều kiện để xác định là NGỒI
    // Cả hai chân đều gập và hông phải ở dưới vai để đảm bảo độ chính xác
    if (leftKneeAngle < sittingThreshold && rightKneeAngle < sittingThreshold) {
        // Kiểm tra thêm điều kiện hông thấp hơn vai để tránh nhầm lẫn
        if (leftHip.position.y > leftShoulder!!.position.y && rightHip.position.y > rightShoulder!!.position.y) {
            return Posture.SITTING
        }
    }

    // Nếu không rơi vào trường hợp nào ở trên, trả về UNKNOWN
    return Posture.UNKNOWN
}



