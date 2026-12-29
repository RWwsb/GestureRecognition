package com.example.gesturerecognition.classifier
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.util.Log
import java.nio.FloatBuffer

class classifier (context: Context, modelName: String) {

    data class Classifiers (
        val svm: classifier,
        val knn: classifier,
        val randomForest: classifier
    )
    var ortEnv: OrtEnvironment = OrtEnvironment.getEnvironment()

    val sessionOptions = OrtSession.SessionOptions()
    val session: OrtSession

    init {
        val modelBytes = context.assets
            .open("assetsModel/$modelName") //open selected model
            .readBytes()

        session = ortEnv.createSession(modelBytes, sessionOptions)
    }

    fun predict(features: FloatArray): String {

        val inputTensor = OnnxTensor.createTensor(
            ortEnv,
            FloatBuffer.wrap(features),
            longArrayOf(1, features.size.toLong())
        )

        val inputs = mapOf(
            "input" to inputTensor
        )

        val result = session.run(inputs)

        val array = result[0].value as Array<*>
        val label = array[0]
        // Log.d("onnx", "prediciton: $label")
        inputTensor.close()
        result.close()
        return label as String
    }
}