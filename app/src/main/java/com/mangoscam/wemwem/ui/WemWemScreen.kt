package com.mangoscam.wemwem.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.mangoscam.wemwem.audio.AudioAnalyzer
import com.mangoscam.wemwem.camera.CameraCaptureController
import com.mangoscam.wemwem.memory.TemporalMemory
import com.mangoscam.wemwem.model.ArtMode
import com.mangoscam.wemwem.sensor.ShakeDetector
import kotlinx.coroutines.delay

@Composable
fun WemWemScreen(
    lifecycleOwner: LifecycleOwner,
    mode: ArtMode,
    onModeChanged: (ArtMode) -> Unit
) {
    val context = LocalContext.current
    val requiredPermissions = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    var permissionsGranted by remember {
        mutableStateOf(requiredPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        })
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        permissionsGranted = requiredPermissions.all { result[it] == true }
    }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) permissionLauncher.launch(requiredPermissions)
    }

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        if (permissionsGranted) {
            ActiveSession(lifecycleOwner, mode, onModeChanged)
        } else {
            PermissionScreen(onRequest = { permissionLauncher.launch(requiredPermissions) })
        }
    }
}

@Composable
private fun ActiveSession(
    lifecycleOwner: LifecycleOwner,
    mode: ArtMode,
    onModeChanged: (ArtMode) -> Unit
) {
    val context = LocalContext.current
    val memory = remember { TemporalMemory(capacity = 36) }
    val audioAnalyzer = remember { AudioAnalyzer(context.applicationContext) }
    val camera = remember {
        CameraCaptureController(
            context = context.applicationContext,
            lifecycleOwner = lifecycleOwner,
            memory = memory,
            audioAnalyzer = audioAnalyzer
        )
    }

    var frozen by remember { mutableStateOf(false) }
    var intensity by remember { mutableFloatStateOf(0.58f) }
    var persistence by remember { mutableFloatStateOf(0.56f) }
    var memoryDepth by remember { mutableFloatStateOf(0.74f) }
    var frameCount by remember { mutableIntStateOf(0) }
    var energy by remember { mutableFloatStateOf(0f) }
    var clearedPulse by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        audioAnalyzer.start()
        camera.start()
        val shakeDetector = ShakeDetector(context.applicationContext) {
            memory.clear()
            clearedPulse += 1
        }
        shakeDetector.start()
        onDispose {
            shakeDetector.stop()
            camera.release()
            audioAnalyzer.stop()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            frameCount = memory.size()
            energy = audioAnalyzer.current().energy
            delay(90)
        }
    }

    val gestureModifier = Modifier
        .pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = { frozen = !frozen },
                onLongPress = { frozen = true }
            )
        }
        .pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) {
                    intensity = (intensity + dragAmount.x / size.width).coerceIn(0f, 1f)
                } else {
                    persistence = (persistence - dragAmount.y / size.height).coerceIn(0f, 1f)
                }
            }
        }
        .pointerInput(Unit) {
            detectTransformGestures { _, _, zoom, _ ->
                memoryDepth = (memoryDepth * zoom).coerceIn(0.08f, 1f)
            }
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(gestureModifier)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                TemporalSculptureView(it).apply {
                    bind(memory, audioAnalyzer)
                }
            },
            update = {
                it.setParameters(
                    mode = mode,
                    frozen = frozen,
                    intensity = intensity,
                    persistence = persistence,
                    memoryDepth = memoryDepth
                )
            }
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WEMWEM",
                    color = Color.White,
                    fontSize = 13.sp,
                    letterSpacing = 3.sp
                )
                Text(
                    text = if (frozen) "FROZEN" else "LIVE",
                    color = if (frozen) Color(0xFFFFF176) else Color.White,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = mode.label,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                letterSpacing = 1.6.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            AudioMeter(energy)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "MEM $frameCount/36  DEPTH ${(memoryDepth * 100).toInt()}%",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "I ${(intensity * 100).toInt()}  P ${(persistence * 100).toInt()}",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
            }
            if (clearedPulse > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "MEMORY ERASED · $clearedPulse",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "VOL ± MODE  ·  DOUBLE TAP FREEZE  ·  SHAKE ERASE",
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 8.sp,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun AudioMeter(energy: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(18) { index ->
            val active = index / 18f <= energy.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(if (active) 8.dp else 3.dp)
                    .background(if (active) Color.White else Color.White.copy(alpha = 0.18f))
            )
            Spacer(Modifier.width(3.dp))
        }
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { onRequest() } },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "WEMWEM",
                color = Color.White,
                fontSize = 18.sp,
                letterSpacing = 5.sp
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "CAMERA + MICROPHONE REQUIRED",
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 9.sp,
                letterSpacing = 1.4.sp
            )
            Box(modifier = Modifier.height(8.dp))
            Text(
                text = "TOUCH TO OPEN PERMISSIONS",
                color = Color.White.copy(alpha = 0.34f),
                fontSize = 8.sp,
                letterSpacing = 1.2.sp
            )
        }
    }
}
