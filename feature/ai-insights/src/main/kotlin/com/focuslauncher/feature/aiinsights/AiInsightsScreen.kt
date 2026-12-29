package com.focuslauncher.feature.aiinsights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focuslauncher.core.domain.model.AiAnalysisResult
import com.focuslauncher.core.domain.model.AiBackendMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiInsightsScreen(
    viewModel: AiInsightsViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AiInsightsContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onSaveConfiguration = viewModel::saveConfiguration,
        onClearApiKey = viewModel::clearStoredApiKey,
        onRunProgressAnalysis = viewModel::runProgressAnalysis,
        onRunQuickProofVerification = viewModel::runQuickProofVerification
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiInsightsContent(
    state: AiInsightsUiState,
    onNavigateBack: () -> Unit = {},
    onSaveConfiguration: (AiBackendMode, String, String, String, String, Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onClearApiKey: () -> Unit = {},
    onRunProgressAnalysis: () -> Unit = {},
    onRunQuickProofVerification: (String, String) -> Unit = { _, _ -> }
) {
    var selectedMode by remember { mutableStateOf(state.config.mode) }
    var endpointUrl by remember { mutableStateOf(state.config.endpointUrl) }
    var modelName by remember { mutableStateOf(state.config.modelName) }
    var companionPkg by remember { mutableStateOf(state.config.companionPackageName) }
    var apiKeyInput by remember { mutableStateOf("") }
    var redactSensitive by remember { mutableStateOf(state.config.redactSensitiveData) }
    var includeProofOcr by remember { mutableStateOf(state.config.includeProofOcrText) }
    var includeNotes by remember { mutableStateOf(state.config.includeNotesSummary) }
    var consentGranted by remember { mutableStateOf(state.config.consentGranted) }

    var quickProofTask by remember { mutableStateOf("") }
    var quickProofText by remember { mutableStateOf("") }

    LaunchedEffect(state.config) {
        selectedMode = state.config.mode
        endpointUrl = state.config.endpointUrl
        modelName = state.config.modelName
        companionPkg = state.config.companionPackageName
        redactSensitive = state.config.redactSensitiveData
        includeProofOcr = state.config.includeProofOcrText
        includeNotes = state.config.includeNotesSummary
        consentGranted = state.config.consentGranted
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API IA & Vérification Intelligente") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Analyse intelligente 100 % sous votre contrôle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Connectez votre propre clé API (Gemini, OpenAI-compatible, Ollama local) ou une application compagnon de vérification pour évaluer vos preuves et suivre votre avancement. Par défaut, l'analyseur local fonctionne hors-ligne sans rien envoyer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "1. Moteur d'analyse / App de vérification",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        val modes = listOf(
                            AiBackendMode.DISABLED to "Hors-ligne",
                            AiBackendMode.BYOK_GEMINI to "Gemini API",
                            AiBackendMode.BYOK_OPENAI_COMPATIBLE to "OpenAI / Compat.",
                            AiBackendMode.LOCAL_OLLAMA to "Ollama Local",
                            AiBackendMode.COMPANION_VERIFICATION_APP to "App Compagnon"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(modes) { (mode, label) ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = {
                                        selectedMode = mode
                                        if (mode == AiBackendMode.BYOK_GEMINI && modelName.isBlank()) {
                                            modelName = "gemini-2.5-flash"
                                        } else if (mode == AiBackendMode.LOCAL_OLLAMA && endpointUrl.isBlank()) {
                                            endpointUrl = "http://192.168.1.10:11434"
                                            modelName = "llama3.2"
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        if (selectedMode == AiBackendMode.BYOK_GEMINI ||
                            selectedMode == AiBackendMode.BYOK_OPENAI_COMPATIBLE ||
                            selectedMode == AiBackendMode.LOCAL_OLLAMA
                        ) {
                            OutlinedTextField(
                                value = modelName,
                                onValueChange = { modelName = it },
                                label = { Text("Modèle (ex. gemini-2.5-flash, gpt-4o-mini, llama3.2)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (selectedMode == AiBackendMode.BYOK_OPENAI_COMPATIBLE ||
                            selectedMode == AiBackendMode.LOCAL_OLLAMA
                        ) {
                            OutlinedTextField(
                                value = endpointUrl,
                                onValueChange = { endpointUrl = it },
                                label = { Text("URL Endpoint (ex. https://api.openai.com ou http://192.168.x.x:11434)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (selectedMode == AiBackendMode.BYOK_GEMINI ||
                            selectedMode == AiBackendMode.BYOK_OPENAI_COMPATIBLE
                        ) {
                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                label = {
                                    Text(
                                        if (state.hasStoredApiKey) {
                                            "Clé API (déjà chiffrée dans AndroidKeyStore — laisser vide pour conserver)"
                                        } else {
                                            "Clé API BYOK (chiffrée AES-256 AndroidKeyStore)"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (state.hasStoredApiKey) {
                                OutlinedButton(onClick = onClearApiKey) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                    Spacer(Modifier.padding(4.dp))
                                    Text("Supprimer la clé enregistrée")
                                }
                            }
                        }

                        if (selectedMode == AiBackendMode.COMPANION_VERIFICATION_APP) {
                            OutlinedTextField(
                                value = companionPkg,
                                onValueChange = { companionPkg = it },
                                label = { Text("Package de l'app compagnon (ex. com.focus.verifier)") },
                                leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        PrivacyToggleRow(
                            title = "Anonymiser emails, téléphones et jetons avant envoi",
                            checked = redactSensitive,
                            onCheckedChange = { redactSensitive = it }
                        )
                        PrivacyToggleRow(
                            title = "Inclure le texte OCR post-rédaction des preuves",
                            checked = includeProofOcr,
                            onCheckedChange = { includeProofOcr = it }
                        )
                        PrivacyToggleRow(
                            title = "Inclure un résumé des notes récentes",
                            checked = includeNotes,
                            onCheckedChange = { includeNotes = it }
                        )
                        if (selectedMode != AiBackendMode.DISABLED) {
                            PrivacyToggleRow(
                                title = "J'autorise l'envoi des données anonymisées vers ce moteur",
                                checked = consentGranted,
                                onCheckedChange = { consentGranted = it }
                            )
                        }

                        Button(
                            onClick = {
                                onSaveConfiguration(
                                    selectedMode,
                                    endpointUrl,
                                    modelName,
                                    companionPkg,
                                    apiKeyInput,
                                    redactSensitive,
                                    includeProofOcr,
                                    includeNotes,
                                    consentGranted
                                )
                                apiKeyInput = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enregistrer la configuration IA")
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "2. Lancer une analyse intelligente",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Button(
                            onClick = onRunProgressAnalysis,
                            enabled = !state.isRunningAnalysis,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isRunningAnalysis) {
                                CircularProgressIndicator()
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.padding(4.dp))
                                Text("Analyser mon avancement (7 derniers jours)")
                            }
                        }

                        OutlinedTextField(
                            value = quickProofTask,
                            onValueChange = { quickProofTask = it },
                            label = { Text("Tester une vérification de preuve — Nom de la tâche") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = quickProofText,
                            onValueChange = { quickProofText = it },
                            label = { Text("Note de preuve ou texte OCR post-rédaction") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                onRunQuickProofVerification(quickProofTask, quickProofText)
                            },
                            enabled = !state.isRunningAnalysis && quickProofTask.isNotBlank() && quickProofText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Vérifier cette preuve")
                        }

                        state.statusMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        state.errorMessage?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (state.reports.isNotEmpty()) {
                item {
                    Text(
                        text = "Historique des analyses (${state.reports.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(state.reports, key = { it.id }) { report ->
                    AiReportCard(report)
                }
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AiReportCard(report: AiAnalysisResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${report.providerLabel} · ${report.verdict.name}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Confiance ${report.confidenceScore} %",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(text = report.summary, style = MaterialTheme.typography.bodyMedium)
            if (report.strengths.isNotEmpty()) {
                Text("Points forts :", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                report.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
            if (report.risks.isNotEmpty()) {
                Text("Points de vigilance :", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                report.risks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
            if (report.nextActions.isNotEmpty()) {
                Text("Recommandations :", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                report.nextActions.forEach { Text("→ $it", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
