package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.drawPlantSprite
import com.example.game.drawZombieSprite
import com.example.model.GameCatalog
import com.example.model.StageDef
import com.example.model.UserProfile
import com.example.ui.components.ComicButton
import com.example.ui.components.ComicCard
import com.example.ui.components.CurrencyBar
import com.example.ui.theme.InkOutline
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.PlasmaPink
import com.example.ui.theme.SunGold

@Composable
fun MainMenuScreen(
    profile: UserProfile?,
    selectedMapId: String,
    onSelectMap: (String) -> Unit,
    onStartStage: (StageDef) -> Unit,
    onStartEndless: (String) -> Unit,
    onOpenTab: (String) -> Unit,
    onToggleMusic: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "menu_anim")
    val animPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val flyProgress by inf.animateFloat(
        initialValue = 1.15f,
        targetValue = -0.15f,
        animationSpec = infiniteRepeatable(tween(9500, easing = LinearEasing), RepeatMode.Restart),
        label = "fly",
    )

    val highestStage = (profile?.highestStage ?: 1L).toInt().coerceIn(1, 12)
    val nextStage = GameCatalog.stageByNumber(highestStage)
    val activeMap = GameCatalog.mapById(selectedMapId)
    val mapStages = GameCatalog.stages.filter { it.mapId == selectedMapId }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_menu) else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CurrencyBar(
                    coins = profile?.coins ?: 600L,
                    gems = profile?.gems ?: 45L,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier.testTag("toggle_music_button"),
                    ) {
                        Icon(
                            imageVector = if (profile?.musicEnabled != false) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Bật/tắt nhạc nền",
                            tint = InkOutline,
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Đăng xuất",
                            tint = InkOutline,
                        )
                    }
                }
            }
        }

        // Animated Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(3.dp, InkOutline),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_hero_menu,
                        contentDescription = "Terra Clash Banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xBB182B19), Color(0x33000000), Color(0x55122536))
                                )
                            )
                    )
                    // Live 2D sprite actors dancing over the menu banner!
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPlantSprite(
                            plantId = "prism_laser",
                            center = Offset(size.width * 0.14f, size.height * 0.78f),
                            unit = size.height * 0.24f,
                            tier = 4,
                            animPhase = animPhase,
                            chargeGlow = 0.6f,
                        )
                        drawZombieSprite(
                            zombieId = "balloon_raider",
                            groundCenter = Offset(size.width * flyProgress, size.height * 0.42f),
                            unit = size.height * 0.19f,
                            level = 2,
                            animPhase = animPhase * 1.4f,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SunGold,
                            border = BorderStroke(2.dp, InkOutline),
                        ) {
                            Text(
                                text = "TERRA CLASH",
                                style = MaterialTheme.typography.headlineLarge,
                                color = InkOutline,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Xin chào, ${profile?.displayName ?: "Chiến Binh"}!",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Kỷ lục Vô Tận: Đợt ${profile?.endlessBestWave ?: 0} • Ải cao nhất: $highestStage/12",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFFF3B0),
                        )
                    }
                }
            }
        }

        // Primary Action Buttons Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ComicButton(
                    text = "CHƠI NGAY (ẢI $highestStage)",
                    icon = Icons.Rounded.PlayArrow,
                    tag = "play_now_button",
                    topColor = MeadowGreen,
                    bottomColor = Color(0xFF1A6E33),
                    onClick = { onStartStage(nextStage) },
                    modifier = Modifier.weight(1.3f),
                )
                ComicButton(
                    text = "VÔ TẬN",
                    icon = Icons.Rounded.AllInclusive,
                    tag = "play_endless_button",
                    topColor = LaserCyan,
                    bottomColor = Color(0xFF0077B6),
                    onClick = { onStartEndless(selectedMapId) },
                    modifier = Modifier.weight(0.9f),
                )
            }
        }

        // Quick Hub Shortcuts (Shop, Missions, Lab, AI Studio)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShortcutTile("Cửa Hàng", Icons.Rounded.Storefront, SunGold, "shortcut_shop", Modifier.weight(1f)) { onOpenTab("shop") }
                ShortcutTile("Nhiệm Vụ", Icons.Rounded.CardGiftcard, PlasmaPink, "shortcut_missions", Modifier.weight(1f)) { onOpenTab("missions") }
                ShortcutTile("Lab Quái", Icons.Rounded.Science, MeadowGreen, "shortcut_lab", Modifier.weight(1f)) { onOpenTab("lab") }
                ShortcutTile("AI Studio", Icons.Rounded.AutoAwesome, LaserCyan, "shortcut_ai", Modifier.weight(1f)) { onOpenTab("ai") }
            }
        }

        // 4 Unique Maps Selector
        item {
            Text(
                text = "Chọn Bản Đồ Chiến Trường",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(GameCatalog.maps, key = { it.id }) { map ->
                    val selected = map.id == selectedMapId
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) SunGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (selected) 3.dp else 2.dp, if (selected) SunGold else InkOutline),
                        modifier = Modifier
                            .width(210.dp)
                            .testTag("map_card_${map.id}")
                            .clickable { onSelectMap(map.id) },
                    ) {
                        Column {
                            val mapPreview = if (LocalInspectionMode.current) painterResource(map.bgResId) else null
                            AsyncImage(
                                model = map.bgResId,
                                contentDescription = map.name,
                                placeholder = mapPreview,
                                error = mapPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                            )
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(map.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(map.mechanicLabel, style = MaterialTheme.typography.labelSmall, color = MeadowGreen)
                                Text("Nhạc: ${map.musicTag}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Stage Grid for selected map (or quick Lab entry if Lab map selected)
        item {
            ComicCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (selectedMapId == "lab") "Đấu Trường Phòng Thí Nghiệm" else "Các Ải Tại ${activeMap.name}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = activeMap.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                if (selectedMapId == "lab") {
                    ComicButton(
                        text = "MỞ PHÒNG THÍ NGHIỆM TẠO ĐỢT QUÁI",
                        icon = Icons.Rounded.Science,
                        tag = "open_lab_from_map",
                        onClick = { onOpenTab("lab") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        mapStages.forEach { st ->
                            val unlocked = st.stageNumber <= highestStage
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (unlocked) Color(0xFFD4F5D8) else Color(0xFFE0DAD0),
                                border = BorderStroke(2.dp, if (unlocked) InkOutline else Color(0xFF9E9487)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stage_button_${st.stageNumber}")
                                    .clickable(enabled = unlocked) { onStartStage(st) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = "Ải ${st.stageNumber}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (unlocked) InkOutline else Color.Gray,
                                    )
                                    Text(
                                        text = if (unlocked) "${st.totalWaves} đợt" else "Khóa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) MeadowGreen else Color.Gray,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.22f),
        border = BorderStroke(2.dp, InkOutline),
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = label, tint = InkOutline, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = InkOutline, maxLines = 1)
        }
    }
}
