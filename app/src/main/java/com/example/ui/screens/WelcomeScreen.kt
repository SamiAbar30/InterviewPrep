package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Interview
import com.example.ui.InterviewViewModel
import com.example.ui.Screen
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    viewModel: InterviewViewModel,
    modifier: Modifier = Modifier
) {
    val pastInterviews by viewModel.pastInterviews.collectAsState()
    val streak by viewModel.currentStreak.collectAsState()

    // Calculate aggregated metrics
    val completedCount = pastInterviews.count { it.isCompleted }
    val avgScore = if (pastInterviews.isNotEmpty()) pastInterviews.sumOf { it.overallScore } / pastInterviews.size else 0
    val avgGrammar = if (pastInterviews.isNotEmpty()) pastInterviews.sumOf { it.grammarScore } / pastInterviews.size else 0
    val avgPronunciation = if (pastInterviews.isNotEmpty()) pastInterviews.sumOf { it.pronunciationScore } / pastInterviews.size else 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Spanish Logo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Entrevistas AI",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                },
                actions = {
                    // Quick Pronunciation Lab Shortcut
                    IconButton(
                        onClick = { viewModel.setScreen(Screen.PRONUNCIATION_LAB) },
                        modifier = Modifier.testTag("nav_lab_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = "Taller de Voz",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.setScreen(Screen.SETUP) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nueva Entrevista") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .testTag("start_interview_fab")
                    .padding(8.dp)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // 1. Fire Streak Banner
            item {
                StreakBanner(streak = streak)
            }

            // 2. Dynamic Performance Dashboard Cards
            item {
                ProgressSummaryCard(
                    totalCompleted = completedCount,
                    overall = avgScore,
                    grammar = avgGrammar,
                    pronunciation = avgPronunciation
                )
            }

            // 3. Middle Action Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        onClick = { viewModel.setScreen(Screen.PRONUNCIATION_LAB) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pronunciation_lab_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                "Taller de Voz",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Practica la fonética y pon a prueba tu acento.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CustomTextGray
                            )
                        }
                    }

                    Card(
                        onClick = { viewModel.setScreen(Screen.SETUP) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_setup_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = AccentOrange,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                "Nuevo Simulador",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Elige tu rol ideal y simula entrevistas con IA.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CustomTextGray
                            )
                        }
                    }
                }
            }

            // Section Header
            item {
                Text(
                    text = "Historial de Prácticas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // 4. Past interview recordings
            if (pastInterviews.isEmpty()) {
                item {
                    EmptyHistoryCard { viewModel.setScreen(Screen.SETUP) }
                }
            } else {
                items(pastInterviews) { interview ->
                    InterviewHistoryItem(
                        interview = interview,
                        onClick = {
                            if (interview.isCompleted) {
                                viewModel.resumeInterview(interview)
                                viewModel.setScreen(Screen.REPORT_CARD)
                            } else {
                                viewModel.resumeInterview(interview)
                            }
                        },
                        onDelete = { viewModel.deletePastInterview(interview) }
                    )
                }
            }
        }
    }
}

@Composable
fun StreakBanner(streak: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFF8A65), Color(0xFFE64A19))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column {
                Text(
                    text = if (streak > 0) "$streak días seguidos" else "Práctica diaria",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (streak > 0) "¡Excelente ritmo! Mantén encendida tu llama de aprendizaje." else "Completa una entrevista simulada para acumular racha.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CustomTextGray
                )
            }
        }
    }
}

@Composable
fun ProgressSummaryCard(
    totalCompleted: Int,
    overall: Int,
    grammar: Int,
    pronunciation: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardDarkSurface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Rendimiento Global",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        "Basado en $totalCompleted sesiones completas",
                        style = MaterialTheme.typography.bodySmall,
                        color = CustomTextGray
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF334155)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$overall%",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.bodyLarge,
                            color = BrightOceanKtx
                        )
                        Text(
                            "Score",
                            fontSize = 9.sp,
                            color = CustomTextGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Divider(color = BorderSlateAccent)

            // Progress stats meters
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProgressBarMeter(
                    label = "Precisión Gramatical",
                    value = grammar,
                    color = BrightOceanKtx
                )
                ProgressBarMeter(
                    label = "Acento y Pronunciación",
                    value = pronunciation,
                    color = EmeraldSuccess
                )
            }
        }
    }
}

@Composable
fun ProgressBarMeter(
    label: String,
    value: Int,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmOffwhite
            )
            Text(
                "$value/100",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = value / 100f,
            color = color,
            trackColor = Color(0xFF334155),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun EmptyHistoryCard(onStartClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Assignment,
                contentDescription = null,
                tint = CustomTextGray,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Sin prácticas registradas",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Inicia tu simulador de entrevista bilingüe para revisar tus análisis reales de gramática.",
                style = MaterialTheme.typography.bodyMedium,
                color = CustomTextGray,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onStartClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Entrenar Ahora")
            }
        }
    }
}

@Composable
fun InterviewHistoryItem(
    interview: Interview,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd MMM, yyyy - HH:mm", Locale.getDefault()) }
    val formattedDate = remember(interview.timestamp) { formatter.format(Date(interview.timestamp)) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_item_${interview.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = interview.jobTitle,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    DifficultyBadge(difficulty = interview.difficulty)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = CustomTextGray
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.QueryStats, null, tint = BrightOceanKtx, modifier = Modifier.size(14.dp))
                        Text("Score: ${interview.overallScore}%", fontSize = 12.sp, color = CustomTextGray)
                    }
                    Text(
                        text = if (interview.isCompleted) "Completada" else "En curso",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (interview.isCompleted) EmeraldSuccess else AccentOrange
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_btn_${interview.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Borrar entrevista",
                    tint = CrimsonError
                )
            }
        }
    }
}

@Composable
fun DifficultyBadge(difficulty: String) {
    val color = when (difficulty) {
        "Fácil", "Easy" -> EmeraldSuccess
        "Medio", "Medium" -> AccentOrange
        else -> CrimsonError
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = difficulty,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
