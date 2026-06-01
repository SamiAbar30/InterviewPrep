package com.example.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InterviewViewModel
import com.example.ui.Screen
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportCardScreen(
    viewModel: InterviewViewModel,
    modifier: Modifier = Modifier
) {
    val currentInterview by viewModel.currentInterview.collectAsState()
    val scrollState = rememberScrollState()

    val overall = currentInterview?.overallScore ?: 0
    val grammar = currentInterview?.grammarScore ?: 0
    val pronunciation = currentInterview?.pronunciationScore ?: 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resultados de Simulación", fontWeight = FontWeight.Bold) },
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
            // 1. Overall Score Ring
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_overall_card"),
                colors = CardDefaults.cardColors(containerColor = CardDarkSurface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Calificación de Entrevista",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(120.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = overall / 100f,
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 10.dp,
                            color = BrightOceanKtx,
                            trackColor = Color(0xFF334155)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$overall%",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "Aprobado",
                                fontSize = 11.sp,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Has completado la entrevista de ${currentInterview?.jobTitle}. A continuación consulta la evaluación detallada de tu desempeño bilingüe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CustomTextGray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 2. Breakdown stats list
            Text(
                text = "Desglose de Áreas Clave",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ScoreBarItem(
                        label = "Estructura Gramatical",
                        score = grammar,
                        description = "Mide el empleo correcto de tiempos verbales (subjuntivos, pasados), concordancia y sintaxis.",
                        color = BrightOceanKtx
                    )

                    Divider(color = BorderSlateAccent)

                    ScoreBarItem(
                        label = "Fluidez y Acento",
                        score = pronunciation,
                        description = "Mide la velocidad de dictado y el apego fonético en articulaciones complejas.",
                        color = EmeraldSuccess
                    )
                }
            }

            // 3. Recomended actions / Suggestions checklist
            Text(
                text = "Plan de Mejora Sugerido",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RecommendationItem(
                        title = "Usa Conectores Corporativos",
                        desc = "En lugar de empezar con frases cortas, utiliza muletillas profesionales de transición como: 'Con respecto a...', 'En mi trayectoria profesional...', 'Por consiguiente...'"
                    )
                    Divider(color = BorderSlateAccent)
                    RecommendationItem(
                        title = "Practica en el Taller de Voz",
                        desc = "Se detectaron dudas o seseos en la vibración de las consonantes dobles (R/RR/G/J). Abre el laboratorio de voz para modelar sílaba por sílaba."
                    )
                    Divider(color = BorderSlateAccent)
                    RecommendationItem(
                        title = "Adopta sugerencias",
                        desc = "Revisa los diálogos completados de esta sesión. Usa el botón de copiar alternativas del reclutador para agilizar tus próximas conversaciones!"
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Navigation back to homepage
            Button(
                onClick = { viewModel.setScreen(Screen.WELCOME) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("report_home_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Home, null)
                    Text("Regresar al Panel Principal", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ScoreBarItem(
    label: String,
    score: Int,
    description: String,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "$score / 100",
                fontWeight = FontWeight.Black,
                color = color,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = CustomTextGray
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = score / 100f,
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
fun RecommendationItem(title: String, desc: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = EmeraldSuccess,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(text = title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = desc, style = MaterialTheme.typography.bodySmall, color = CustomTextGray)
        }
    }
}
