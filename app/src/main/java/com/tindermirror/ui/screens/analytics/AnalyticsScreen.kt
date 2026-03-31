package com.tindermirror.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tindermirror.ui.components.StatCard
import com.tindermirror.ui.theme.*

@Composable
fun AnalyticsScreen(
    navController: NavController,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Analytics",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Total Matches",
                    value = stats.totalMatches.toString(),
                    modifier = Modifier.weight(1f),
                    gradient = listOf(TinderPink, TinderRed)
                )
                StatCard(
                    title = "Total Mensagens",
                    value = stats.totalMessages.toString(),
                    modifier = Modifier.weight(1f),
                    gradient = listOf(TinderRed, TinderOrange)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Perfis vistos",
                    value = stats.totalProfilesSeen.toString(),
                    modifier = Modifier.weight(1f),
                    gradient = listOf(Color(0xFF7C4DFF), Color(0xFF536DFE))
                )
                StatCard(
                    title = "Taxa de like",
                    value = if (stats.totalProfilesSeen > 0) {
                        "${(stats.totalLikes * 100 / stats.totalProfilesSeen)}%"
                    } else "—",
                    modifier = Modifier.weight(1f),
                    gradient = listOf(TinderGreen, Color(0xFF00BFA5))
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Likes",
                    value = stats.totalLikes.toString(),
                    modifier = Modifier.weight(1f),
                    gradient = listOf(TinderGold, Color(0xFFFF9800))
                )
                StatCard(
                    title = "Passes",
                    value = stats.totalPasses.toString(),
                    modifier = Modifier.weight(1f),
                    gradient = listOf(Color(0xFF607D8B), Color(0xFF455A64))
                )
            }
        }
    }
}
