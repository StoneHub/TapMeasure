package com.ardimension

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.ardimension.ar.ARCoreManager
import com.ardimension.camera.CameraPermissionManager
import com.ardimension.camera.FrameCapture
import com.ardimension.config.AppConfig
import com.ardimension.data.database.ARDimensionDatabase
import com.ardimension.data.repository.MeasurementRepository
import com.ardimension.gemini.GeminiClient
import com.ardimension.util.AppLogger
import kotlinx.coroutines.launch

/**
 * Main activity for the AR Dimension app.
 * Handles initialization of AR, camera, and Gemini AI components.
 * Manages permissions and coordinates the measurement workflow.
 */
class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    // Core components
    private lateinit var geminiClient: GeminiClient
    private lateinit var frameCapture: FrameCapture
    private lateinit var arcoreManager: ARCoreManager
    private lateinit var measurementRepository: MeasurementRepository
    private val permissionManager = CameraPermissionManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppLogger.info(TAG, "AR Dimension App starting")

        // Validate configuration
        if (!AppConfig.validateConfiguration()) {
            AppLogger.error(TAG, "App configuration is invalid. Please check local.properties")
        }

        // Initialize components
        initializeComponents()

        // Set up Compose UI
        setContent {
            ARDimensionTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        onRequestPermissions = { requestPermissions() },
                        onStartMeasurement = { startMeasurement() },
                        hasPermissions = permissionManager.checkAllPermissions(this)
                    )
                }
            }
        }
    }

    /**
     * Initializes all core components of the application.
     */
    private fun initializeComponents() {
        try {
            // Initialize Gemini client
            val apiKey = AppConfig.getApiKey()
            geminiClient = GeminiClient(apiKey)
            AppLogger.debug(TAG, "Gemini client initialized")

            // Initialize frame capture
            frameCapture = FrameCapture(this)
            AppLogger.debug(TAG, "Frame capture initialized")

            // Initialize ARCore manager
            arcoreManager = ARCoreManager(this)
            val arInitialized = arcoreManager.initializeSession()
            if (arInitialized) {
                AppLogger.debug(TAG, "ARCore initialized successfully")
            } else {
                AppLogger.error(TAG, "Failed to initialize ARCore")
            }

            // Initialize database and repository
            val database = ARDimensionDatabase.getInstance(this)
            measurementRepository = MeasurementRepository(database.measurementDao())
            AppLogger.debug(TAG, "Database repository initialized")

        } catch (e: Exception) {
            AppLogger.error(TAG, "Error initializing components", e)
        }
    }

    /**
     * Requests necessary permissions from the user.
     */
    private fun requestPermissions() {
        AppLogger.debug(TAG, "Requesting permissions")
        permissionManager.requestCameraPermission(this)
    }

    /**
     * Starts the measurement workflow.
     * This is a placeholder that will be expanded with actual implementation.
     */
    private fun startMeasurement() {
        if (!permissionManager.checkAllPermissions(this)) {
            AppLogger.warn(TAG, "Cannot start measurement: permissions not granted")
            requestPermissions()
            return
        }

        lifecycleScope.launch {
            try {
                AppLogger.info(TAG, "Starting measurement workflow")

                // Start camera capture
                frameCapture.startCapture { bitmap ->
                    AppLogger.debug(TAG, "Frame captured: ${bitmap.width}x${bitmap.height}")

                    // TODO: Process frame with Gemini API
                    // TODO: Update AR overlay with detected dimensions
                }

                // Resume ARCore session
                arcoreManager.resume()

                AppLogger.info(TAG, "Measurement workflow started")

            } catch (e: Exception) {
                AppLogger.error(TAG, "Error starting measurement", e)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppLogger.debug(TAG, "Activity resumed")

        // Resume ARCore if initialized
        if (::arcoreManager.isInitialized) {
            arcoreManager.resume()
        }
    }

    override fun onPause() {
        AppLogger.debug(TAG, "Activity paused")

        // Pause ARCore
        if (::arcoreManager.isInitialized) {
            arcoreManager.pause()
        }

        // Stop frame capture
        if (::frameCapture.isInitialized) {
            lifecycleScope.launch {
                frameCapture.stopCapture()
            }
        }

        super.onPause()
    }

    override fun onDestroy() {
        AppLogger.debug(TAG, "Activity destroyed")

        // Clean up resources
        if (::arcoreManager.isInitialized) {
            arcoreManager.close()
        }

        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        val granted = permissionManager.handlePermissionResult(requestCode, permissions, grantResults)

        if (granted) {
            AppLogger.info(TAG, "Permissions granted")
        } else {
            AppLogger.warn(TAG, "Permissions denied")
        }
    }
}

/**
 * Main screen composable for the AR Dimension app.
 *
 * @param onRequestPermissions Callback to request permissions
 * @param onStartMeasurement Callback to start measurement
 * @param hasPermissions Whether the required permissions are granted
 */
@Composable
fun MainScreen(
    onRequestPermissions: () -> Unit,
    onStartMeasurement: () -> Unit,
    hasPermissions: Boolean
) {
    var permissionsGranted by remember { mutableStateOf(hasPermissions) }
    val context = LocalContext.current

    // Update permissions state when context changes
    DisposableEffect(context) {
        permissionsGranted = CameraPermissionManager().checkAllPermissions(context)
        onDispose { }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "AR Dimension",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Text(
            text = "Intelligent AR measurement app",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (!permissionsGranted) {
            Text(
                text = "Camera permission required",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Button(
                onClick = {
                    onRequestPermissions()
                    permissionsGranted = CameraPermissionManager().checkAllPermissions(context)
                }
            ) {
                Text("Grant Permissions")
            }
        } else {
            Text(
                text = "Ready to measure!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Button(
                onClick = onStartMeasurement
            ) {
                Text("Start Measurement")
            }
        }

        Text(
            text = "Version ${AppConfig.getVersionName()}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 32.dp)
        )
    }
}

/**
 * Material 3 theme for the AR Dimension app.
 */
@Composable
fun ARDimensionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
