package com.hernan.fiscela.basemovil.ui.camera

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.hernan.fiscela.basemovil.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executor

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    onImageCaptured: (Uri) -> Unit,
    onError: (String) -> Unit
) {
    val permissionState = rememberPermissionState(permission = Manifest.permission.CAMERA)

    LaunchedEffect(Unit) {
        if (!permissionState.status.isGranted) {
            permissionState.launchPermissionRequest()
        }
    }

    when {
        permissionState.status.isGranted -> {
            CameraContent(
                onImageCaptured = onImageCaptured,
                onError = { exception -> onError(exception.message ?: "Error desconocido en cámara") }
            )
        }
        else -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Se requiere permiso de cámara",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp)
                    )
                    Button(onClick = { permissionState.launchPermissionRequest() }) {
                        Text("Otorgar Permiso de Cámara")
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraContent(
    onImageCaptured: (Uri) -> Unit,
    onError: (ImageCaptureException) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    val cameraExecutor = remember { ContextCompat.getMainExecutor(context) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        imageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .build()

                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )

                        android.util.Log.d("CameraScreen", "✅ Cámara inicializada correctamente")
                    } catch (e: Exception) {
                        android.util.Log.e("CameraScreen", "❌ Error al iniciar cámara: ${e.message}")
                        onError(ImageCaptureException(
                            ImageCapture.ERROR_UNKNOWN,
                            "Error al iniciar cámara: ${e.message}",
                            e
                        ))
                    }
                }, cameraExecutor)

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            IconButton(
                onClick = {
                    imageCapture?.let { capture ->
                        takePhoto(
                            imageCapture = capture,
                            context = context,
                            executor = cameraExecutor,
                            onImageCaptured = onImageCaptured,
                            onError = onError
                        )
                    }
                },
                modifier = Modifier.size(72.dp)
            ) {
                Icon(
                    Icons.Default.PhotoCamera,
                    contentDescription = "Tomar Foto",
                    modifier = Modifier.size(72.dp)
                )
            }
        }
    }
}

// ✅ FUNCIÓN CORREGIDA: Mejores verificaciones
private fun takePhoto(
    imageCapture: ImageCapture,
    context: Context,
    executor: Executor,
    onImageCaptured: (Uri) -> Unit,
    onError: (ImageCaptureException) -> Unit
) {
    android.util.Log.d("CameraScreen", "📸 Iniciando captura de foto...")

    try {
        val photoFile = File.createTempFile(
            "IMG_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())}",
            ".jpg",
            context.cacheDir
        )

        android.util.Log.d("CameraScreen", "📁 Archivo temporal creado: ${photoFile.absolutePath}")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    android.util.Log.d("CameraScreen", "📸 Foto capturada")

                    // ✅ VERIFICACIÓN: Comprobar que el archivo existe y tiene contenido
                    if (photoFile.exists()) {
                        val fileSize = photoFile.length()
                        android.util.Log.d("CameraScreen", "✅ Archivo existe: ${photoFile.absolutePath}")
                        android.util.Log.d("CameraScreen", "✅ Tamaño: $fileSize bytes")

                        if (fileSize > 0) {
                            val savedUri = Uri.fromFile(photoFile)
                            android.util.Log.d("CameraScreen", "✅ URI generada: $savedUri")
                            onImageCaptured(savedUri)
                        } else {
                            android.util.Log.e("CameraScreen", "❌ El archivo está vacío")
                            onError(ImageCaptureException(
                                ImageCapture.ERROR_FILE_IO,
                                "El archivo de imagen está vacío",
                                null
                            ))
                        }
                    } else {
                        android.util.Log.e("CameraScreen", "❌ El archivo no existe")
                        onError(ImageCaptureException(
                            ImageCapture.ERROR_FILE_IO,
                            "El archivo de imagen no se creó correctamente",
                            null
                        ))
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    android.util.Log.e("CameraScreen", "❌ Error al capturar: ${exception.message}")
                    exception.printStackTrace()
                    onError(exception)
                }
            }
        )
    } catch (e: Exception) {
        android.util.Log.e("CameraScreen", "❌ Error al crear archivo temporal: ${e.message}")
        e.printStackTrace()
        onError(ImageCaptureException(
            ImageCapture.ERROR_FILE_IO,
            "Error al crear archivo temporal: ${e.message}",
            e
        ))
    }
}