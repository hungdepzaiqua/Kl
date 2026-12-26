package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.MusicAiUiState
import com.example.ai.SkinGenUiState
import com.example.ai.StrategyUiState
import com.example.ai.TerraAiViewModel
import com.example.audio.AdaptiveAudioEngine
import com.example.model.AiCreation
import com.example.model.GameCatalog
import com.example.ui.components.ComicButton
import com.example.ui.components.ComicCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkOutline
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.PlasmaPink
import com.example.ui.theme.SunGold

@Composable
fun AiStudioScreen(
    aiViewModel: TerraAiViewModel,
    audio: AdaptiveAudioEngine,
    plantLevels: Map<String, Int>,
    yardLevels: Map<String, Int>,
    savedCreations: List<AiCreation>,
    initialTab: Int = 0,
    prefillMapId: String = "meadow",
    prefillWaveSummary: String = "",
    modifier: Modifier = Modifier,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val skinState by aiViewModel.skinState.collectAsState()
    val strategyState by aiViewModel.strategyState.collectAsState()
    val musicState by aiViewModel.musicAiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
    ) {
        Text("Xưởng Sáng Tạo AI", style = MaterialTheme.typography.headlineLarge, color = InkOutline)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                label = { Text("Skin 1K/2K/4K") },
                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("ai_tab_skin"),
            )
            FilterChip(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                label = { Text("Cố Vấn Sâu") },
                leadingIcon = { Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("ai_tab_strategy"),
            )
            FilterChip(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                label = { Text("Nhạc Nền") },
                leadingIcon = { Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("ai_tab_music"),
            )
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 18.dp),
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        SkinStudioSection(
                            aiViewModel = aiViewModel,
                            skinState = skinState,
                        )
                    }
                }
                1 -> {
                    item {
                        StrategyAdvisorSection(
                            aiViewModel = aiViewModel,
                            strategyState = strategyState,
                            plantLevels = plantLevels,
                            yardLevels = yardLevels,
                            prefillMapId = prefillMapId,
                            prefillWaveSummary = prefillWaveSummary,
                        )
                    }
                }
                else -> {
                    item {
                        MusicStudioSection(
                            aiViewModel = aiViewModel,
                            audio = audio,
                            musicState = musicState,
                        )
                    }
                }
            }

            if (savedCreations.isNotEmpty()) {
                item {
                    Text("Lịch Sử Sáng Tạo Đã Lưu", style = MaterialTheme.typography.titleLarge, color = InkOutline)
                }
                items(savedCreations.take(6), key = { it.id }) { c ->
                    ComicCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${c.title}${if (!c.imageSize.isNullOrBlank()) " • ${c.imageSize}" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkOutline,
                        )
                        Text(c.prompt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinStudioSection(
    aiViewModel: TerraAiViewModel,
    skinState: SkinGenUiState,
) {
    var selectedEntityId by remember { mutableStateOf("prism_laser") }
    var selectedCategory by remember { mutableStateOf("plant") }
    var selectedSize by remember { mutableStateOf("1K") }
    var prompt by remember { mutableStateOf("Giáp pha lê hoàng kim phát sáng xanh ngọc, đeo kính phi công tinh nghịch") }

    val entityName = if (selectedCategory == "plant") GameCatalog.plantById(selectedEntityId).name
    else GameCatalog.zombieById(selectedEntityId).name

    ComicCard(modifier = Modifier.fillMaxWidth()) {
        Text("Tạo Skin Cây & Zombie (gemini-nano-banana-3)", style = MaterialTheme.typography.titleMedium, color = InkOutline)
        Text(
            "Chọn nhân vật, mô tả ngoại hình và độ phân giải 1K / 2K / 4K. Thời gian kết xuất thường 30–60 giây.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text("Chọn Nhân Vật:", style = MaterialTheme.typography.labelMedium, color = InkOutline)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GameCatalog.plants, key = { it.id }) { p ->
                FilterChip(
                    selected = selectedCategory == "plant" && selectedEntityId == p.id,
                    onClick = { selectedCategory = "plant"; selectedEntityId = p.id },
                    label = { Text(p.shortName) },
                )
            }
            items(GameCatalog.zombies, key = { it.id }) { z ->
                FilterChip(
                    selected = selectedCategory == "zombie" && selectedEntityId == z.id,
                    onClick = { selectedCategory = "zombie"; selectedEntityId = z.id },
                    label = { Text(if (z.isFlying) "✈ ${z.name}" else z.name) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Độ Phân Giải Ảnh:", style = MaterialTheme.typography.labelMedium, color = InkOutline)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("1K", "2K", "4K").forEach { size ->
                FilterChip(
                    selected = selectedSize == size,
                    onClick = { selectedSize = size },
                    label = { Text(size) },
                    modifier = Modifier.testTag("skin_size_$size"),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Mô tả ý tưởng skin") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("skin_prompt_input"),
        )
        Spacer(Modifier.height(10.dp))
        ComicButton(
            text = "TẠO SKIN $selectedSize CHO ${entityName.uppercase()}",
            icon = Icons.Rounded.AutoAwesome,
            tag = "generate_skin_button",
            enabled = skinState !is SkinGenUiState.Loading && prompt.isNotBlank(),
            topColor = PlasmaPink,
            bottomColor = Color(0xFFB5175C),
            onClick = { aiViewModel.generateSkin(selectedEntityId, selectedCategory, entityName, prompt, selectedSize) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        when (skinState) {
            is SkinGenUiState.Loading -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = PlasmaPink)
                    Spacer(Modifier.width(10.dp))
                    Text("Đang tạo ảnh ${skinState.sizeLabel} (30–60s)...", style = MaterialTheme.typography.bodyLarge, color = InkOutline)
                }
            }
            is SkinGenUiState.Success -> {
                Image(
                    bitmap = skinState.bitmap.asImageBitmap(),
                    contentDescription = "Skin AI đã tạo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Spacer(Modifier.height(6.dp))
                Text("Đã lưu skin ${skinState.sizeLabel} cho $entityName!", style = MaterialTheme.typography.labelMedium, color = MeadowGreen)
            }
            is SkinGenUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFDAD6),
                    border = BorderStroke(1.5.dp, DangerRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(skinState.message, style = MaterialTheme.typography.bodyMedium, color = DangerRed, modifier = Modifier.padding(10.dp))
                }
            }
            SkinGenUiState.Idle -> Unit
        }
    }
}

@Composable
private fun StrategyAdvisorSection(
    aiViewModel: TerraAiViewModel,
    strategyState: StrategyUiState,
    plantLevels: Map<String, Int>,
    yardLevels: Map<String, Int>,
    prefillMapId: String,
    prefillWaveSummary: String,
) {
    var selectedMapId by remember(prefillMapId) { mutableStateOf(prefillMapId) }
    var question by remember(prefillWaveSummary) {
        mutableStateOf(
            if (prefillWaveSummary.isNotBlank()) "Hãy tối ưu đội hình chống đợt quái Lab này và chỉ thứ tự nâng cấp sân."
            else "Đề xuất đội hình kết hợp cây Laser và Phòng Không để vượt nhanh bản đồ này."
        )
    }
    val mapDef = GameCatalog.mapById(selectedMapId)
    val plantSummary = GameCatalog.plants.joinToString { "${it.shortName}: C${plantLevels[it.id] ?: 1}" }
    val yardSummary = GameCatalog.yardUpgrades.joinToString { "${it.name}: C${yardLevels[it.id] ?: 1}" }
    val waveText = prefillWaveSummary.ifBlank { "Đợt sóng tiêu chuẩn gồm zombie đất, Bóng Bay, Jetpack Baron và Boss Khí Cầu." }

    ComicCard(modifier = Modifier.fillMaxWidth()) {
        Text("Cố Vấn Chiến Thuật Suy Luận Sâu (gemini-4-carbon)", style = MaterialTheme.typography.titleMedium, color = InkOutline)
        Text(
            "Chế độ ThinkingLevel.HIGH không giới hạn độ dài phản hồi — phân tích sâu từng làn phòng thủ.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GameCatalog.maps, key = { it.id }) { m ->
                FilterChip(
                    selected = selectedMapId == m.id,
                    onClick = { selectedMapId = m.id },
                    label = { Text(m.name) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            label = { Text("Câu hỏi chiến thuật") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("strategy_question_input"),
        )
        Spacer(Modifier.height(10.dp))
        ComicButton(
            text = "PHÂN TÍCH CHIẾN THUẬT (SUY LUẬN CAO)",
            icon = Icons.Rounded.Psychology,
            tag = "ask_strategy_button",
            enabled = strategyState !is StrategyUiState.Loading && strategyState !is StrategyUiState.Streaming,
            topColor = LaserCyan,
            bottomColor = Color(0xFF0077B6),
            onClick = {
                aiViewModel.askStrategyAdvisor(
                    mapName = mapDef.name,
                    mechanicDesc = mapDef.mechanicLabel,
                    plantSummary = plantSummary,
                    yardSummary = yardSummary,
                    waveSummary = waveText,
                    userQuestion = question,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        when (strategyState) {
            is StrategyUiState.Loading -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = LaserCyan)
                    Spacer(Modifier.width(10.dp))
                    Text("AI đang suy luận sâu...", style = MaterialTheme.typography.bodyLarge, color = InkOutline)
                }
            }
            is StrategyUiState.Streaming -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFFFF),
                    border = BorderStroke(1.5.dp, LaserCyan),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strategyState.text, style = MaterialTheme.typography.bodyLarge, color = InkOutline, modifier = Modifier.padding(12.dp))
                }
            }
            is StrategyUiState.Success -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFFFF),
                    border = BorderStroke(1.5.dp, MeadowGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strategyState.text, style = MaterialTheme.typography.bodyLarge, color = InkOutline, modifier = Modifier.padding(12.dp))
                }
            }
            is StrategyUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFDAD6),
                    border = BorderStroke(1.5.dp, DangerRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strategyState.message, style = MaterialTheme.typography.bodyMedium, color = DangerRed, modifier = Modifier.padding(10.dp))
                }
            }
            StrategyUiState.Idle -> Unit
        }
    }
}

@Composable
private fun MusicStudioSection(
    aiViewModel: TerraAiViewModel,
    audio: AdaptiveAudioEngine,
    musicState: MusicAiUiState,
) {
    var selectedMapId by remember { mutableStateOf("meadow") }
    var moodPrompt by remember { mutableStateOf("Nhịp điệu vui nhộn, marimba & trống tưng bừng, kích thích hào hứng khi bắn laser") }
    var intensePreview by remember { mutableStateOf(false) }

    ComicCard(modifier = Modifier.fillMaxWidth()) {
        Text("Xưởng Nhạc Nền Vui Tươi Theo Bản Đồ", style = MaterialTheme.typography.titleMedium, color = InkOutline)
        Text(
            "4 bản phối hoạt hình tích hợp sẵn chạy tức thì bằng bộ tổng hợp âm thanh đa kênh & tự tăng tốc ở đợt cuối!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        GameCatalog.maps.forEach { map ->
            val playing = audio.currentMapId == map.id && audio.musicEnabled
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selectedMapId == map.id) SunGold.copy(alpha = 0.25f) else Color.White,
                border = BorderStroke(1.8.dp, if (selectedMapId == map.id) SunGold else InkOutline),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(map.name, style = MaterialTheme.typography.titleMedium, color = InkOutline)
                        Text("${map.musicTag} • ${map.musicBpm} BPM", style = MaterialTheme.typography.labelSmall, color = MeadowGreen)
                    }
                    Row {
                        ComicButton(
                            text = if (playing && selectedMapId == map.id) "ĐANG PHÁT" else "NGHE",
                            icon = if (playing && selectedMapId == map.id) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            tag = "play_music_${map.id}",
                            topColor = MeadowGreen,
                            bottomColor = Color(0xFF1A6E33),
                            onClick = {
                                selectedMapId = map.id
                                audio.updateSettings(true, audio.sfxEnabled, audio.musicVolume, audio.sfxVolume)
                                audio.setMapTheme(map.id, intensePreview)
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = intensePreview,
                onClick = {
                    intensePreview = !intensePreview
                    audio.setMapTheme(selectedMapId, intensePreview)
                },
                label = { Text("Bản Cao Trào (Đợt Cuối)") },
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = moodPrompt,
            onValueChange = { moodPrompt = it },
            label = { Text("Mô tả giai điệu muốn gửi AI (lyria-4)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        ComicButton(
            text = "THỬ TẠO BẢN PHỐI AI (LYRIA-4)",
            icon = Icons.Rounded.MusicNote,
            tag = "request_ai_music_button",
            enabled = musicState !is MusicAiUiState.Loading,
            topColor = SunGold,
            bottomColor = Color(0xFFC97B00),
            textColor = InkOutline,
            onClick = {
                aiViewModel.requestAiMusicTrack(selectedMapId, GameCatalog.mapById(selectedMapId).name, moodPrompt)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        when (musicState) {
            is MusicAiUiState.Loading -> {
                Spacer(Modifier.height(8.dp))
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
            }
            is MusicAiUiState.Success -> {
                Spacer(Modifier.height(8.dp))
                Text(musicState.message, style = MaterialTheme.typography.bodyMedium, color = MeadowGreen)
            }
            is MusicAiUiState.Error -> {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFECC2),
                    border = BorderStroke(1.5.dp, SunGold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(musicState.message, style = MaterialTheme.typography.bodyMedium, color = InkOutline, modifier = Modifier.padding(10.dp))
                }
            }
            MusicAiUiState.Idle -> Unit
        }
    }
}
