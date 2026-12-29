package com.focuslauncher.feature.proofsnotes

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProofsNotesScreen(
    viewModel: ProofsNotesViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var proofCaption by remember { mutableStateOf("") }
    val activeGoalId = state.goals.firstOrNull()?.id

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onLiveCameraPhotoCaptured(
            success = success,
            goalId = activeGoalId,
            captionOrOcr = proofCaption.ifBlank { "Preuve photo live prise depuis l'appareil photo." }
        )
        proofCaption = ""
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(viewModel.prepareLiveCameraPhotoUri())
        }
    }

    ProofsNotesContent(
        state = state,
        proofCaption = proofCaption,
        onProofCaptionChange = { proofCaption = it },
        onNavigateBack = onNavigateBack,
        onTakeLivePhoto = {
            val hasCam = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (hasCam) {
                cameraLauncher.launch(viewModel.prepareLiveCameraPhotoUri())
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        onVerifyChain = viewModel::verifyCryptographicChain,
        onEvaluateProofWithAi = viewModel::evaluateProofWithAi,
        onRecordNoteProof = { title, body -> viewModel.recordNoteProof(activeGoalId, title, body) },
        onSaveStandardNote = { title, body -> viewModel.saveStandardNote(activeGoalId, title, body) },
        onSearchNotes = viewModel::onSearchNotes,
        onPreviewObsidian = viewModel::previewObsidianExport,
        onDismissObsidian = viewModel::dismissObsidianPreview
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProofsNotesContent(
    state: ProofsNotesUiState,
    initialTab: Int = 0,
    proofCaption: String = "",
    onProofCaptionChange: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onTakeLivePhoto: () -> Unit = {},
    onVerifyChain: () -> Unit = {},
    onEvaluateProofWithAi: (com.focuslauncher.core.data.db.entity.ProofArtifactEntity) -> Unit = {},
    onRecordNoteProof: (String, String) -> Unit = { _, _ -> },
    onSaveStandardNote: (String, String) -> Unit = { _, _ -> },
    onSearchNotes: (String) -> Unit = {},
    onPreviewObsidian: (com.focuslauncher.core.data.db.entity.NoteEntity) -> Unit = {},
    onDismissObsidian: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Preuves & Bloc-Notes Relié") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Coffre Preuves (${state.proofs.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Bloc-Notes FTS4 (${state.notes.size})") }
                )
            }

            state.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Capturer une preuve vérifiable (anti-galerie)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = proofCaption,
                                    onValueChange = onProofCaptionChange,
                                    label = { Text("Description / texte preuve (anonymisé avant indexation)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = onTakeLivePhoto,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                                        Spacer(Modifier.padding(3.dp))
                                        Text("Photo live L2")
                                    }
                                    OutlinedButton(
                                        onClick = onVerifyChain,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null)
                                        Spacer(Modifier.padding(3.dp))
                                        Text("Vérifier chaîne")
                                    }
                                }
                            }
                        }
                    }

                    items(state.proofs, key = { it.id }) { proof ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${proof.level} · Score ${proof.corroborationScore}/100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = proof.notePayload.ifBlank { proof.mediaRelativePath ?: "Preuve scellée" },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "SHA-256 : ${proof.contentSha256.take(16)}… · Chaîne : ${proof.chainHash.take(16)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(onClick = { onEvaluateProofWithAi(proof) }) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.padding(3.dp))
                                    Text("Évaluer avec IA / App de vérification")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Nouvelle note Markdown reliée au système",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = noteTitle,
                                    onValueChange = { noteTitle = it },
                                    label = { Text("Titre de la note") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = noteBody,
                                    onValueChange = { noteBody = it },
                                    label = { Text("Contenu Markdown (travail accompli, bilan, idées)") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            onRecordNoteProof(noteTitle, noteBody)
                                            noteTitle = ""
                                            noteBody = ""
                                        },
                                        enabled = noteTitle.isNotBlank() && noteBody.isNotBlank(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Sceller comme preuve L1")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSaveStandardNote(noteTitle, noteBody)
                                            noteTitle = ""
                                            noteBody = ""
                                        },
                                        enabled = noteTitle.isNotBlank() && noteBody.isNotBlank(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Note simple")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchNotes,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text("Recherche plein texte FTS4 (< 50 ms)...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    items(state.searchResults, key = { it.id }) { note ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (note.isProofNote) "${note.title} · [PREUVE L1]" else note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(text = note.markdownBody, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { onPreviewObsidian(note) }) {
                                    Icon(Icons.Default.Description, contentDescription = null)
                                    Spacer(Modifier.padding(3.dp))
                                    Text("Export Obsidian (.md)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.obsidianPreview?.let { markdown ->
        AlertDialog(
            onDismissRequest = onDismissObsidian,
            title = { Text("Aperçu Export Obsidian (.md)") },
            text = { Text(markdown, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                TextButton(onClick = onDismissObsidian) { Text("Fermer") }
            }
        )
    }
}
