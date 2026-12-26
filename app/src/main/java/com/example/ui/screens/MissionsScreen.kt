package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DailyMission
import com.example.model.GameCatalog
import com.example.model.UserProfile
import com.example.ui.components.ComicButton
import com.example.ui.components.ComicCard
import com.example.ui.components.CurrencyBar
import com.example.ui.theme.InkOutline
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SunGold

@Composable
fun MissionsScreen(
    profile: UserProfile?,
    missions: List<DailyMission>,
    todayKey: String,
    onClaimMission: (DailyMission) -> Unit,
    onClaimDailyLogin: (coins: Int, gems: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val streak = (profile?.loginStreak ?: 0L).toInt()
    val claimedToday = profile?.lastClaimDate == todayKey
    val nextDayIndex = if (streak >= 7) 0 else streak
    val nextReward = GameCatalog.loginRewards[nextDayIndex]

    val completedCount = missions.count { it.progress >= it.target }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Nhiệm Vụ & Quà Ngày", style = MaterialTheme.typography.headlineLarge, color = InkOutline)
                CurrencyBar(coins = profile?.coins ?: 0L, gems = profile?.gems ?: 0L)
            }
        }

        // 7-Day Login Streak Strip
        item {
            ComicCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Điểm Danh 7 Ngày Liên Tiếp", style = MaterialTheme.typography.titleLarge, color = InkOutline)
                        Text("Chuỗi hiện tại: $streak/7 ngày", style = MaterialTheme.typography.bodyMedium, color = MeadowGreen)
                    }
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = SunGold, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameCatalog.loginRewards, key = { it.day }) { rew ->
                        val isPast = rew.day <= streak
                        val isToday = rew.day == nextReward.day && !claimedToday
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isToday -> SunGold
                                isPast -> Color(0xFFD4F5D8)
                                else -> Color(0xFFF3ECE0)
                            },
                            border = BorderStroke(if (isToday) 2.5.dp else 1.5.dp, InkOutline),
                            modifier = Modifier
                                .width(82.dp)
                                .clickable(enabled = isToday) { onClaimDailyLogin(rew.coins, rew.gems) },
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(rew.label, style = MaterialTheme.typography.labelSmall, color = InkOutline)
                                Text("+${rew.coins}🪙", style = MaterialTheme.typography.labelSmall, color = InkOutline)
                                Text("+${rew.gems}💎", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0077B6))
                                if (isPast) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Đã nhận", tint = MeadowGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ComicButton(
                    text = if (claimedToday) "ĐÃ ĐIỂM DANH HÔM NAY" else "NHẬN QUÀ ${nextReward.label.uppercase()} (+${nextReward.coins}🪙 +${nextReward.gems}💎)",
                    tag = "claim_daily_login_button",
                    enabled = !claimedToday,
                    topColor = SunGold,
                    bottomColor = Color(0xFFC97B00),
                    textColor = InkOutline,
                    onClick = { onClaimDailyLogin(nextReward.coins, nextReward.gems) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Daily Progress Summary
        item {
            ComicCard(containerColor = Color(0xFFD9F7FF)) {
                Text(
                    "Rương Tiến Độ Hôm Nay: $completedCount/${missions.size.coerceAtLeast(1)} Nhiệm Vụ",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkOutline,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (completedCount.toFloat() / missions.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                    color = LaserCyan,
                    trackColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
        }

        items(missions, key = { it.id }) { m ->
            val done = m.progress >= m.target
            ComicCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = InkOutline)
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (m.progress.toFloat() / m.target.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) },
                            color = if (done) MeadowGreen else SunGold,
                            trackColor = Color(0xFFE6DFD3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${m.progress}/${m.target}", style = MaterialTheme.typography.labelSmall, color = InkOutline)
                            Spacer(Modifier.width(12.dp))
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SunGold, modifier = Modifier.size(15.dp))
                            Text("+${m.rewardCoins}", style = MaterialTheme.typography.labelSmall, color = InkOutline)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Diamond, contentDescription = null, tint = LaserCyan, modifier = Modifier.size(15.dp))
                            Text("+${m.rewardGems}", style = MaterialTheme.typography.labelSmall, color = InkOutline)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    ComicButton(
                        text = when {
                            m.claimed -> "ĐÃ NHẬN"
                            done -> "NHẬN THƯỞNG"
                            else -> "ĐANG LÀM"
                        },
                        enabled = done && !m.claimed,
                        tag = "claim_mission_${m.id}",
                        topColor = if (done && !m.claimed) MeadowGreen else Color(0xFFB5AEA2),
                        bottomColor = if (done && !m.claimed) Color(0xFF1A6E33) else Color(0xFF8A8378),
                        onClick = { onClaimMission(m) },
                    )
                }
            }
        }
    }
}
