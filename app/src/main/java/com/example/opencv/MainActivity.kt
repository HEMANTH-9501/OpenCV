package com.example.opencv

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.SurfaceView
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.opencv.android.*
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

class MainActivity : AppCompatActivity(), CameraBridgeViewBase.CvCameraViewListener2 {

    private val cameraPermissionCode = 100
    private var javaCameraView: CameraBridgeViewBase? = null
    private var rgba: Mat? = null

    // JNI declarations with safe initialization
    private external fun stringFromJNI(): String
    private external fun processFrame(addrRgba: Long)
    private external fun detectEdges(addrRgba: Long, addrGray: Long): Int

    private var isJNILoaded = false

    companion object {
        init {
            try {
                System.loadLibrary("opencv-native")
                Log.d("MainActivity", "✅ Native library loaded successfully")
            } catch (e: Exception) {
                Log.e("MainActivity", "❌ Error loading native library: ${e.message}")
            }
        }
    }

    private val loaderCallback = object : BaseLoaderCallback(this) {
        override fun onManagerConnected(status: Int) {
            when (status) {
                LoaderCallbackInterface.SUCCESS -> {
                    Log.i("MainActivity", "OpenCV loaded successfully")

                    // Test JNI after OpenCV is loaded
                    testJNI()

                    javaCameraView?.enableView()
                }
                else -> {
                    super.onManagerConnected(status)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_main)

        // Initialize camera view
        javaCameraView = findViewById(R.id.javaCameraView)
        javaCameraView?.visibility = SurfaceView.VISIBLE
        javaCameraView?.setCvCameraViewListener(this)

        Log.d("MainActivity", "App started successfully")
        checkCameraPermission()
    }

    private fun testJNI() {
        try {
            val jniMessage = stringFromJNI()
            Log.d("MainActivity", "✅ JNI Test: $jniMessage")
            isJNILoaded = true
        } catch (e: UnsatisfiedLinkError) {
            Log.e("MainActivity", "❌ JNI not available: ${e.message}")
            isJNILoaded = false
        } catch (e: Exception) {
            Log.e("MainActivity", "❌ JNI error: ${e.message}")
            isJNILoaded = false
        }
    }

    override fun onResume() {
        super.onResume()
        if (!OpenCVLoader.initDebug()) {
            Log.d("MainActivity", "Internal OpenCV library not found. Using OpenCV Manager")
            OpenCVLoader.initAsync(OpenCVLoader.OPENCV_VERSION, this, loaderCallback)
        } else {
            Log.d("MainActivity", "OpenCV library found inside package. Using it!")
            loaderCallback.onManagerConnected(LoaderCallbackInterface.SUCCESS)
        }
    }

    override fun onPause() {
        super.onPause()
        javaCameraView?.disableView()
    }

    override fun onDestroy() {
        super.onDestroy()
        javaCameraView?.disableView()
        rgba?.release()
    }

    override fun onCameraViewStarted(width: Int, height: Int) {
        rgba = Mat(height, width, CvType.CV_8UC4)
        Log.d("MainActivity", "Camera started: ${width}x$height")
    }

    override fun onCameraViewStopped() {
        rgba?.release()
        rgba = null
        Log.d("MainActivity", "Camera stopped")
    }

    override fun onCameraFrame(inputFrame: CameraBridgeViewBase.CvCameraViewFrame?): Mat {
        inputFrame?.let { frame ->
            rgba = frame.rgba()

            if (isJNILoaded) {
                try {
                    // Try using JNI for processing
                    processFrame(rgba!!.nativeObjAddr)
                    Log.d("MainActivity", "Using JNI processing")
                } catch (e: Exception) {
                    Log.e("MainActivity", "JNI processing failed, using Java fallback")
                    performJavaProcessing()
                }
            } else {
                // Use Java processing as fallback
                performJavaProcessing()
            }

            return rgba!!
        }
        return Mat()
    }

    private fun performJavaProcessing() {
        rgba?.let { mat ->
            // Simple OpenCV processing in Java
            val centerX = mat.cols() / 2
            val centerY = mat.rows() / 2
            val radius = Math.min(centerX, centerY) / 4

            // Draw a circle
            Imgproc.circle(mat,
                org.opencv.core.Point(centerX.toDouble(), centerY.toDouble()),
                radius.toDouble(),
                org.opencv.core.Scalar(0.0, 255.0, 0.0, 255.0), 5
            )

            // Add text with JNI status
            val jniStatus = if (isJNILoaded) "JNI: ✅ Working" else "JNI: ❌ Java Fallback"
            Imgproc.putText(mat, jniStatus,
                org.opencv.core.Point(50.0, 50.0),
                org.opencv.core.Core.FONT_HERSHEY_SIMPLEX, 0.7,
                org.opencv.core.Scalar(255.0, 0.0, 0.0, 255.0), 2
            )

            Imgproc.putText(mat, "OpenCV Camera Feed",
                org.opencv.core.Point(50.0, 100.0),
                org.opencv.core.Core.FONT_HERSHEY_SIMPLEX, 1.0,
                org.opencv.core.Scalar(0.0, 255.0, 255.0, 255.0), 2
            )
        }
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                cameraPermissionCode
            )
        } else {
            Log.d("MainActivity", "Camera permission already granted")
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            cameraPermissionCode -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("MainActivity", "Camera permission granted")
                } else {
                    Log.e("MainActivity", "Camera permission denied")
                }
            }
        }
    }
}