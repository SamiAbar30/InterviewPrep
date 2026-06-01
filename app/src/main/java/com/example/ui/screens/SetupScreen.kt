package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InterviewViewModel
import com.example.ui.Screen
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    viewModel: InterviewViewModel,
    modifier: Modifier = Modifier
) {
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsState()
    val selectedJobTitle by viewModel.selectedJobTitle.collectAsState()
    val customJobTitle by viewModel.customJobTitle.collectAsState()
    val customJobDescription by viewModel.customJobDescription.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurar Entrevista") },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.setScreen(Screen.WELCOME) },
                        modifier = Modifier.testTag("setup_back_btn")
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Intro
            Text(
                text = "Prepara tu perfil bilingüe",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Selecciona un puesto predefinido o introduce un rol personalizado para simular preguntas realistas.",
                style = MaterialTheme.typography.bodyMedium,
                color = CustomTextGray
            )

            // Predefined Job List Rows
            Text(
                text = "Puestos de Trabajo Recomendados",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(viewModel.predefinedJobs) { pair ->
                    val isSelected = selectedJobTitle == pair.first
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectPredefinedJob(pair) },
                        label = { Text(pair.first) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.BusinessCenter,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("preset_${pair.first.replace(" ", "_")}")
                    )
                }
            }

            // Custom Input fields
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = customJobTitle,
                        onValueChange = {
                            viewModel.customJobTitle.value = it
                            viewModel.selectedJobTitle.value = "" // Custom indicator
                        },
                        label = { Text("Puesto o Especialidad (ej: Ingeniero front)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_title_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = customJobDescription,
                        onValueChange = { viewModel.customJobDescription.value = it },
                        label = { Text("Descripción del Puesto / Habilidades") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("job_desc_input")
                    )
                }
            }

            // Difficulty Settings
            Text(
                text = "Grado de Dificultad",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val difficulties = listOf("Fácil", "Medio", "Difícil")
                difficulties.forEach { diff ->
                    val isSelected = selectedDifficulty == diff
                    OutlinedButton(
                        onClick = { viewModel.selectedDifficulty.value = diff },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("diff_btn_$diff"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else BorderSlateAccent
                        )
                    ) {
                        Text(diff, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Info Card about Difficulty Speech properties:
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardDarkSurface)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = BrightOceanKtx,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = when (selectedDifficulty) {
                            "Fácil" -> "Fácil: Vocabulario básico de oficina, el entrevistador de IA hablará lento y ofrecerá traducciones amigables."
                            "Medio" -> "Medio: Ritmo corporativo estándar español. Preguntas de recursos humanos sobre trayectoria y habilidades blandas."
                            else -> "Difícil: Entrevista competitiva y rápida. Utiliza vocabulario específico del sector de alta complejidad técnica y preguntas conductuales retadoras."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CustomTextGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Submit Button
            Button(
                onClick = { viewModel.startNewInterview() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("launch_simulation_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        "Iniciar Simulación con IA",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
