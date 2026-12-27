package com.movtery.zalithlauncher.ui.screens.content

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Painel inicial do Rei Launcher: jogar, perfis de desempenho e log */
@Composable
fun ReiHeader(onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    fun profile(name: String, ram: Int, resolution: Int) {
        GameSettings.ramAllocation.save(ram.coerceAtMost(getMaxMemoryForSettings(context)))
        RendererSettings.resolutionRatio.save(resolution)
        toast("Perfil $name aplicado")
    }

    fun copyLog() {
        val version = VersionsManager.currentVersion.value
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    version?.getLatestLog()?.takeIf { it.isFile }
                        ?.useLines { lines ->
                            val last = ArrayDeque<String>()
                            lines.forEach {
                                last.addLast(it)
                                if (last.size > 200) last.removeFirst()
                            }
                            last.joinToString("\n").takeLast(60_000)
                        }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                toast("Ainda não há log desta versão")
            } else {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("log", text))
                toast("Fim do log copiado")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFF047857))))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "👑 Rei Launcher",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge
            )
            Button(modifier = Modifier.height(52.dp), onClick = onPlay) {
                Text(text = "▶  JOGAR", style = MaterialTheme.typography.titleMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(modifier = Modifier.weight(1f), onClick = { profile("Leve", 2048, 65) }) {
                Text(text = "Leve", maxLines = 1)
            }
            FilledTonalButton(modifier = Modifier.weight(1f), onClick = { profile("Médio", 3072, 85) }) {
                Text(text = "Médio", maxLines = 1)
            }
            FilledTonalButton(modifier = Modifier.weight(1f), onClick = { profile("Bonito", 3584, 100) }) {
                Text(text = "Bonito", maxLines = 1)
            }
            FilledTonalButton(modifier = Modifier.weight(1f), onClick = { copyLog() }) {
                Text(text = "Log", maxLines = 1)
            }
        }
    }
}
