package com.example.blackjacksmartai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BlackjackApp() }
    }
}

@Composable
private fun BlackjackApp() {
    var playerInput by remember { mutableStateOf("10, 6") }
    var dealerInput by remember { mutableStateOf("10") }
    var doubleAllowed by remember { mutableStateOf(true) }
    var surrenderAllowed by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<Move, String>?>(null) }
    var error by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(listOf<String>()) }
    var bankrollInput by remember { mutableStateOf("1000000") }
    var betInput by remember { mutableStateOf("10000") }
    var sessionLossInput by remember { mutableStateOf("0") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFFD6B15E),
        background = androidx.compose.ui.graphics.Color(0xFF101512),
        surface = androidx.compose.ui.graphics.Color(0xFF1B241E)
    )) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("BLACKJACK", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("SMART AI  •  ANALISIS STRATEGI", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
                Text("Masukkan nilai kartu dipisahkan koma. Contoh: A, 7 atau 10, 6.")
                OutlinedTextField(
                    value = playerInput, onValueChange = { playerInput = it; result = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Kartu pemain") },
                    supportingText = { Text("A, 2–10, J, Q, K") }, singleLine = true
                )
                OutlinedTextField(
                    value = dealerInput, onValueChange = { dealerInput = it; result = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Kartu terbuka dealer") },
                    supportingText = { Text("Masukkan satu kartu dealer") }, singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FilterChip(selected = doubleAllowed, onClick = { doubleAllowed = !doubleAllowed },
                        label = { Text("Double diizinkan") })
                    FilterChip(selected = surrenderAllowed, onClick = { surrenderAllowed = !surrenderAllowed },
                        label = { Text("Surrender") })
                }
                Button(
                    onClick = {
                        val player = BlackjackStrategy.parseCards(playerInput)
                        val dealer = BlackjackStrategy.parseCards(dealerInput)
                        if (player == null || dealer == null || dealer.size != 1) {
                            error = "Periksa input kartu. Pemain minimal satu kartu dan dealer tepat satu kartu."
                            result = null
                        } else {
                            val dealerValue = dealer.first()
                            result = BlackjackStrategy.recommend(player, dealerValue, doubleAllowed, surrenderAllowed)
                            val total = BlackjackStrategy.value(player).total
                            history = (listOf("Pemain $playerInput (total $total) vs dealer $dealerInput → ${result!!.first.label}") + history).take(20)
                            error = ""
                        }
                    }, modifier = Modifier.fillMaxWidth()
                ) { Text("ANALISIS SEKARANG") }

                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                result?.let { (move, reason) ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("REKOMENDASI", color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge)
                            Text(move.label, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
                            Text(move.detail, fontWeight = FontWeight.SemiBold)
                            Text(reason)
                            val cards = BlackjackStrategy.parseCards(playerInput)!!
                            val hand = BlackjackStrategy.value(cards)
                            Text("Total pemain: ${hand.total}${if (hand.soft) " (soft)" else " (hard)"}")
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("SMART BET ADVISOR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text("Profil risiko: SEDANG", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
                Text("Masukkan modal, taruhan sekarang, dan total kerugian sesi. Gunakan angka tanpa pemisah.")
                OutlinedTextField(
                    value = bankrollInput, onValueChange = { bankrollInput = it.filter(Char::isDigit) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Modal bermain") }, singleLine = true
                )
                OutlinedTextField(
                    value = betInput, onValueChange = { betInput = it.filter(Char::isDigit) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Taruhan saat ini") }, singleLine = true
                )
                OutlinedTextField(
                    value = sessionLossInput, onValueChange = { sessionLossInput = it.filter(Char::isDigit) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Kerugian bersih sesi saat ini") }, singleLine = true
                )
                val bankroll = bankrollInput.toLongOrNull() ?: 0L
                val currentBet = betInput.toLongOrNull() ?: 0L
                val sessionLoss = sessionLossInput.toLongOrNull() ?: 0L
                val unitBet = (bankroll * 0.01).toLong()
                val maxBet = (bankroll * 0.02).toLong()
                val stopLoss = (bankroll * 0.05).toLong()
                val betAdvice = when {
                    bankroll <= 0L || currentBet <= 0L || sessionLoss < 0L ->
                        "Periksa input modal, taruhan, dan kerugian sesi."
                    sessionLoss >= stopLoss ->
                        "BERHENTI — batas kerugian sesi 5% dari modal sudah tercapai."
                    currentBet > maxBet ->
                        "TURUNKAN BET — taruhan saat ini melebihi batas moderat 2% modal."
                    currentBet > unitBet ->
                        "JANGAN NAIK — pertimbangkan kembali ke unit dasar 1% modal."
                    else ->
                        "PERTAHANKAN BET — gunakan unit dasar sekitar 1% modal. Tidak ada alasan matematis untuk menaikkan taruhan dari hasil menang/kalah saja."
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("REKOMENDASI TARUHAN", color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge)
                        Text(betAdvice, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Unit dasar (1%): ${unitBet}")
                        Text("Batas per taruhan (2%): ${maxBet}")
                        Text("Batas rugi sesi (5%): ${stopLoss}")
                        Text("Sisa batas rugi sesi: ${(stopLoss - sessionLoss).coerceAtLeast(0L)}")
                        Text(
                            "Kenaikan taruhan hanya layak dipertimbangkan bila ada estimasi keunggulan matematis positif dari komposisi kartu/aturan meja yang benar-benar dicatat. Input kartu satu ronde tidak cukup untuk membuktikan keunggulan. Menang atau kalah beruntun bukan sinyal menaikkan bet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text("RIWAYAT ANALISIS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (history.isEmpty()) Text("Belum ada analisis.")
                history.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Text(
                    "Catatan: strategi dasar adalah panduan probabilistik, bukan jaminan menang. Hasil bergantung pada aturan meja, jumlah dek, dan kartu yang sudah keluar. Gunakan batas dana dan jangan mengejar kerugian.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
