package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.MessageEntity
import com.example.ui.InterviewViewModel
import com.example.ui.Screen
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    viewModel: InterviewViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentInterview by viewModel.currentInterview.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val apiError by viewModel.apiError.collectAsState()

    // Speech states
    val isListening by viewModel.speechHelper.isListening.collectAsState()
    val recognizedText by viewModel.speechHelper.recognizedText.collectAsState()
    val speechError by viewModel.speechHelper.errorState.collectAsState()

    // Screen text input box
    var textInputState by remember { mutableStateOf("") }

    // Auto-fill input text when speech completes or updates
    LaunchedEffect(recognizedText) {
        if (recognizedText.isNotEmpty()) {
            textInputState = recognizedText
        }
    }

    val lazyListState = rememberLazyListState()

    // Auto-scroll to bottom on message updates
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    // Capture microphone record request
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.speechHelper.startListening()
        }
    }

    fun toggleMicListening() {
        val permissionCheck = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        )
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            if (isListening) {
                viewModel.speechHelper.stopListening()
            } else {
                viewModel.speechHelper.startListening()
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = currentInterview?.jobTitle ?: "Entrevista",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Simulación: ${currentInterview?.difficulty}",
                            fontSize = 11.sp,
                            color = CustomTextGray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.setScreen(Screen.WELCOME) },
                        modifier = Modifier.testTag("session_exit_btn")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Salir")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.completeInterviewNow() },
                        modifier = Modifier.testTag("session_finish_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Grading, null, modifier = Modifier.size(16.dp))
                            Text("Graduar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Conversational logs stream
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(messages) { msg ->
                        MessageBubble(
                            message = msg,
                            onPlayTts = { viewModel.ttsHelper.speak(msg.text) },
                            onAdoptPhrasing = { textInputState = it }
                        )
                    }

                    if (isLoading) {
                        item {
                            RecruiterTypingIndicator()
                        }
                    }

                    if (apiError != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CrimsonError.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = CrimsonError)
                                    Text(
                                        text = apiError ?: "Error desconocido",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrimsonError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Real-time Grammar Feedback & Syllable Pronunciation Panel
            // Fetch grammar correction of the last model response (evaluating previous user answer)
            val lastInterviewerMessageEvaluated = messages.lastOrNull { it.role == "interviewer" && it.grammarCorrection != null }
            if (lastInterviewerMessageEvaluated != null) {
                GrammarInsightFeedback(
                    message = lastInterviewerMessageEvaluated,
                    onAdoptPhrasing = { textInputState = it }
                )
            }

            // Dynamic mic error toast if any
            if (speechError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrimsonError.copy(alpha = 0.15f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        speechError ?: "",
                        fontSize = 12.sp,
                        color = CrimsonError,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Bottom Input Controls Block (Mic orb, text-field, submit arrow)
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Circular microphone speech orbs
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                if (isListening) EmeraldSuccess.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary.copy(
                                    alpha = 0.15f
                                )
                            )
                            .clickable { toggleMicListening() }
                            .testTag("microphone_record_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.MicNone else Icons.Default.Mic,
                            contentDescription = "Grabar voz en español",
                            tint = if (isListening) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Answer input box
                    OutlinedTextField(
                        value = textInputState,
                        onValueChange = { textInputState = it },
                        placeholder = {
                            Text(
                                text = if (isListening) "Escuchando español..." else "Responder en español...",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("response_input"),
                        shape = RoundedCornerShape(20.dp),
                        maxLines = 3,
                        colors = if (isListening) {
                            OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldSuccess,
                                unfocusedBorderColor = EmeraldSuccess
                            )
                        } else {
                            OutlinedTextFieldDefaults.colors()
                        }
                    )

                    // Send Action Card
                    FloatingActionButton(
                        onClick = {
                            if (textInputState.isNotBlank()) {
                                // Decide if transcription or typed
                                val isHandwritten = textInputState != recognizedText
                                viewModel.sendUserAnswer(if (isHandwritten) textInputState else null)
                                textInputState = ""
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_response_btn"),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Enviar",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: MessageEntity,
    onPlayTts: () -> Unit,
    onAdoptPhrasing: (String) -> Unit
) {
    val isUser = message.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.85f),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = BrightOceanKtx,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Entrevistador",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrightOceanKtx
                    )
                } else {
                    Text(
                        "Tú (Candidato)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess
                    )
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main bubble card
            Card(
                shape = RoundedCornerShape(
                    topStart = if (isUser) 16.dp else 0.dp,
                    topEnd = if (isUser) 0.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else CardDarkSurface
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else BorderSlateAccent
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = message.text,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = if (isUser) WarmOffwhite else Color.White
                    )

                    // Display Translation tab (Interviewer message translations)
                    if (!isUser && message.translation != null) {
                        var showTranslation by remember { mutableStateOf(false) }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { showTranslation = !showTranslation }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (showTranslation) Icons.Default.VisibilityOff else Icons.Default.Translate,
                                contentDescription = null,
                                tint = BrightOceanKtx,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showTranslation) "Ocultar inglés" else "Ver traducción",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrightOceanKtx
                            )
                        }

                        AnimatedVisibility(visible = showTranslation) {
                            Text(
                                text = message.translation ?: "",
                                fontSize = 13.sp,
                                color = CustomTextGray,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    // Play sound action
                    if (!isUser) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clickable(onClick = onPlayTts)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Escuchar audio",
                                tint = BrightOceanKtx,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Escuchar pronunciación",
                                fontSize = 11.sp,
                                color = BrightOceanKtx,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GrammarInsightFeedback(
    message: MessageEntity,
    onAdoptPhrasing: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("grammar_insight_panel"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AccentOrange.copy(alpha = 0.5f))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = AccentOrange
                    )
                    Text(
                        "Análisis de Respuesta Anterior",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentOrange.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Gramática: ${message.grammarScore}%",
                            color = AccentOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Divider(color = BorderSlateAccent)

                    // Error description
                    Text(
                        text = message.grammarCorrection ?: "No se detectaron errores de gramática o vocabulario. ¡Excelente formulación!",
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Suggested phrasing section
                    if (message.suggestedPhrasing != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = EmeraldSuccess.copy(alpha = 0.08f)),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "Alternativa Recomendada (Nativo):",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = EmeraldSuccess
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = message.suggestedPhrasing ?: "",
                                    fontSize = 13.sp,
                                    color = WarmOffwhite,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(
                                    onClick = { onAdoptPhrasing(message.suggestedPhrasing ?: "") },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.DriveFileRenameOutline, null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copiar al teclado del simulador", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Phonetic words guide
                    if (message.pronunciationBreakdown != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.RecordVoiceOver, null, tint = BrightOceanKtx, modifier = Modifier.size(16.dp))
                                    Text(
                                        "Guía de Fonética y Pronunciación (Interviewer):",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = BrightOceanKtx
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = message.pronunciationBreakdown ?: "",
                                    fontSize = 12.sp,
                                    color = CustomTextGray,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecruiterTypingIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CardDarkSurface),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = BrightOceanKtx
                )
                Text(
                    "El reclutador evaluando tu respuesta...",
                    fontSize = 13.sp,
                    color = CustomTextGray
                )
            }
        }
    }
}
