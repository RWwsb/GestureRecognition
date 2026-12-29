package com.example.gesturerecognition.view.Camera

import android.Manifest
import android.os.Build
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.gesturerecognition.data.CameraAnalyzer.CameraAnalysis
import androidx.camera.core.ImageAnalysis
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gesturerecognition.classifier.classifier
import com.example.gesturerecognition.data.Landmarker
import com.example.gesturerecognition.utils.calculateForWrist
import com.example.gesturerecognition.utils.landmarksToFloatArray
import com.example.gesturerecognition.utils.writeToDownloads
import com.google.mediapipe.examples.handlandmarker.OverlayView
import com.google.mediapipe.tasks.vision.core.RunningMode
import kotlin.math.exp

//displaying camera view on the screen
@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var handOverlay by remember {
        mutableStateOf<OverlayView?>(null)
    }

    val writer = remember { writeToDownloads(context) }
    val classifier = remember { classifier.Classifiers(
            svm = classifier(context, "svm_model.onnx"),
            knn = classifier(context, "knn_model.onnx"),
            randomForest = classifier(context, "randomForest_model.onnx")
        )
    }
    var selectedClassifier by remember { mutableStateOf("svm")}
    var detectedGesture by remember {mutableStateOf("")}
    var currentGesture by remember { mutableStateOf("")}
    val updatedCurrentGesture = rememberUpdatedState(currentGesture)
    var isRecording by remember { mutableStateOf(false) }
    val timeMark = remember { mutableLongStateOf(0L) }
    var sampleCount = remember { mutableStateMapOf<String, Int>() }
    var personID by remember {mutableStateOf("")}
    //landmarker
    val landmarker = remember {
        Landmarker( context, object: Landmarker.LandmarkerListener {
            override fun onError(error: String, errorCode: Int) {
                TODO("")
            }

            override fun onResults(resultBundle: Landmarker.ResultBundle) {
                val result = resultBundle.results[0]

                val handsList = result.landmarks()
                val now = System.currentTimeMillis()

                if (handsList.isEmpty()) {
                    return //will crash if no hand on the screen
                }
                handOverlay?.setResults(
                        handLandmarkerResults = result,
                imageHeight = resultBundle.inputImageHeight,
                imageWidth = resultBundle.inputImageWidth,
                runningMode = RunningMode.LIVE_STREAM
                )
                val hands = handsList[0]
                val normalizedLandmarks = calculateForWrist(result)

                if (updatedCurrentGesture.value.isNotEmpty() && isRecording == true && now - timeMark.longValue > 100 && personID.isNotEmpty()) {
                    writer.write(personID,updatedCurrentGesture.value, normalizedLandmarks)
                    sampleCount[currentGesture] = (sampleCount[currentGesture] ?: 0) + 1
                    timeMark.longValue = now
                }

                if (isRecording == true) Log.d("Mediapipe", "$currentGesture$hands")

                if(normalizedLandmarks.isNotEmpty() && isRecording == false && (now - timeMark.longValue > 200)) { //works only if recording is off
                    val selected = when(selectedClassifier) {"svm" -> classifier.svm "knn" -> classifier.knn else -> classifier.randomForest}
                    val prediction = selected.predict(landmarksToFloatArray(normalizedLandmarks))
                    detectedGesture = prediction
                }

            }
        }).apply {
            setup()
        }

    }



    Box (modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { context ->
                val previewView = PreviewView(context) //create a view
                val container = FrameLayout(context)
                val overlay = OverlayView(context, null)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context) //get the access to camera
                handOverlay = overlay
                container.addView(
                    previewView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )

                container.addView(
                    overlay,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get() //get the camera provider

                    val preview = Preview.Builder()
                        .build()

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                            ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST //keep only latest frame to avoid hitches
                        )
                        .build()
                        .also { //attach analyzer to the camera view (each frame is passed)
                            it.setAnalyzer(
                                ContextCompat.getMainExecutor(context),
                                CameraAnalysis(landmarker)
                            )
                        }

                    preview.setSurfaceProvider( previewView.surfaceProvider) //provide the preview to the PreviewView

                    val cameraSelect = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        cameraProvider.unbindAll() //delete previous connections

                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelect,
                            preview,
                            imageAnalysis
                        )
                    } catch (error: Exception) {
                        error.printStackTrace() //show error in logcat
                    }
                }, ContextCompat.getMainExecutor(context))

                previewView.scaleType = PreviewView.ScaleType.FILL_CENTER //set the camera scale

                container //return the view of camera
            },
            modifier = Modifier.fillMaxSize()
        )


        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 32.dp, start = 16.dp)
                .background(Color.Black.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp))
                .padding(12.dp)
        ){
            Column{
                Text(
                    text = "Fist: ${sampleCount["fist"] ?: 0}",
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    text = "Open hand: ${sampleCount["open_hand"] ?: 0}",
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    text = "Peace: ${sampleCount["peace"] ?: 0}",
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    text = "Thumb up: ${sampleCount["thumb_up"] ?: 0}",
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    text = "Ok: ${sampleCount["ok"] ?: 0}",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }
        }
        @Composable
        fun ButtonColors(name: String) = ButtonDefaults.buttonColors(containerColor = if(selectedClassifier == name) { Color(0xFF4CAF50)} else {Color(0xFF983BB3)})
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 32.dp, start = 16.dp)
                .padding(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Button(
                    colors = ButtonColors("svm"),
                    onClick = { selectedClassifier = "svm" }
                ) { Text("SVM") }
                Button(
                    colors = ButtonColors("knn"),
                    onClick = { selectedClassifier = "knn" }
                ) { Text("KNN") }
                Button(
                    colors = ButtonColors("randomForest"),
                    onClick = { selectedClassifier = "randomForest" },

                ) { Text("Random Forest") }
                var expanded by remember { mutableStateOf(false)}
                Button(
                    onClick = {expanded = true},
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF983BB3))
                ) {
                    Text(
                        personID.ifEmpty {
                            "Select person"
                        }
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = {expanded = false}) {
                    listOf(
                        "person_1",
                        "person_2",
                        "person_3",
                        "person_Test"
                    ).forEach { person ->
                        DropdownMenuItem(
                            text = { Text(person) }, onClick = {
                                personID = person
                                expanded = false
                            })
                    }

                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)

            ) {
                Text(
                    text = "$detectedGesture",
                    color = Color.White,
                    fontSize = 24.sp
                )
            }
            Box(
                modifier = Modifier
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }) {
                        isRecording = !isRecording
                    }
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        if (isRecording) {
                            Color((0xFFD89FEA))
                        } else {
                            Color((0xFF731F8C))
                        }
                    )
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording) {Icons.Default.Stop} else {Icons.Default.Circle},
                    contentDescription = "Recording",
                    tint = Color.White,
                    modifier = Modifier
                        .size(42.dp)
                )
            }
            Text(
                text="Samples: ${sampleCount[currentGesture] ?: 0}",
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp),

                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                @Composable
                fun buttonColorGesture(gestureName: String) = ButtonDefaults.buttonColors(containerColor = if(currentGesture == gestureName) { Color(0xFF4CAF50)} else {Color(0xFF983BB3)})


                Button(
                    colors = buttonColorGesture("fist"),
                    onClick = {currentGesture = "fist"}
                ) {
                    Text("Fist")
                }
                Button(
                    colors = buttonColorGesture("open_hand"),
                    onClick = {currentGesture = "open_hand"}
                ) {
                    Text("Open hand")
                }
                Button(
                    colors = buttonColorGesture("peace"),
                    onClick = {currentGesture = "peace"}
                ) {
                    Text("Peace")
                }
                Button(
                    colors = buttonColorGesture("thumb_up"),
                    onClick = {currentGesture = "thumb_up"}
                ) {
                    Text("Thumb Up")
                }
                Button(
                    colors = buttonColorGesture("ok"),
                    onClick = {currentGesture = "ok"}
                ) {
                    Text("Ok")
                }
            }
        }

    }
}

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun CameraPermission() {
    var granted by remember { mutableStateOf(false) } //check if permission is granted
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        granted = it
    }

    LaunchedEffect(Unit) {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }


    if (granted) {
        CameraScreen()
    } else {
        Text("Camera permission required")
    }
}