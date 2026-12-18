package com.zoewave.probase.gotmind.features.calm.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.model.GotMindRoute

@Composable
fun BreathingScreen(
    viewModel: BreathingViewModel,
    navTo: (GotMindRoute) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.startSession(60)
    }

    val animatedScale by animateFloatAsState(
        targetValue = state.targetScale,
        animationSpec = if (state.currentPhase == BreathingPhase.HOLD_FULL) {
            spring(stiffness = Spring.StiffnessLow)
        } else {
            tween(durationMillis = state.currentPhase.durationMs.toInt())
        },
        label = "breathingScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE2EBE5))
    ) {
        IconButton(
            onClick = {
                viewModel.stopSession()
                navTo(GotMindRoute.Back)
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(32.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF1E4839))
        }

        if (state.completed) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Well Done.",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color(0xFF1E4839)
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = { navTo(GotMindRoute.Back) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E4839))
                ) {
                    Text("Return")
                }
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.currentPhase.label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFF1E4839)
                )

                Spacer(modifier = Modifier.height(64.dp))

                Box(
                    modifier = Modifier
                        .size(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(animatedScale)
                            .background(Color(0xFF2D574B).copy(alpha = 0.2f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .background(Color(0xFF1E4839), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(64.dp))

                Text(
                    text = "0:${state.timeRemainingSeconds.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
                    color = Color(0xFF1E4839).copy(alpha = 0.5f)
                )
            }
        }
    }
}