package com.example.gesturerecognition.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.sql.Timestamp

class Landmarker(private val context: Context, private val listener: LandmarkerListener? = null) {
    private var handLandmarker: HandLandmarker? = null
    //private val handLandmarkerHelperListener: LandmarkerListener? = null
    companion object {
        const val OTHER_ERROR = 0
    }
    data class ResultBundle(
        val results: List<HandLandmarkerResult>,
        val inferenceTime: Long,
        val inputImageHeight: Int,
        val inputImageWidth: Int,
    )
    interface LandmarkerListener {
        fun onError(error: String, errorCode: Int = OTHER_ERROR)
        fun onResults(resultBundle: ResultBundle)
    }
    // Return the landmark result to this HandLandmarkerHelper's caller
    private fun returnLivestreamResult(
        result: HandLandmarkerResult,
        input: MPImage
    ) {
        val finishTimeMs = SystemClock.uptimeMillis()
        val inferenceTime = finishTimeMs - result.timestampMs()

        listener?.onResults(
            ResultBundle(
                listOf(result),
                inferenceTime,
                input.height,
                input.width
            )
        )
    }

    private fun returnLivestreamError(error: RuntimeException) {
        listener?.onError(
            error.message ?: "Error has occured"
        )
    }
    fun setup() {
        Log.d("IsModelLoaded", "yes")
        val baseOptionsBuilder = BaseOptions.builder().setModelAssetPath("models/hand_landmarker.task")
        val baseOptions = baseOptionsBuilder.build()
        val runningMode = RunningMode.LIVE_STREAM

        val optionsBuilder =
            HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setMinHandDetectionConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setNumHands(1)
                .setRunningMode(runningMode)

        if (runningMode == RunningMode.LIVE_STREAM) {
            optionsBuilder
                .setResultListener(this::returnLivestreamResult)
                .setErrorListener(this::returnLivestreamError)
        }

        val options = optionsBuilder.build()

        handLandmarker =
            HandLandmarker.createFromOptions(context, options)
    }

    fun detectLandmarker(
        image: MPImage,
        timestamp: Long
    ) {
        handLandmarker?.detectAsync(
            image, timestamp
        )
    }
}



