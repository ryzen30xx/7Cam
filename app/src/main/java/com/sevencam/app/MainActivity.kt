package com.sevencam.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.util.Rational
import android.util.Size
import android.view.View
import android.view.WindowManager
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class AlwaysActiveLifecycleOwner : LifecycleOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)

    init {
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
}

class MainActivity : AppCompatActivity() {

    private lateinit var cameraExecutor: ExecutorService
    private var mjpegServer: MjpegServer? = null
    private var isServerRunning = false
    private var lastFrameTime = 0L

    private lateinit var tvServerStatus: TextView
    private lateinit var tvIpAddress: TextView
    private lateinit var btnToggleServer: MaterialButton
    private lateinit var swKeepScreenOn: SwitchMaterial
    private lateinit var viewFinder: PreviewView
    private lateinit var tvLogs: TextView
    private lateinit var svLogs: ScrollView
    private val activeLifecycleOwner = AlwaysActiveLifecycleOwner()
    private val jpegOutputStream = ByteArrayOutputStream(1024 * 512) // 512KB pre-allocated

    private val inactivityHandler = Handler(Looper.getMainLooper())
    private val ecoModeRunnable = Runnable { enableEcoMode() }

    private var batteryTemperature: Float = 0f
    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val temp = intent.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0)
            batteryTemperature = temp / 10f
        }
    }

    private val tempHandler = Handler(Looper.getMainLooper())
    private val tempRunnable = object : Runnable {
        override fun run() {
            if (isServerRunning) {
                mjpegServer?.setTemperature(getDeviceTemperature())
            }
            tempHandler.postDelayed(this, 3000)
        }
    }

    private fun getDeviceTemperature(): Float {
        var maxTemp = 0f
        try {
            val dir = java.io.File("/sys/class/thermal/")
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("thermal_zone")) {
                        try {
                            val tempFile = java.io.File(file, "temp")
                            if (tempFile.canRead()) {
                                val tempStr = tempFile.readText().trim()
                                if (tempStr.isNotEmpty()) {
                                    var temp = tempStr.toFloat()
                                    if (temp > 1000) temp /= 1000f
                                    if (temp > maxTemp && temp < 120) {
                                        maxTemp = temp
                                    }
                                }
                            }
                        } catch (e: Exception) { }
                    }
                }
            }
        } catch (e: Exception) { }
        return if (maxTemp > 0f) maxTemp else batteryTemperature
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        tvServerStatus = findViewById(R.id.tvServerStatus)
        tvIpAddress = findViewById(R.id.tvIpAddress)
        btnToggleServer = findViewById(R.id.btnToggleServer)
        swKeepScreenOn = findViewById(R.id.swKeepScreenOn)
        viewFinder = findViewById(R.id.cameraSurfaceView)
        tvLogs = findViewById(R.id.tvLogs)
        svLogs = findViewById(R.id.svLogs)

        swKeepScreenOn.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                logMessage("Keep Screen On: Enabled")
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                logMessage("Keep Screen On: Disabled")
            }
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        btnToggleServer.setOnClickListener {
            toggleServer()
        }

        if (allPermissionsGranted()) {
            startCamera(this)
        } else {
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS
            )
        }

        checkBatteryOptimization()
        updateIpAddress()

        // Initialize Eco Mode
        val btnEcoMode = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnEcoMode)
        val ecoModeOverlay = findViewById<android.view.View>(R.id.ecoModeOverlay)

        btnEcoMode.setOnClickListener {
            enableEcoMode()
        }

        var lastClickTime: Long = 0
        ecoModeOverlay.setOnClickListener {
            val clickTime = System.currentTimeMillis()
            if (clickTime - lastClickTime < 300) { // Double tap
                disableEcoMode()
            }
            lastClickTime = clickTime
        }
        
        resetInactivityTimer()

        registerReceiver(batteryReceiver, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        tempRunnable.run()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        resetInactivityTimer()
        return super.dispatchTouchEvent(ev)
    }

    private fun resetInactivityTimer() {
        inactivityHandler.removeCallbacks(ecoModeRunnable)
        inactivityHandler.postDelayed(ecoModeRunnable, 30_000) // 30 seconds
    }

    private fun enableEcoMode() {
        val layoutParams = window.attributes
        layoutParams.screenBrightness = 0.0f // BRIGHTNESS_OVERRIDE_OFF
        window.attributes = layoutParams
        findViewById<android.view.View>(R.id.ecoModeOverlay).visibility = android.view.View.VISIBLE
        logMessage("Eco Mode auto-enabled.")
    }

    private fun disableEcoMode() {
        val layoutParams = window.attributes
        layoutParams.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = layoutParams
        findViewById<android.view.View>(R.id.ecoModeOverlay).visibility = android.view.View.GONE
        logMessage("Eco Mode disabled.")
        resetInactivityTimer()
    }
    
    private fun logMessage(msg: String) {
        runOnUiThread {
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            tvLogs.append("[$time] $msg\n")
            svLogs.post { svLogs.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    private fun toggleServer() {
        if (!allPermissionsGranted()) {
            logMessage("Error: Missing permissions!")
            Toast.makeText(this, "Vui lòng cấp quyền (Camera/Notifications) trước khi khởi động server!", Toast.LENGTH_LONG).show()
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS
            )
            return
        }

        if (isServerRunning) {
            mjpegServer?.stop()
            mjpegServer = null
            isServerRunning = false
            btnToggleServer.text = "START SERVER"
            tvServerStatus.text = "Server Status: Stopped"
            logMessage("Server stopped.")
            stopService(Intent(this, KeepAliveService::class.java))
            startCamera(this)
        } else {
            try {
                mjpegServer = MjpegServer(8080) { msg ->
                    logMessage(msg)
                }
                mjpegServer?.setTemperature(getDeviceTemperature())
                mjpegServer?.start()
                isServerRunning = true
                btnToggleServer.text = "STOP SERVER"
                tvServerStatus.text = "Server Status: Running"
                logMessage("Server started on port 8080")
                updateIpAddress()
                
                val serviceIntent = Intent(this, KeepAliveService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                startCamera(this)
            } catch (e: Exception) {
                logMessage("Failed to start server: ${e.message}")
                Toast.makeText(this, "Failed to start server: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startCamera(owner: LifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(viewFinder.surfaceProvider)
                }

            val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                .build()

            val imageAnalyzer = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { image ->
                        if (isServerRunning) {
                            processImageProxy(image)
                        } else {
                            image.close()
                        }
                    }
                }

            val orientationEventListener = object : android.view.OrientationEventListener(this as Context) {
                override fun onOrientationChanged(orientation : Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return
                    val rotation = when (orientation) {
                        in 45..134 -> android.view.Surface.ROTATION_270
                        in 135..224 -> android.view.Surface.ROTATION_180
                        in 225..314 -> android.view.Surface.ROTATION_90
                        else -> android.view.Surface.ROTATION_0
                    }
                    imageAnalyzer.targetRotation = rotation
                }
            }
            orientationEventListener.enable()

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    owner, cameraSelector, preview, imageAnalyzer
                )
                logMessage("Camera bound to lifecycle: ${owner.javaClass.simpleName}")
            } catch (exc: Exception) {
                logMessage("Camera binding failed: ${exc.message}")
                Log.e(TAG, "Use case binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private var isFirstFrameLogged = false

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    private fun processImageProxy(image: ImageProxy) {
        try {
            val bitmap = image.toBitmap()
            val rotationDegrees = image.imageInfo.rotationDegrees

            val matrix = Matrix()
            if (rotationDegrees != 0) {
                matrix.postRotate(rotationDegrees.toFloat())
            }

            val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

            val currentScale = mjpegServer?.getScale() ?: 1.0f
            var finalBitmap = rotatedBitmap
            if (currentScale < 1.0f) {
                val newWidth = (finalBitmap.width * currentScale).toInt()
                val newHeight = (finalBitmap.height * currentScale).toInt()
                if (newWidth > 0 && newHeight > 0) {
                    finalBitmap = Bitmap.createScaledBitmap(finalBitmap, newWidth, newHeight, true)
                }
            }

            jpegOutputStream.reset()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 40, jpegOutputStream)
            val imageBytes = jpegOutputStream.toByteArray()

            mjpegServer?.updateFrame(imageBytes, finalBitmap.width, finalBitmap.height)

            if (!isFirstFrameLogged) {
                logMessage("First camera frame processed successfully!")
                isFirstFrameLogged = true
            }

            rotatedBitmap.recycle()
            if (bitmap != rotatedBitmap) {
                bitmap.recycle()
            }
        } catch (e: Exception) {
            logMessage("Error processing image: ${e.message}")
            Log.e(TAG, "Error processing image", e)
        } finally {
            image.close()
        }
    }

    private fun updateIpAddress() {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val ipAddress = wifiManager.connectionInfo.ipAddress
        if (ipAddress == 0) {
            tvIpAddress.text = "No Wi-Fi Connection"
        } else {
            val ipString = String.format(
                "%d.%d.%d.%d",
                ipAddress and 0xff,
                ipAddress shr 8 and 0xff,
                ipAddress shr 16 and 0xff,
                ipAddress shr 24 and 0xff
            )
            tvIpAddress.text = "http://$ipString:8080"
        }
    }

    private fun checkBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent()
            val packageName = packageName
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                intent.action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }
        }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera(this)
            } else {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isServerRunning && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(3, 4))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        val controlPanel = findViewById<View>(R.id.btnToggleServer).parent as View
        if (isInPictureInPictureMode) {
            controlPanel.visibility = View.GONE
        } else {
            controlPanel.visibility = View.VISIBLE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(batteryReceiver)
        tempHandler.removeCallbacks(tempRunnable)
        cameraExecutor.shutdown()
        mjpegServer?.stop()
        stopService(Intent(this, KeepAliveService::class.java))
    }

    companion object {
        private const val TAG = "7Cam"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = mutableListOf(Manifest.permission.CAMERA).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }
}
