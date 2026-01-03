package com.example.myapplication

import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.pose.Pose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow



class PoseDetectionViewModel : ViewModel() {
    private val _poseState = MutableStateFlow<Pose?>(null)
    val poseState = _poseState.asStateFlow()

    private val _imageWidth = MutableStateFlow(0)
    val imageWidth = _imageWidth.asStateFlow()
    private val _imageHeight = MutableStateFlow(0)
    val imageHeight = _imageHeight.asStateFlow()

    private val _postureState = MutableStateFlow(Posture.UNKNOWN)
    val postureState = _postureState.asStateFlow()

    fun updatePose(pose: Pose) {
        _poseState.value = pose
        _postureState.value = detectPosture(pose)
    }
    fun updateImageDimensions(width: Int, height: Int) {
        _imageWidth.value = width
        _imageHeight.value = height
    }
}
