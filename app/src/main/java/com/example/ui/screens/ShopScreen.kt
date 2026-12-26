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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.drawPlantSprite
import com.example.game.drawYardTurret
import com.example.game.drawZombieSprite
import com.example.model.GameCatalog
import com.example.model.UpgradeState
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
fun ShopScreen(
    profile: UserProfile?,
    upgrades: List<UpgradeState>,
    onUpgrade: (category: String, entityId: String, nextLevel: Int, coinCost: Int, gemCost: Int) -> Unit,
    onSelectVisualTier: (category: String, entityId: String, tier: Int, currentLevel: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Plant, 1=Zombie, 2=Yard
    val inf = rememberInfiniteTransition(label = "shop_preview")
    val animPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "shop_phase",
    )

    fun getLevel(cat: String, id: String): Int =
        upgrades.firstOrNull { it.category == cat && it.entityId == id }?.level?.toInt()?.coerceIn(1, 5) ?: 1

    fun getTier(cat: String, id: String): Int =
        upgrades.firstOrNull { it.category == cat && it.entityId == id }?.selectedVisualTier?.toInt()?.coerceIn(1, 5) ?: getLevel(cat, id)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Cửa Hàng Nâng Cấp", style = MaterialTheme.typography.headlineLarge, color = InkOutline)
            CurrencyBar(coins = profile?.coins ?: 0L, gems = profile?.gems ?: 0L)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Mỗi cấp tăng sát thương, chống chịu và biến đổi ngoại hình (kính ngắm, giáp, hào quang & vương miện Hoàng Kim)!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Cây (8)", "Zombie (7)", "Sân Đấu (5)").forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("shop_tab_$idx"),
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            when (selectedTab) {
                0 -> items(GameCatalog.plants, key = { it.id }) { plant ->
                    val lvl = getLevel("plant", plant.id)
                    val tier = getTier("plant", plant.id)
                    val nextCoin = if (lvl < 5) plant.upgradeCostsCoins[lvl] else 0
                    val nextGem = if (lvl < 5) plant.upgradeCostsGems[lvl] else 0
                    ComicCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .background(plant.accentColor.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawPlantSprite(
                                        plantId = plant.id,
                                        center = Offset(size.width / 2f, size.height * 0.60f),
                                        unit = size.minDimension * 0.78f,
                                        tier = tier,
                                        animPhase = animPhase,
                                        chargeGlow = if (plant.isLaser) 0.55f else 0f,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(plant.name, style = MaterialTheme.typography.titleMedium, color = InkOutline)
                                    Spacer(Modifier.width(6.dp))
                                    BadgeChip("Cấp $lvl/5", SunGold)
                                }
                                Text(plant.skillTitle, style = MaterialTheme.typography.labelMedium, color = MeadowGreen)
                                Text(plant.skillDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Sát thương: ${plant.damageAt(lvl).toInt()}  •  Chống chịu: ${plant.hpAt(lvl).toInt()}  •  Giá: ${plant.sunCost}☀",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkOutline,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        // Visual Evolution Tier Switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (1..5).forEach { t ->
                                    val unlocked = t <= lvl
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            t == tier -> LaserCyan
                                            unlocked -> Color(0xFFD4F5D8)
                                            else -> Color(0xFFE6E1D6)
                                        },
                                        border = BorderStroke(1.5.dp, if (unlocked) InkOutline else Color.LightGray),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .clickable(enabled = unlocked) {
                                                onSelectVisualTier("plant", plant.id, t, lvl)
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("T$t", style = MaterialTheme.typography.labelSmall, color = if (t == tier) Color.White else InkOutline)
                                        }
                                    }
                                }
                            }
                            if (lvl < 5) {
                                ComicButton(
                                    text = "LÊN C${lvl + 1}: $nextCoin🪙" + (if (nextGem > 0) " $nextGem💎" else ""),
                                    icon = Icons.Rounded.ArrowUpward,
                                    tag = "upgrade_plant_${plant.id}",
                                    topColor = MeadowGreen,
                                    bottomColor = Color(0xFF1A6E33),
                                    onClick = { onUpgrade("plant", plant.id, lvl + 1, nextCoin, nextGem) },
                                )
                            } else {
                                BadgeChip("TỐI ĐA HOÀNG KIM", SunGold)
                            }
                        }
                    }
                }

                1 -> items(GameCatalog.zombies, key = { it.id }) { z ->
                    val lvl = getLevel("zombie", z.id)
                    val nextCoin = if (lvl < 5) z.upgradeCostsCoins[lvl] else 0
                    val nextGem = if (lvl < 5) z.upgradeCostsGems[lvl] else 0
                    ComicCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .background(z.accentColor.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawZombieSprite(
                                        zombieId = z.id,
                                        groundCenter = Offset(size.width / 2f, size.height * (if (z.isFlying) 0.72f else 0.62f)),
                                        unit = size.minDimension * 0.68f,
                                        level = lvl,
                                        animPhase = animPhase,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(z.name, style = MaterialTheme.typography.titleMedium, color = InkOutline)
                                    Spacer(Modifier.width(6.dp))
                                    if (z.isFlying) BadgeChip("BAY", PlasmaPink)
                                    Spacer(Modifier.width(4.dp))
                                    BadgeChip("Cấp $lvl/5", SunGold)
                                }
                                Text(z.skillTitle, style = MaterialTheme.typography.labelMedium, color = PlasmaPink)
                                Text(z.skillDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Máu: ${z.hpAt(lvl).toInt()}  •  Cắn: ${z.dpsAt(lvl).toInt()}/s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkOutline,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (lvl < 5) {
                                ComicButton(
                                    text = "NÂNG CẤP C${lvl + 1}: $nextCoin🪙" + (if (nextGem > 0) " $nextGem💎" else ""),
                                    icon = Icons.Rounded.Air,
                                    tag = "upgrade_zombie_${z.id}",
                                    topColor = PlasmaPink,
                                    bottomColor = Color(0xFFB5175C),
                                    onClick = { onUpgrade("zombie", z.id, lvl + 1, nextCoin, nextGem) },
                                )
                            } else {
                                BadgeChip("TỐI ĐA CẤP 5", SunGold)
                            }
                        }
                    }
                }

                else -> items(GameCatalog.yardUpgrades, key = { it.id }) { y ->
                    val lvl = getLevel("yard", y.id)
                    val nextCoin = if (lvl < 5) y.upgradeCostsCoins[lvl] else 0
                    val nextGem = if (lvl < 5) y.upgradeCostsGems[lvl] else 0
                    ComicCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(y.accentColor.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (y.id == "yard_turret") {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawYardTurret(
                                            center = Offset(size.width / 2f, size.height / 2f),
                                            unit = size.minDimension * 0.85f,
                                            ready = true,
                                            level = lvl,
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (y.id == "yard_fence") Icons.Rounded.Shield else Icons.Rounded.Bolt,
                                        contentDescription = y.name,
                                        tint = y.accentColor,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(y.name, style = MaterialTheme.typography.titleMedium, color = InkOutline)
                                    Spacer(Modifier.width(6.dp))
                                    BadgeChip("Cấp $lvl/5", SunGold)
                                }
                                Text(y.desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(y.statLabel, style = MaterialTheme.typography.labelSmall, color = LaserCyan)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (lvl < 5) {
                                ComicButton(
                                    text = "NÂNG SÂN C${lvl + 1}: $nextCoin🪙" + (if (nextGem > 0) " $nextGem💎" else ""),
                                    icon = Icons.Rounded.Shield,
                                    tag = "upgrade_yard_${y.id}",
                                    topColor = LaserCyan,
                                    bottomColor = Color(0xFF0077B6),
                                    onClick = { onUpgrade("yard", y.id, lvl + 1, nextCoin, nextGem) },
                                )
                            } else {
                                BadgeChip("SÂN TỐI ĐA", SunGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color,
        border = BorderStroke(1.5.dp, InkOutline),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkOutline,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
