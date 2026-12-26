package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.model.LabWaveEntry
import com.example.model.LabWavePreset
import com.example.ui.components.ComicButton
import com.example.ui.components.ComicCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkOutline
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.PlasmaPink
import com.example.ui.theme.SunGold

@Composable
fun LabScreen(
    savedPresets: List<LabWavePreset>,
    onLaunchLabBattle: (mapId: String, startingSun: Int, entries: List<LabWaveEntry>) -> Unit,
    onSavePreset: (name: String, mapId: String, startingSun: Int, entries: List<LabWaveEntry>) -> Unit,
    onDeletePreset: (String) -> Unit,
    onAskAiForWave: (mapId: String, summary: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var presetName by remember { mutableStateOf("Thử Nghiệm Không Chiến") }
    var selectedMapId by remember { mutableStateOf("lab") }
    var startingSun by remember { mutableIntStateOf(450) }

    var draftZombieId by remember { mutableStateOf("balloon_raider") }
    var draftLane by remember { mutableIntStateOf(2) }
    var draftCount by remember { mutableIntStateOf(4) }
    var draftDelay by remember { mutableIntStateOf(2) }
    var draftSpeed by remember { mutableFloatStateOf(1.1f) }

    val entries = remember {
        mutableStateListOf(
            LabWaveEntry("balloon_raider", lane = 1, count = 3, delaySec = 1, speedMult = 1.1),
            LabWaveEntry("jetpack_baron", lane = 3, count = 2, delaySec = 6, speedMult = 1.2),
            LabWaveEntry("shield_brute", lane = 2, count = 2, delaySec = 10, speedMult = 1.0),
        )
    }

    val waveSummary = entries.joinToString("; ") {
        "${GameCatalog.zombieById(it.zombieType).name} x${it.count} (Làn ${it.lane}, trễ ${it.delaySec}s, tốc ${String.format("%.1f", it.speedMult)}x)"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Phòng Thí Nghiệm Đợt Quái", style = MaterialTheme.typography.headlineLarge, color = InkOutline)
            Text(
                "Tự thiết kế đội quân zombie bay & mặt đất, chọn bản đồ, lưu kịch bản lên đám mây và thử nghiệm đội hình laser!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Preset Name, Map & Sun Budget
        item {
            ComicCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Tên kịch bản thử nghiệm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lab_preset_name_input"),
                )
                Spacer(Modifier.height(10.dp))
                Text("Chọn Bản Đồ:", style = MaterialTheme.typography.labelMedium, color = InkOutline)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameCatalog.maps, key = { it.id }) { m ->
                        FilterChip(
                            selected = selectedMapId == m.id,
                            onClick = { selectedMapId = m.id },
                            label = { Text(m.name) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Mặt trời khởi đầu: $startingSun ☀", style = MaterialTheme.typography.labelMedium, color = InkOutline)
                Slider(
                    value = startingSun.toFloat(),
                    onValueChange = { startingSun = ((it.toInt() / 50) * 50).coerceIn(100, 1500) },
                    valueRange = 100f..1500f,
                )
            }
        }

        // Add Wave Group Card
        item {
            ComicCard(containerColor = Color(0xFFD9F7FF), modifier = Modifier.fillMaxWidth()) {
                Text("Thêm Nhóm Zombie Mới", style = MaterialTheme.typography.titleMedium, color = InkOutline)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameCatalog.zombies, key = { it.id }) { z ->
                        FilterChip(
                            selected = draftZombieId == z.id,
                            onClick = { draftZombieId = z.id },
                            label = { Text(if (z.isFlying) "✈ ${z.name}" else z.name) },
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Làn: $draftLane (0–4)", style = MaterialTheme.typography.labelSmall)
                        Slider(value = draftLane.toFloat(), onValueChange = { draftLane = it.toInt().coerceIn(0, 4) }, valueRange = 0f..4f, steps = 3)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Số lượng: $draftCount con", style = MaterialTheme.typography.labelSmall)
                        Slider(value = draftCount.toFloat(), onValueChange = { draftCount = it.toInt().coerceIn(1, 10) }, valueRange = 1f..10f, steps = 8)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Trễ xuất hiện: ${draftDelay}s", style = MaterialTheme.typography.labelSmall)
                        Slider(value = draftDelay.toFloat(), onValueChange = { draftDelay = it.toInt().coerceIn(0, 40) }, valueRange = 0f..40f)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tốc độ: ${String.format("%.1f", draftSpeed)}x", style = MaterialTheme.typography.labelSmall)
                        Slider(value = draftSpeed, onValueChange = { draftSpeed = it }, valueRange = 0.6f..2.2f)
                    }
                }
                ComicButton(
                    text = "THÊM VÀO ĐỢT SÓNG",
                    icon = Icons.Rounded.Add,
                    tag = "lab_add_entry_button",
                    topColor = LaserCyan,
                    bottomColor = Color(0xFF0077B6),
                    onClick = {
                        if (entries.size < 20) {
                            entries.add(
                                LabWaveEntry(
                                    zombieType = draftZombieId,
                                    lane = draftLane.toLong(),
                                    count = draftCount.toLong(),
                                    delaySec = draftDelay.toLong(),
                                    speedMult = draftSpeed.toDouble(),
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Current Wave Entries List
        item {
            Text("Danh Sách Nhóm Quái (${entries.size}/20)", style = MaterialTheme.typography.titleLarge, color = InkOutline)
        }
        itemsIndexed(entries) { idx, entry ->
            val zDef = GameCatalog.zombieById(entry.zombieType)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.8.dp, InkOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${if (zDef.isFlying) "✈ [BAY] " else ""}${zDef.name} × ${entry.count}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (zDef.isFlying) PlasmaPink else InkOutline,
                        )
                        Text(
                            "Làn ${entry.lane} • Xuất hiện giây ${entry.delaySec} • Tốc độ ${String.format("%.1f", entry.speedMult)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { entries.removeAt(idx) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Xóa nhóm quái", tint = DangerRed)
                    }
                }
            }
        }

        // Action Buttons: Run, Save, Ask AI Strategist
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComicButton(
                    text = "CHẠY THỬ NGAY",
                    icon = Icons.Rounded.PlayArrow,
                    tag = "lab_run_button",
                    enabled = entries.isNotEmpty(),
                    onClick = { onLaunchLabBattle(selectedMapId, startingSun, entries.toList()) },
                    modifier = Modifier.weight(1f),
                )
                ComicButton(
                    text = "LƯU",
                    icon = Icons.Rounded.Save,
                    tag = "lab_save_button",
                    enabled = entries.isNotEmpty(),
                    topColor = SunGold,
                    bottomColor = Color(0xFFC97B00),
                    textColor = InkOutline,
                    onClick = { onSavePreset(presetName, selectedMapId, startingSun, entries.toList()) },
                )
            }
            Spacer(Modifier.height(8.dp))
            ComicButton(
                text = "HỎI CỐ VẤN AI CHO ĐỢT QUÁI NÀY",
                icon = Icons.Rounded.AutoAwesome,
                tag = "lab_ask_ai_button",
                topColor = PlasmaPink,
                bottomColor = Color(0xFFB5175C),
                onClick = { onAskAiForWave(selectedMapId, waveSummary) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Saved Cloud Presets
        if (savedPresets.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Kịch Bản Đã Lưu Trên Đám Mây", style = MaterialTheme.typography.titleLarge, color = InkOutline)
            }
            items(savedPresets, key = { it.id }) { p ->
                ComicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium, color = InkOutline)
                            Text(
                                "${GameCatalog.mapById(p.mapId).name} • ${p.startingSun}☀ • ${p.entries.size} nhóm quái",
                                style = MaterialTheme.typography.labelSmall,
                                color = MeadowGreen,
                            )
                        }
                        Row {
                            IconButton(onClick = { onLaunchLabBattle(p.mapId, p.startingSun.toInt(), p.parsedEntries()) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Chạy kịch bản", tint = MeadowGreen)
                            }
                            IconButton(onClick = { onDeletePreset(p.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Xóa kịch bản", tint = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
