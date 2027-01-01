package com.example.blackjacksmartai

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BlackjackApp(
            onStartOverlay = { startOverlay() },
            onStartCapture = { requestCapture() },
            onStopOverlay = { stopService(Intent(this, CardCaptureService::class.java)); stopService(Intent(this, FloatingOverlayService::class.java)) }
        ) }
    }

    private fun startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startService(Intent(this, FloatingOverlayService::class.java))
    }

    private fun requestCapture() {
        if (!Settings.canDrawOverlays(this)) {
            startOverlay()
            return
        }
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val intent = Intent(this, CardCaptureService::class.java).apply {
                putExtra(CardCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(CardCaptureService.EXTRA_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, intent)
        }
    }
}

@Composable
private fun BlackjackApp(onStartOverlay: () -> Unit, onStartCapture: () -> Unit, onStopOverlay: () -> Unit) {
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
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("BLACKJACK", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("SMART AI • FLOATING + AUTO CARD SCAN", color = MaterialTheme.colorScheme.primary)
                Text("Jendela bisa dipindahkan, diubah ukuran dengan tombol +/− atau tarik sudut, diatur transparansinya, dan ditutup dengan X. Buka kembali kapan saja lewat tombol di bawah.")
                Button(onClick = onStartOverlay, modifier = Modifier.fillMaxWidth()) { Text("TAMPILKAN JENDELA MENGAMBANG") }
                OutlinedButton(onClick = onStartCapture, modifier = Modifier.fillMaxWidth()) { Text("MULAI BACA KARTU OTOMATIS (IZIN LAYAR)") }
                Text("Tombol X hanya menutup jendela. Tombol STOP menghentikan pembacaan kartu dan menutup jendela. Untuk membukanya lagi, tekan TAMPILKAN JENDELA MENGAMBANG.")
                OutlinedTextField(value = playerInput, onValueChange = { playerInput = it; result = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Kartu pemain (manual/cadangan)") }, singleLine = true)
                OutlinedTextField(value = dealerInput, onValueChange = { dealerInput = it; result = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Kartu terbuka dealer") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FilterChip(selected = doubleAllowed, onClick = { doubleAllowed = !doubleAllowed }, label = { Text("Double diizinkan") })
                    FilterChip(selected = surrenderAllowed, onClick = { surrenderAllowed = !surrenderAllowed }, label = { Text("Surrender") })
                }
                Button(onClick = {
                    val player = BlackjackStrategy.parseCards(playerInput)
                    val dealer = BlackjackStrategy.parseCards(dealerInput)
                    if (player == null || dealer == null || dealer.size != 1) {
                        error = "Periksa input kartu. Pemain minimal satu kartu dan dealer tepat satu kartu."; result = null
                    } else {
                        result = BlackjackStrategy.recommend(player, dealer.first(), doubleAllowed, surrenderAllowed)
                        history = (listOf("Pemain $playerInput vs dealer $dealerInput → ${result!!.first.label}") + history).take(20)
                        error = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("ANALISIS MANUAL") }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                result?.let { (move, reason) ->
                    Card { Column(Modifier.padding(16.dp)) {
                        Text("REKOMENDASI: ${move.label}", style = MaterialTheme.typography.headlineSmall)
                        Text(move.detail); Text(reason)
                    } }
                }
                Divider()
                Text("SMART BET ADVISOR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text("Profil risiko: SEDANG", color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = bankrollInput, onValueChange = { bankrollInput = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), label = { Text("Modal bermain") })
                OutlinedTextField(value = betInput, onValueChange = { betInput = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), label = { Text("Taruhan saat ini") })
                OutlinedTextField(value = sessionLossInput, onValueChange = { sessionLossInput = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), label = { Text("Kerugian sesi") })
                val bankroll = bankrollInput.toLongOrNull() ?: 0L
                val bet = betInput.toLongOrNull() ?: 0L
                val loss = sessionLossInput.toLongOrNull() ?: 0L
                val base = (bankroll * 0.01).toLong()
                val max = (bankroll * 0.02).toLong()
                val stop = (bankroll * 0.05).toLong()
                Text(when {
                    bankroll <= 0 || bet <= 0 -> "Periksa nilai modal dan taruhan."
                    loss >= stop -> "BERHENTI — batas kerugian sesi 5% tercapai."
                    bet > max -> "TURUNKAN BET — melebihi 2% modal."
                    else -> "JANGAN KEJAR KALAH. Pertahankan unit dasar sekitar 1% modal: $base. Batas bet 2%: $max. Batas rugi sesi: $stop."
                })
                Text("Riwayat analisis: ${history.size}")
                Text("Catatan: hasil OCR bisa keliru jika desain situs, animasi, atau posisi kartu tidak standar. Selalu cocokkan hasil deteksi sebelum mengikuti rekomendasi. Tidak ada strategi yang menjamin menang.")
            }
        }
    }
}