package com.danimanx.replicant303.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.danimanx.replicant303.model.WaveformCatalog
import com.danimanx.replicant303.model.WaveformInfo
import com.danimanx.replicant303.ui.theme.LocalSkin

/**
 * 60-shape VCO waveform bank selector with family filters and live vector
 * single-cycle previews. Selecting a shape auditions it immediately.
 */
@Composable
fun WaveformPickerDialog(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalSkin.current
    var familyFilter by remember { mutableStateOf("ALL") }
    val filtered = remember(familyFilter) {
        if (familyFilter == "ALL") WaveformCatalog.all
        else WaveformCatalog.all.filter { it.family == familyFilter }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 560.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(skin.panel)
                .border(1.dp, skin.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "VCO WAVEFORM BANK // 60 SHAPES",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = skin.accent
                    )
                    val current = WaveformCatalog.info(selectedIndex)
                    Text(
                        "${(current.index + 1).toString().padStart(2, '0')} · ${current.name.uppercase()} [${current.family}]",
                        style = MaterialTheme.typography.labelSmall,
                        color = skin.textSecondary
                    )
                }
                ActionButton("DONE", accent = skin.accent, height = 30.dp, onClick = onDismiss)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                WaveformCatalog.families.forEach { family ->
                    val active = familyFilter == family
                    ActionButton(
                        text = family,
                        accent = skin.accentAlt,
                        selected = active,
                        height = 28.dp,
                        onClick = { familyFilter = family }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(filtered, key = { it.index }) { item ->
                    WaveformTile(
                        info = item,
                        selected = item.index == selectedIndex,
                        onClick = { onSelect(item.index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveformTile(
    info: WaveformInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    val skin = LocalSkin.current
    val samples = remember(info.index) { WaveformCatalog.previewSamples(info.index, 40) }
    val borderColor = if (selected) skin.accent else skin.line
    val bgColor = if (selected) skin.accent.copy(alpha = 0.14f) else skin.backgroundDeep.copy(alpha = 0.72f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${(info.index + 1).toString().padStart(2, '0')} ${info.name}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp
                ),
                color = if (selected) skin.accent else skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                info.family,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                color = if (selected) skin.accentAlt else skin.textMuted
            )
        }
        Spacer(Modifier.height(4.dp))
        WaveformMiniPreview(
            samples = samples,
            color = if (selected) skin.accent else skin.accentAlt.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        )
    }
}

@Composable
fun WaveformMiniPreview(
    samples: FloatArray,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        if (samples.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val mid = h * 0.5f
        val path = Path()
        val n = samples.size
        for (i in 0 until n) {
            val x = w * i / (n - 1f)
            val y = mid - samples[i] * (h * 0.42f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color.copy(alpha = 0.25f), style = Stroke(width = 4f, cap = StrokeCap.Round))
        drawPath(path, color = color, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
    }
}
