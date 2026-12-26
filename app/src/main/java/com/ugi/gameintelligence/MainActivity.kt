package com.ugi.gameintelligence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ugi.gameintelligence.core.domain.GameObservation
import com.ugi.gameintelligence.core.domain.GameType
import com.ugi.gameintelligence.core.domain.ObservationSource
import com.ugi.gameintelligence.crash.CrashAnalysisEngine
import com.ugi.gameintelligence.spin.SpinAnalysisEngine
import com.ugi.gameintelligence.data.local.UgiDatabaseProvider
import com.ugi.gameintelligence.data.repository.RoomObservationRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = UgiDatabaseProvider.get(applicationContext).observationDao()
        val repository = RoomObservationRepository(dao)
        setContent { UgiApp(repository) }
    }
}

@Composable
private fun UgiApp(repository: RoomObservationRepository) {
    var selectedGame by remember { mutableStateOf(GameType.CRASH) }
    var valueText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<GameObservation?>(null) }
    val scope = rememberCoroutineScope()
    val observations by repository.observeAll().collectAsState(initial = emptyList())
    val parsedValue = valueText.toDoubleOrNull()
    val canSave = parsedValue != null && parsedValue.isFinite() && parsedValue >= 0.0
    val report = if (selectedGame == GameType.CRASH) {
        CrashAnalysisEngine.analyze(observations)
    } else {
        SpinAnalysisEngine.analyze(observations)
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Universal Game Intelligence AI", style = MaterialTheme.typography.headlineSmall)
                Text("Record and review your own historical observations.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameType.values().forEach { game ->
                        if (selectedGame == game) {
                            Button(onClick = { selectedGame = game }) { Text(game.name) }
                        } else {
                            TextButton(onClick = { selectedGame = game }) { Text(game.name) }
                        }
                    }
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it; message = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (selectedGame == GameType.CRASH) "Crash multiplier" else "Spin result (number)") },
                    singleLine = true
                )
                Button(
                    onClick = {
                        val value = parsedValue ?: return@Button
                        scope.launch {
                            runCatching {
                                repository.add(
                                    GameObservation(
                                        gameType = selectedGame,
                                        value = value,
                                        observedAtEpochMillis = System.currentTimeMillis(),
                                        source = ObservationSource.MANUAL,
                                        confidence = 1.0,
                                        isVerified = true
                                    )
                                )
                            }.onSuccess {
                                valueText = ""
                                message = "Observation saved on this device."
                            }.onFailure {
                                message = "Could not save observation. Please try again."
                            }
                        }
                    },
                    enabled = canSave
                ) {
                    Text("Save observation")
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                Text("${selectedGame.name} historical summary", style = MaterialTheme.typography.titleMedium)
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
                Text("Saved observations (${observations.size})", style = MaterialTheme.typography.titleMedium)
                if (observations.isEmpty()) {
                    Text("No observations yet. Add a result above to begin.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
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
                                    Text(if (item.isVerified) "Manually entered" else "Unverified")
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { pendingDelete = item }) {
                                            Text("Delete")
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
