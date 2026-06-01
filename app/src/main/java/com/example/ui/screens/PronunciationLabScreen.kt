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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.InterviewViewModel
import com.example.ui.Screen
import com.example.ui.speech.PronunciationScorer
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PronunciationLabScreen(
    viewModel: InterviewViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetText by viewModel.practiceTargetText.collectAsState()
    val practiceResult by viewModel.practiceResult.collectAsState()
    val isPracticingSpeech by viewModel.isPracticingSpeech.collectAsState()

    // Speech states
    val isListening by viewModel.speechHelper.isListening.collectAsState()
    val recognizedText by viewModel.speechHelper.recognizedText.collectAsState()
    val speechError by viewModel.speechHelper.errorState.collectAsState()

    val scrollState = rememberScrollState()
    var showCustomInput by remember { mutableStateOf(false) }
    var customTextValue by remember { mutableStateOf("") }

    val presetPhrases = listOf(
        "¡Hola! Mi nombre es Juan y soy desarrollador de software.",
        "Tengo amplia experiencia trabajando en equipos multidisciplinarios.",
        "¿Podría hablarme más sobre las expectativas de este proyecto?",
        "Mi mayor fortaleza es mi adaptabilidad ante los desafíos técnicos.",
        "Me gustaría trabajar con ustedes debido a su cultura de innovación."
    )

    // Capture microphone record request
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startPracticeListening()
        }
    }

    fun startListeningWithPermissions() {
        val permissionCheck = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        )
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            viewModel.startPracticeListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Taller de Pronunciación") },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.setScreen(Screen.WELCOME) },
                        modifier = Modifier.testTag("lab_back_btn")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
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
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Intro
            Text(
                "Entrena tu vocalización",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Practica oraciones clave de entrevistas profesionales, escucha la dicción correcta y habla para obtener un diagnóstico inmediato de tu alineación.",
                style = MaterialTheme.typography.bodyMedium,
                color = CustomTextGray
            )

            // Dynamic Target Text display Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_target_card"),
                colors = CardDefaults.cardColors(containerColor = CardDarkSurface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Frase de Práctica",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrightOceanKtx,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { viewModel.speakPracticeTarget() },
                            modifier = Modifier.testTag("play_tts_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Escuchar audio",
                                tint = BrightOceanKtx
                            )
                        }
                    }

                    Text(
                        text = targetText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp,
                        color = Color.White
                    )
                }
            }

            // Word-by-word spelling alignments feedback highlight row (Diagnostic visual)
            if (practiceResult != null) {
                Text(
                    "Retroalimentación Visual",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Results card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Puntuación de Voz", fontWeight = FontWeight.Bold)
                            
                            val score = practiceResult?.score ?: 0
                            val scoreColor = if (score >= 80) EmeraldSuccess else if (score >= 50) AccentOrange else CrimsonError
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(scoreColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "$score% Correcto",
                                    color = scoreColor,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        // Alignment Flow row of words colorizing
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            practiceResult?.feedbackWords?.forEach { item ->
                                val color = when (item.status) {
                                    PronunciationScorer.WordStatus.CORRECT -> EmeraldSuccess
                                    PronunciationScorer.WordStatus.ERROR -> CrimsonError
                                    PronunciationScorer.WordStatus.MISSED -> CustomTextGray
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(color.copy(alpha = 0.08f))
                                        .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = item.word,
                                        color = color,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Spoken string log
                        Column {
                            Text("Dijiste:", fontSize = 11.sp, color = CustomTextGray, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = recognizedText.ifEmpty { "(No se detectaron palabras en español)" },
                                style = MaterialTheme.typography.bodyLarge,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    }
                }
            }

            // Practice controls orbs
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (isPracticingSpeech) "Grabando tu voz..." else "Presiona para hablar",
                        fontWeight = FontWeight.Bold
                    )

                    // Dynamic Mic buttons
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPracticingSpeech) CrimsonError.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary.copy(
                                    alpha = 0.15f
                                )
                            )
                            .clickable {
                                if (isPracticingSpeech) {
                                    viewModel.stopPracticeListeningAndScore()
                                } else {
                                    startListeningWithPermissions()
                                }
                            }
                            .testTag("practice_record_orb_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPracticingSpeech) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isPracticingSpeech) "Parar" else "Grabar",
                            tint = if (isPracticingSpeech) CrimsonError else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    if (speechError != null) {
                        Text(
                            text = speechError ?: "",
                            fontSize = 12.sp,
                            color = CrimsonError,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Quick Select Preset list
            Text(
                "Seleccionar Oración Profesional",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            presetPhrases.forEach { phrase ->
                val isSelected = targetText == phrase
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setPracticeText(phrase) }
                        .testTag("preset_lab_${phrase.take(15).replace(" ", "_")}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else BorderSlateAccent
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { viewModel.setPracticeText(phrase) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = phrase,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Custom Text Lab option
            OutlinedCard(
                onClick = { showCustomInput = !showCustomInput },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EditNote, null, tint = BrightOceanKtx)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Usar frase personalizada", fontWeight = FontWeight.Bold)
                    }
                    Icon(
                        imageVector = if (showCustomInput) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = showCustomInput) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customTextValue,
                            onValueChange = { customTextValue = it },
                            placeholder = { Text("Escribe tu frase en español ej: Me apasiona...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lab_custom_input")
                        )
                        Button(
                            onClick = {
                                if (customTextValue.isNotBlank()) {
                                    viewModel.setPracticeText(customTextValue)
                                    customTextValue = ""
                                    showCustomInput = false
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("lab_custom_confirm_btn")
                        ) {
                            Text("Cargar en Taller")
                        }
                    }
                }
            }
        }
    }
}
