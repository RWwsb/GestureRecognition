package com.example.gesturerecognition.utils

import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.annotation.RequiresApi
import com.example.gesturerecognition.data.Landmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.io.File


fun calculateForWrist(
    result: HandLandmarkerResult
):List<Landmark> {
    val points = result.landmarks() //first detected hand
    if (points.isEmpty()) {
        return emptyList()
    }
    val hand = points[0]
    val wrist = hand[0]

    return hand.map { point ->
        //calculate each point for wrist
        Landmark(
            x = point.x() - wrist.x(),
            y = point.y() - wrist.y(),
            z = point.z() - wrist.z()
        )

    }
}

@RequiresApi(Build.VERSION_CODES.Q)
class writeToDownloads(context: Context) {
    private val file = File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "gesture_data.csv"
    )
    init {
        if (!file.exists() || file.length() == 0L) { //check if the file exist to avoid deleting data
            file.writeText( //headers for the csv file
                "person,gesture," + (0..20).joinToString(",") {
                    "land${it}_x,land${it}_y,land${it}_z"
                } + "\n"
            )
        }
    }

    fun write(personID: String, gestureName: String, landmarks: List<Landmark>) {
        if (landmarks.isEmpty()) return
        val string = StringBuilder()
        string.append(personID)
        string.append(",")
        string.append(gestureName) // first column is gesture name

        landmarks.forEach { point ->
            string.append(",${point.x}")
            string.append(",${point.y}")
            string.append(",${point.z}")

        }

 file.appendText(string.toString() + "\n")
    }


}

fun landmarksToFloatArray(landmarks: List<Landmark>): FloatArray {
    val result = FloatArray(landmarks.size * 3)

    landmarks.forEachIndexed { index, landmark ->
        result[index * 3 ] = landmark.x
        result[index * 3 + 1] = landmark.y
        result[index * 3 + 2]= landmark.z
    }
    return result
}