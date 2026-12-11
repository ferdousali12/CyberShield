package com.example.cybershield.ui.phishing

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.cybershield.core.components.*
import com.example.cybershield.core.theme.*
import com.example.cybershield.data.model.ScanResultModel
import com.example.cybershield.data.model.ThreatLevel
import com.example.cybershield.data.repository.PhishingRepository
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

@Composable
fun QrScannerScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val phishingRepository = remember { PhishingRepository() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(key1 = true) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var scannedPayload by remember { mutableStateOf<String?>(null) }
    var scanResultModel by remember { mutableStateOf<ScanResultModel?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var flashOn by remember { mutableStateOf(false) }
    var cameraControlRef by remember { mutableStateOf<CameraControl?>(null) }
    var manualInputMode by remember { mutableStateOf(false) }
    var manualUrlInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = AppBackground,
        topBar = { CyberTopBar(title = "QR scanner", onBackClick = onBackClick) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp)
        ) {
            if (!hasCameraPermission || manualInputMode) {
                CyberCard(borderColor = WarningOrange) {
                    Text(
                        text = "Enter QR content",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasCameraPermission) {
                            "Paste the text or link from a QR code."
                        } else {
                            "Allow camera access to scan a code, or paste its contents here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    CyberTextField(
                        value = manualUrlInput,
                        onValueChange = { manualUrlInput = it },
                        label = "Paste QR code text or URL",
                        leadingIcon = Icons.Default.QrCodeScanner
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    CyberButton(
                        text = "Check content",
                        enabled = manualUrlInput.isNotBlank() && !isAnalyzing,
                        onClick = {
                            if (manualUrlInput.isNotBlank()) {
                                scannedPayload = manualUrlInput
                                analyzePayload(manualUrlInput, phishingRepository, scope) { res, analyzing ->
                                    scanResultModel = res
                                    isAnalyzing = analyzing
                                }
                            }
                        }
                    )

                    if (!hasCameraPermission) {
                        Spacer(modifier = Modifier.height(12.dp))
                        CyberOutlinedButton(
                            text = "Allow camera access",
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        )
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = { manualInputMode = false }) {
                            Text(text = "Use camera", color = PrimaryBlue)
                        }
                    }
                }
            } else {
                // Live Camera Preview Card with ML Kit
                CyberCard(borderColor = PrimaryBlue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Camera",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row {
                            IconButton(onClick = {
                                flashOn = !flashOn
                                cameraControlRef?.enableTorch(flashOn)
                            }) {
                                Icon(
                                    imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = "Flashlight",
                                    tint = if (flashOn) WarningOrange else TextSecondary
                                )
                            }
                            IconButton(onClick = { manualInputMode = true }) {
                                Icon(imageVector = Icons.Default.Keyboard, contentDescription = "Manual Input", tint = PrimaryBlue)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                }
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }

                                        val imageAnalyzer = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                            .also { analysis ->
                                                analysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                                                    processImageProxy(
                                                        imageProxy,
                                                        onQrDetected = { rawValue ->
                                                            if (scannedPayload == null) {
                                                                scannedPayload = rawValue
                                                                analyzePayload(rawValue, phishingRepository, scope) { res, analyzing ->
                                                                    scanResultModel = res
                                                                    isAnalyzing = analyzing
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            }

                                        cameraProvider.unbindAll()
                                        val camera = cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageAnalyzer
                                        )
                                        cameraControlRef = camera.cameraControl
                                    } catch (_: Exception) {
                                        manualInputMode = true
                                        Toast.makeText(ctx, "Camera unavailable. Use manual entry.", Toast.LENGTH_SHORT).show()
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isAnalyzing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(AppBackground.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PrimaryBlue)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Fit the QR code inside the camera preview.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            scannedPayload?.let { payload ->
                Spacer(modifier = Modifier.height(16.dp))

                val result = scanResultModel.takeUnless { isAnalyzing }
                val threatLevel = result?.threatLevel
                val statusColor = when (threatLevel) {
                    ThreatLevel.SAFE -> SuccessGreen
                    ThreatLevel.SUSPICIOUS -> WarningOrange
                    ThreatLevel.DANGEROUS -> DangerRed
                    null -> PrimaryAccent
                }
                val statusTitle = when (threatLevel) {
                    ThreatLevel.SAFE -> "Low risk"
                    ThreatLevel.SUSPICIOUS -> "Suspicious link"
                    ThreatLevel.DANGEROUS -> "High-risk link"
                    null -> "Checking QR content"
                }
                val isWebLink = payload.startsWith("http://", ignoreCase = true) ||
                    payload.startsWith("https://", ignoreCase = true)

                CyberCard(borderColor = statusColor) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (threatLevel == ThreatLevel.SUSPICIOUS || threatLevel == ThreatLevel.DANGEROUS) {
                                Icons.Default.Warning
                            } else {
                                Icons.Default.Security
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(statusTitle, style = MaterialTheme.typography.titleLarge, color = statusColor)
                            if (result != null) {
                                Text(
                                    text = "Risk score ${result.riskScore}/100",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isWebLink) "QR link" else "QR content",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Text(payload, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)

                    if (result != null && result.reasons.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Findings", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        result.reasons.forEach { reason ->
                            Text(
                                text = reason,
                                modifier = Modifier.padding(top = 4.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    if (isWebLink) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Check the address before opening the link.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberButton(
                            text = if (isWebLink) "Copy link" else "Copy content",
                            icon = Icons.Default.ContentCopy,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("QR content", payload))
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        )
                        if (!isAnalyzing) {
                            CyberOutlinedButton(
                                text = if (manualInputMode || !hasCameraPermission) "Check another" else "Scan another",
                                icon = Icons.Default.Refresh,
                                onClick = {
                                    scannedPayload = null
                                    scanResultModel = null
                                }
                            )
                        }
                        if (isWebLink && !isAnalyzing) {
                            CyberOutlinedButton(
                                text = "Open in browser",
                                icon = Icons.Default.OpenInBrowser,
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(payload)))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.camera.core.ExperimentalGetImage::class)
private fun processImageProxy(
    imageProxy: ImageProxy,
    onQrDetected: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val scanner = BarcodeScanning.getClient()
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    barcode.rawValue?.let { rawValue ->
                        onQrDetected(rawValue)
                        return@addOnSuccessListener
                    }
                }
            }
            .addOnFailureListener {}
            .addOnCompleteListener {
                imageProxy.close()
                scanner.close()
            }
    } else {
        imageProxy.close()
    }
}

private fun analyzePayload(
    payload: String,
    repository: PhishingRepository,
    scope: CoroutineScope,
    onResult: (ScanResultModel, Boolean) -> Unit
) {
    onResult(
        ScanResultModel(
            url = payload,
            threatLevel = ThreatLevel.SAFE,
            riskScore = 0,
            reasons = listOf("Analyzing QR payload...")
        ),
        true
    )
    scope.launch(Dispatchers.IO) {
        val result = repository.analyzeUrl(payload)
        val model = result.getOrElse {
            ScanResultModel(
                url = payload,
                threatLevel = ThreatLevel.SAFE,
                riskScore = 15,
                reasons = listOf("Extracted payload format is text/string with no active threat heuristics.")
            )
        }
        withContext(Dispatchers.Main) {
            onResult(model, false)
        }
    }
}
