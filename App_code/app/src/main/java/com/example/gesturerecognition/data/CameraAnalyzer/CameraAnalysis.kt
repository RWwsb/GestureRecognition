package com.example.gesturerecognition.data.CameraAnalyzer

import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.gesturerecognition.data.Landmarker
import com.google.mediapipe.framework.image.BitmapImageBuilder

class CameraAnalysis(private val landmarker: Landmarker): ImageAnalysis.Analyzer {

    override fun analyze(
        image: ImageProxy //screen from cameraX
    ) {
        val frameTime = SystemClock.uptimeMillis()
        try {
            val rotation = image.imageInfo.rotationDegrees
            val rawMap = image.toBitmap()
            val bitmap = if (rotation != 0){ //rotation is needed for the canvas to draw properly
                val m = Matrix().apply { postRotate(rotation.toFloat()) }
                android.graphics.Bitmap.createBitmap(rawMap,0,0, rawMap.width, rawMap.height, m, true)
            } else {
                image.toBitmap() //image from camerax
            }

            val mpImage = BitmapImageBuilder(bitmap).build()
            landmarker.detectLandmarker(mpImage, frameTime)
            // view to mediapipe
        } finally {
            image.close() //close for the next frame to be possible
        }

    }
}