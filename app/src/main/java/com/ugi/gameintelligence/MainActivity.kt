package com.ugi.gameintelligence

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ugi.gameintelligence.capture.ScreenCaptureService
import com.ugi.gameintelligence.capture.ScreenCaptureResultStore
import com.ugi.gameintelligence.ocr.GameValueParser
import com.ugi.gameintelligence.ocr.GameValueCandidate
import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.backtesting.WalkForwardHistoricalBaseline
import com.ugi.gameintelligence.core.backtesting.WalkForwardBacktestReport
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.core.simulation.HistoricalResamplingSimulator
import com.ugi.gameintelligence.core.simulation.ResamplingReport
import com.ugi.gameintelligence.crash.CrashAnalysisEngine
import com.ugi.gameintelligence.crash.CrashDistributionAnalysis
import com.ugi.gameintelligence.spin.SpinAnalysisEngine
import com.ugi.gameintelligence.data.local.UgiDatabaseProvider
import com.ugi.gameintelligence.data.backup.ObservationCsvBackupCodec
import com.ugi.gameintelligence.data.backup.ObservationRestoreDeduplicator
import com.ugi.gameintelligence.data.backup.BackupTextReader
import com.ugi.gameintelligence.data.repository.RoomObservationRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val screenCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val consentData = result.data
        if (result.resultCode != Activity.RESULT_OK || consentData == null) {
            ScreenCaptureResultStore.publish(null, "Screen capture permission was not granted.")
        } else {
            startService(Intent(this, com.ugi.gameintelligence.capture.FloatingObserverService::class.java))
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, consentData)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            } catch (error: Exception) {
                stopService(Intent(this, com.ugi.gameintelligence.capture.FloatingObserverService::class.java))
                ScreenCaptureResultStore.publish(
                    null,
                    error.message ?: "Could not start screen analysis.",
                    isStopped = true
                )
            }
        }
    }

    private fun requestScreenCapture() {
        if (!Settings.canDrawOverlays(this)) {
            ScreenCaptureResultStore.publish(
                null,
                "Allow UGI to display over other apps, return here, then tap Start live observer again."
            )
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(settingsIntent)
            return
        }
        ScreenCaptureResultStore.clear()
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = UgiDatabaseProvider.get(applicationContext).observationDao()
        val repository = RoomObservationRepository(dao)
        setContent { UgiApp(repository, ::requestScreenCapture) }
    }
}

@Composable
private fun UgiApp(
    repository: RoomObservationRepository,
    onRequestCapture: () -> Unit
) {
    var selectedGame by remember { mutableStateOf(GameType.CRASH) }
    var valueText by remember { mutableStateOf("") }
    var valueSource by remember { mutableStateOf(ObservationSource.MANUAL) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<GameObservation?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var simulationReport by remember { mutableStateOf<ResamplingReport?>(null) }
    var simulationGame by remember { mutableStateOf<GameType?>(null) }
    var simulationMessage by remember { mutableStateOf<String?>(null) }
    var backtestReport by remember { mutableStateOf<WalkForwardBacktestReport?>(null) }
    var backtestGame by remember { mutableStateOf<GameType?>(null) }
    var backtestMessage by remember { mutableStateOf<String?>(null) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var captureMessage by remember { mutableStateOf<String?>(null) }
    var recognizedText by remember { mutableStateOf("") }
    var ocrCandidates by remember { mutableStateOf<List<GameValueCandidate>>(emptyList()) }
    var selectedOcrCandidates by remember { mutableStateOf<List<GameValueCandidate>>(emptyList()) }
    val captureResult by ScreenCaptureResultStore.result.collectAsState()
    LaunchedEffect(captureResult) {
        val result = captureResult ?: return@LaunchedEffect
        isCapturing = !result.isStopped && result.error == null
        val recognized = result.recognized
        if (result.error != null && recognized == null) {
            captureMessage = result.error
            recognizedText = ""
            ocrCandidates = emptyList()
            selectedOcrCandidates = emptyList()
        } else {
            recognizedText = recognized?.text.orEmpty()
            ocrCandidates = (if (recognized == null) {
                emptyList()
            } else if (selectedGame == GameType.CRASH) {
                GameValueParser.crashCandidates(recognized)
            } else {
                GameValueParser.spinCandidates(recognized)
            }).sortedByDescending { it.relevanceScore }
            selectedOcrCandidates = emptyList()
            if (ocrCandidates.size == 1) {
                valueText = ocrCandidates.first().value.toString()
                valueSource = ObservationSource.SCREEN_OCR
            }
            captureMessage = when {
                result.isStopped && ocrCandidates.isNotEmpty() ->
                    "Observer stopped. Review the last reading and select the values you want to save."
                ocrCandidates.isEmpty() ->
                    result.error ?: "No matching number found. You can enter the value manually."
                else ->
                    "Found ${ocrCandidates.size} candidate(s). Stop the observer to freeze the reading, then review values."
            }
        }
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val observations by repository.observeAll().collectAsState(initial = emptyList())
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = ObservationCsvBackupCodec.encode(observations)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                            writer.write(csv)
                        } ?: error("Could not open the selected backup file.")
                    }
                }.onSuccess {
                    backupMessage = "Backup exported successfully."
                }.onFailure {
                    backupMessage = "Could not export backup. Please try another location."
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val restored = withContext(Dispatchers.IO) {
                        val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                            BackupTextReader.readBounded(it, ObservationCsvBackupCodec.MAX_BACKUP_CHARS)
                        }
                            ?: error("Could not read the selected backup file.")
                        ObservationCsvBackupCodec.decode(csv)
                    }
                    require(restored.size <= 10_000) { "Backup contains too many records." }
                    val newRecords = ObservationRestoreDeduplicator.onlyNew(restored, observations)
                    if (newRecords.isNotEmpty()) repository.addAll(newRecords)
                    newRecords.size
                }.onSuccess { count ->
                    backupMessage = "Restored $count new observation(s). Exact duplicates were skipped; existing records were kept."
                }.onFailure {
                    backupMessage = "Backup could not be restored. Check that it is a valid UGI CSV backup."
                }
            }
        }
    }
    val parsedValue = valueText.toDoubleOrNull()
    val canSave = parsedValue != null && parsedValue.isFinite() && parsedValue >= 0.0
    val report = if (selectedGame == GameType.CRASH) {
        CrashAnalysisEngine.analyze(observations)
    } else {
        SpinAnalysisEngine.analyze(observations)
    }
    val crashDistribution = CrashDistributionAnalysis.analyze(observations)


    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Universal Game Intelligence AI", style = MaterialTheme.typography.headlineSmall)
                Text("Record and review your own historical observations.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameType.values().forEach { game ->
                        val selectGame = {
                            selectedGame = game
                            // Never leave OCR suggestions from one game mode visible in another.
                            ocrCandidates = emptyList()
                            selectedOcrCandidates = emptyList()
                            recognizedText = ""
                            captureMessage = null
                            if (valueSource == ObservationSource.SCREEN_OCR) {
                                valueText = ""
                                valueSource = ObservationSource.MANUAL
                            }
                        }
                        if (selectedGame == game) {
                            Button(onClick = selectGame, enabled = !isCapturing) { Text(game.name) }
                        } else {
                            TextButton(onClick = selectGame, enabled = !isCapturing) { Text(game.name) }
                        }
                    }
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it; valueSource = ObservationSource.MANUAL; message = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (selectedGame == GameType.CRASH) "Crash multiplier" else "Spin result (number)") },
                    singleLine = true
                )
                Button(
                    onClick = {
                        isCapturing = true
                        captureMessage = "Waiting for Android screen-capture permission."
                        onRequestCapture()
                    },
                    enabled = !isCapturing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isCapturing) "Live observer active • use floating Stop" else "Start live observer over game")
                }
                Text(
                    "Allow display-over-other-apps and screen sharing when Android asks. UGI samples the screen locally while the floating panel is active; frames are not saved or uploaded.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (isCapturing) {
                    TextButton(
                        onClick = {
                            context.startService(
                                Intent(context, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_STOP)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Stop observer and review last reading") }
                }
                captureMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                if (ocrCandidates.isNotEmpty()) {
                    Text("OCR candidates — stop the observer, then select only the actual past results you want to save (up to 500):")
                    ocrCandidates.take(500).forEach { candidate ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TextButton(
                                enabled = !isCapturing,
                                onClick = {
                                    valueText = candidate.value.toString()
                                    valueSource = ObservationSource.SCREEN_OCR
                                    message = "Review the value, then save it manually."
                                }
                            ) {
                                Column {
                                    Text("Use ${candidate.value} • score ${candidate.relevanceScore}")
                                    if (candidate.lineText.isNotBlank()) {
                                        Text(candidate.lineText, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            TextButton(
                                enabled = !isCapturing,
                                onClick = {
                                    selectedOcrCandidates = if (candidate in selectedOcrCandidates) {
                                        selectedOcrCandidates - candidate
                                    } else {
                                        selectedOcrCandidates + candidate
                                    }
                                }
                            ) {
                                Text(if (candidate in selectedOcrCandidates) "Selected ✓" else "Add to history")
                            }
                        }
                    }
                    if (selectedOcrCandidates.isNotEmpty()) {
                        Text("${selectedOcrCandidates.size} reviewed candidate(s) selected for local history.")
                        Button(
                            onClick = {
                                // Preserve the OCR screen's top-to-bottom order so timestamps
                                // reflect the order in which the visible history was presented.
                                val batch = selectedOcrCandidates.sortedWith(
                                    compareBy<GameValueCandidate> { it.lineIndex }
                                        .thenBy { it.left ?: Int.MAX_VALUE }
                                )
                                isSaving = true
                                scope.launch {
                                    try {
                                        val baseTime = System.currentTimeMillis()
                                        repository.addAll(batch.mapIndexed { index, candidate ->
                                            GameObservation(
                                                gameType = selectedGame,
                                                value = candidate.value,
                                                observedAtEpochMillis = baseTime + index,
                                                source = ObservationSource.SCREEN_OCR,
                                                confidence = 1.0,
                                                isVerified = true
                                            )
                                        })
                                        selectedOcrCandidates = emptyList()
                                        message = "Saved ${batch.size} reviewed OCR value(s) to this device."
                                    } catch (_: Exception) {
                                        message = "Could not save the selected values. Please try again."
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isSaving) "Saving selected values…" else "Save selected values to history")
                        }
                    }
                }
                if (recognizedText.isNotBlank()) {
                    Text("Recognized screen text", style = MaterialTheme.typography.titleSmall)
                    Text(recognizedText.take(500), style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val value = parsedValue ?: return@Button
                        isSaving = true
                        scope.launch {
                            try {
                                repository.add(
                                    GameObservation(
                                        gameType = selectedGame,
                                        value = value,
                                        observedAtEpochMillis = System.currentTimeMillis(),
                                        source = valueSource,
                                        confidence = 1.0,
                                        isVerified = true
                                    )
                                )
                                valueText = ""
                                valueSource = ObservationSource.MANUAL
                                message = "Observation saved on this device."
                            } catch (_: Exception) {
                                message = "Could not save observation. Please try again."
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    enabled = canSave && !isSaving
                ) {
                    Text(if (isSaving) "Saving…" else "Save observation")
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                Text("${selectedGame.name} historical summary", style = MaterialTheme.typography.titleMedium)
                Text(
                    "These statistics describe past recorded results only. They do not predict or guarantee the next game outcome.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                val stats = report.statistics
                if (stats == null) {
                    Text("Add observations to see descriptive statistics.")
                } else {
                    Text("Count: ${stats.count}  •  Average: ${"%.2f".format(stats.mean)}")
                    Text("Median: ${"%.2f".format(stats.median)}  •  Range: ${stats.minimum}–${stats.maximum}")
                    stats.sampleStandardDeviation?.let {
                        Text("Sample standard deviation: ${"%.2f".format(it)}")
                    }
                }
                if (selectedGame == GameType.CRASH) {
                    Text("Crash multiplier distribution", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Observed history only • percentages describe saved records, not the chance of the next round.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (crashDistribution.observationCount == 0) {
                        Text("Save reviewed Crash results to build this distribution.")
                    } else {
                        Text("Based on ${crashDistribution.observationCount} saved Crash results")
                        crashDistribution.bands.forEach { band ->
                            Text("${band.label}: ${band.count} results • ${"%.1f".format(band.percentageOfRecorded)}%")
                        }
                    }
                }
                Button(
                    onClick = {
                        val history = observations.filter { it.gameType == selectedGame }.map { it.value }
                        if (history.isEmpty()) {
                            simulationReport = null
                            simulationGame = null
                            simulationMessage = "Record at least one ${selectedGame.name} result before running the resampling demo."
                        } else {
                            runCatching {
                                HistoricalResamplingSimulator.simulate(history = history)
                            }.onSuccess {
                                simulationReport = it
                                simulationGame = selectedGame
                                simulationMessage = null
                            }.onFailure {
                                simulationReport = null
                                simulationGame = null
                                simulationMessage = "The resampling demo could not be completed."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Run historical resampling demo")
                }
                Text(
                    "This repeatedly resamples your saved history. It is a statistical demonstration, not a prediction of future results.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                simulationMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                if (simulationGame == selectedGame) {
                    simulationReport?.let { simulated ->
                        Text("Resampling demo • ${simulated.trialCount} trials", style = MaterialTheme.typography.titleSmall)
                        Text("Average of simulated means: ${"%.2f".format(simulated.averageOfSimulatedMeans)}")
                        Text("Median simulated mean: ${"%.2f".format(simulated.medianOfSimulatedMeans)}")
                        Text("Simulated mean range: ${"%.2f".format(simulated.lowestSimulatedMean)}–${"%.2f".format(simulated.highestSimulatedMean)}")
                    }
                }
                Button(
                    onClick = {
                        backtestReport = WalkForwardHistoricalBaseline.evaluate(
                            observations = observations,
                            gameType = selectedGame,
                            minimumTrainingObservations = 5
                        )
                        backtestGame = selectedGame
                        backtestMessage = if (backtestReport == null) {
                            "At least 6 observations across distinct timestamps are needed for this historical evaluation."
                        } else {
                            null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Run chronological history check")
                }
                Text(
                    "This retrospective check compares each result with the average of earlier records only. It does not forecast future outcomes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                backtestMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                if (backtestGame == selectedGame) {
                    backtestReport?.let { checked ->
                        Text("Chronological baseline • ${checked.evaluatedObservationCount} evaluated records", style = MaterialTheme.typography.titleSmall)
                        Text("Earlier training records: ${checked.trainingObservationCount}")
                        Text("Mean absolute difference: ${"%.2f".format(checked.meanAbsoluteError)}")
                        Text("Median absolute difference: ${"%.2f".format(checked.medianAbsoluteError)}")
                        Text("Difference range: ${"%.2f".format(checked.minimumAbsoluteError)}–${"%.2f".format(checked.maximumAbsoluteError)}")
                    }
                }
                Text("Local backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Export or restore a versioned CSV backup. Restored records are added as new entries; existing records are not overwritten.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { exportLauncher.launch("ugi-observations-backup.csv") }) {
                        Text("Export CSV")
                    }
                    TextButton(onClick = {
                        importLauncher.launch(arrayOf("text/*", "application/vnd.ms-excel"))
                    }) {
                        Text("Restore CSV")
                    }
                }
                backupMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                Text("Saved observations (${observations.size})", style = MaterialTheme.typography.titleMedium)
                if (observations.isEmpty()) {
                    Text("No observations yet. Add a result above to begin.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(observations, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.gameType.name}: ${item.value}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Recorded " + SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                            .format(Date(item.observedAtEpochMillis))
                                    )
                                    Text("${if (item.source == ObservationSource.SCREEN_OCR) "Screen OCR" else "Manual entry"} • ${if (item.isVerified) "Reviewed" else "Unverified"}")
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { pendingDelete = item }) {
                                            Text("Delete ${item.gameType.name} ${item.value}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        pendingDelete?.let { item ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Delete observation?") },
                text = { Text("This will permanently remove the recorded ${item.gameType.name} value ${item.value} from this device.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDelete = null
                            scope.launch {
                                runCatching { repository.delete(item.id) }
                                    .onSuccess { message = "Observation deleted." }
                                    .onFailure { message = "Could not delete observation. Please try again." }
                            }
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

