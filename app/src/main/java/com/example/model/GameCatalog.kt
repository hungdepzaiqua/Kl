package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.R

enum class TargetLayer { GROUND, AIR, BOTH }

data class PlantDef(
    val id: String,
    val name: String,
    val shortName: String,
    val sunCost: Int,
    val cooldownSec: Float,
    val baseHp: Float,
    val baseDamage: Float,
    val fireRateSec: Float,
    val targetLayer: TargetLayer,
    val isLaser: Boolean = false,
    val isSplash: Boolean = false,
    val isSunProducer: Boolean = false,
    val isWall: Boolean = false,
    val isSlow: Boolean = false,
    val isChrono: Boolean = false,
    val accentColor: Color,
    val secondaryColor: Color,
    val skillTitle: String,
    val skillDesc: String,
    val upgradeCostsCoins: List<Int> = listOf(0, 180, 380, 720, 1200),
    val upgradeCostsGems: List<Int> = listOf(0, 0, 5, 12, 25),
) {
    fun damageAt(level: Int): Float = baseDamage * (1f + (level.coerceIn(1, 5) - 1) * 0.28f)
    fun hpAt(level: Int): Float = baseHp * (1f + (level.coerceIn(1, 5) - 1) * 0.30f)
    fun fireRateAt(level: Int): Float = (fireRateSec * (1f - (level.coerceIn(1, 5) - 1) * 0.08f)).coerceAtLeast(0.45f)
}

data class ZombieDef(
    val id: String,
    val name: String,
    val isFlying: Boolean,
    val isBoss: Boolean = false,
    val baseHp: Float,
    val baseSpeed: Float, // tiles per second
    val baseDps: Float,
    val sunScore: Int,
    val bodyColor: Color,
    val accentColor: Color,
    val skillTitle: String,
    val skillDesc: String,
    val upgradeCostsCoins: List<Int> = listOf(0, 150, 320, 620, 1050),
    val upgradeCostsGems: List<Int> = listOf(0, 0, 4, 10, 20),
) {
    fun hpAt(level: Int): Float = baseHp * (1f + (level.coerceIn(1, 5) - 1) * 0.25f)
    fun dpsAt(level: Int): Float = baseDps * (1f + (level.coerceIn(1, 5) - 1) * 0.20f)
}

data class YardUpgradeDef(
    val id: String,
    val name: String,
    val accentColor: Color,
    val desc: String,
    val statLabel: String,
    val upgradeCostsCoins: List<Int> = listOf(0, 220, 450, 820, 1400),
    val upgradeCostsGems: List<Int> = listOf(0, 0, 6, 15, 30),
)

data class MapDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val bgResId: Int,
    val skyTop: Color,
    val skyBottom: Color,
    val tileLight: Color,
    val tileDark: Color,
    val borderColor: Color,
    val weatherKind: String,
    val mechanicLabel: String,
    val musicBpm: Int,
    val musicTag: String,
    val startingSunBonus: Int = 0,
    val flyingRateBonus: Float = 1f,
)

data class StageDef(
    val stageNumber: Int,
    val mapId: String,
    val title: String,
    val startingSun: Int,
    val totalWaves: Int,
    val rewardCoins: Int,
    val rewardGems: Int,
    val allowedZombies: List<String>,
    val flyingWaveIntensity: Float,
)

data class LoginRewardDef(
    val day: Int,
    val coins: Int,
    val gems: Int,
    val label: String,
)

object GameCatalog {
    val plants = listOf(
        PlantDef(
            id = "sun_dynamo",
            name = "Hướng Dương Dynamo",
            shortName = "Dynamo",
            sunCost = 50,
            cooldownSec = 4.2f,
            baseHp = 110f,
            baseDamage = 0f,
            fireRateSec = 6.2f,
            targetLayer = TargetLayer.GROUND,
            isSunProducer = true,
            accentColor = Color(0xFFFFB703),
            secondaryColor = Color(0xFF4CAF50),
            skillTitle = "Lõi Mặt Trời Đôi",
            skillDesc = "Tạo năng lượng mặt trời rực rỡ nhanh hơn theo từng cấp và phát sáng khi đầy sạc."
        ),
        PlantDef(
            id = "prism_laser",
            name = "Lăng Kính Laser",
            shortName = "Laser",
            sunCost = 150,
            cooldownSec = 6.0f,
            baseHp = 130f,
            baseDamage = 36f,
            fireRateSec = 1.9f,
            targetLayer = TargetLayer.BOTH,
            isLaser = true,
            accentColor = Color(0xFF00D4FF),
            secondaryColor = Color(0xFF2EA44F),
            skillTitle = "Tia Quang Học Xuyên Hàng",
            skillDesc = "Bắn tia laser xanh ngọc xuyên thủng cả zombie mặt đất lẫn zombie bay trên cùng làn!"
        ),
        PlantDef(
            id = "sky_flak",
            name = "Pháo Mầm Phòng Không",
            shortName = "Phòng Không",
            sunCost = 125,
            cooldownSec = 5.0f,
            baseHp = 120f,
            baseDamage = 34f,
            fireRateSec = 1.35f,
            targetLayer = TargetLayer.AIR,
            isSplash = true,
            accentColor = Color(0xFF4CC9F0),
            secondaryColor = Color(0xFFFB8500),
            skillTitle = "Đạn Nổ Chặn Trời",
            skillDesc = "Chuyên săn lùng zombie biết bay với sát thương lan, gây nổ tung bóng bay & jetpack."
        ),
        PlantDef(
            id = "volt_repeater",
            name = "Xạ Thủ Sét Đôi",
            shortName = "Sét Đôi",
            sunCost = 100,
            cooldownSec = 4.0f,
            baseHp = 125f,
            baseDamage = 24f,
            fireRateSec = 1.15f,
            targetLayer = TargetLayer.GROUND,
            accentColor = Color(0xFF8ECAE6),
            secondaryColor = Color(0xFF38B000),
            skillTitle = "Liên Thanh Tia Điện",
            skillDesc = "Bắn liên tục đạn điện cực nhanh dọn sạch zombie mặt đất; cấp cao bắn 2 tia song song."
        ),
        PlantDef(
            id = "frost_capacitor",
            name = "Tụ Băng Điện Từ",
            shortName = "Tụ Băng",
            sunCost = 125,
            cooldownSec = 6.5f,
            baseHp = 140f,
            baseDamage = 18f,
            fireRateSec = 1.65f,
            targetLayer = TargetLayer.BOTH,
            isSlow = true,
            accentColor = Color(0xFF72EFDD),
            secondaryColor = Color(0xFF0077B6),
            skillTitle = "Sóng Hàn Đóng Băng",
            skillDesc = "Làm chậm 45% tốc độ di chuyển cả đội quân đất và bay trúng đạn."
        ),
        PlantDef(
            id = "shield_root",
            name = "Rễ Khiên Gai Thép",
            shortName = "Khiên Gai",
            sunCost = 75,
            cooldownSec = 8.0f,
            baseHp = 480f,
            baseDamage = 10f,
            fireRateSec = 1.0f,
            targetLayer = TargetLayer.GROUND,
            isWall = true,
            accentColor = Color(0xFF8D6E63),
            secondaryColor = Color(0xFFA7C957),
            skillTitle = "Giáp Gai Phản Đòn",
            skillDesc = "Lá chắn siêu bền chặn bước zombie mặt đất và phản sát thương khi bị cắn."
        ),
        PlantDef(
            id = "plasma_mortar",
            name = "Súng Cối Plasma",
            shortName = "Plasma",
            sunCost = 175,
            cooldownSec = 8.5f,
            baseHp = 115f,
            baseDamage = 58f,
            fireRateSec = 2.6f,
            targetLayer = TargetLayer.BOTH,
            isSplash = true,
            accentColor = Color(0xFFFF4D8D),
            secondaryColor = Color(0xFF5A189A),
            skillTitle = "Cầu Lửa Diện Rộng",
            skillDesc = "Phóng quả cầu plasma rực hồng phát nổ lan rộng cả làn, hạ gục bầy quái dày đặc."
        ),
        PlantDef(
            id = "chrono_fern",
            name = "Dương Xỉ Thời Gian",
            shortName = "Thời Gian",
            sunCost = 200,
            cooldownSec = 11.0f,
            baseHp = 150f,
            baseDamage = 26f,
            fireRateSec = 3.2f,
            targetLayer = TargetLayer.BOTH,
            isChrono = true,
            isLaser = true,
            accentColor = Color(0xFFC77DFF),
            secondaryColor = Color(0xFF3A86FF),
            skillTitle = "Chùm Tia Ngưng Đọng",
            skillDesc = "Bắn xung laser tím làm khựng đứng mọi mục tiêu trong làn trong thoáng chốc."
        ),
    )

    val zombies = listOf(
        ZombieDef(
            id = "walker_imp",
            name = "Zombie Lang Thang",
            isFlying = false,
            baseHp = 95f,
            baseSpeed = 0.40f,
            baseDps = 22f,
            sunScore = 10,
            bodyColor = Color(0xFF7CB342),
            accentColor = Color(0xFF6D4C41),
            skillTitle = "Đội Hình Đông Đúc",
            skillDesc = "Di chuyển ổn định theo làn đất, thường mở màn mỗi đợt tấn công."
        ),
        ZombieDef(
            id = "cone_scout",
            name = "Zombie Mũ Nón Thép",
            isFlying = false,
            baseHp = 195f,
            baseSpeed = 0.37f,
            baseDps = 26f,
            sunScore = 15,
            bodyColor = Color(0xFF689F38),
            accentColor = Color(0xFFFF7043),
            skillTitle = "Giáp Đầu Chống Đạn",
            skillDesc = "Đội chiếc nón gia cố giúp chống chịu gần gấp đôi sát thương thường."
        ),
        ZombieDef(
            id = "balloon_raider",
            name = "Zombie Bóng Bay",
            isFlying = true,
            baseHp = 115f,
            baseSpeed = 0.56f,
            baseDps = 25f,
            sunScore = 20,
            bodyColor = Color(0xFF81C784),
            accentColor = Color(0xFFFF4D8D),
            skillTitle = "Bay Vượt Tường Khiên",
            skillDesc = "Lơ lửng trên cao vượt qua Khiên Gai & đạn đất! Cần Phòng Không hoặc Laser để hạ."
        ),
        ZombieDef(
            id = "jetpack_baron",
            name = "Nam Tước Jetpack",
            isFlying = true,
            baseHp = 175f,
            baseSpeed = 0.72f,
            baseDps = 32f,
            sunScore = 30,
            bodyColor = Color(0xFF9CCC65),
            accentColor = Color(0xFFFFB703),
            skillTitle = "Tăng Tốc Phản Lực",
            skillDesc = "Lao nhanh trên không bằng động cơ lửa, cực kỳ nguy hiểm ở các làn bỏ trống."
        ),
        ZombieDef(
            id = "storm_glider",
            name = "Kẻ Lướt Gió Bão",
            isFlying = true,
            baseHp = 150f,
            baseSpeed = 0.64f,
            baseDps = 28f,
            sunScore = 25,
            bodyColor = Color(0xFF4DB6AC),
            accentColor = Color(0xFF00D4FF),
            skillTitle = "Cánh Lượn Tránh Đòn",
            skillDesc = "Lướt gió nhẹ nhàng qua chiến trường trên không cùng luồng khí xoáy."
        ),
        ZombieDef(
            id = "shield_brute",
            name = "Quái Vật Thiết Giáp",
            isFlying = false,
            baseHp = 370f,
            baseSpeed = 0.31f,
            baseDps = 40f,
            sunScore = 35,
            bodyColor = Color(0xFF558B2F),
            accentColor = Color(0xFF546E7A),
            skillTitle = "Khiên Sắt Siêu Dày",
            skillDesc = "Chậm nhưng cực trâu, dễ áp sát phá hủy hàng phòng thủ nếu thiếu tia laser xuyên phá."
        ),
        ZombieDef(
            id = "airship_boss",
            name = "Boss Khí Cầu Cơ Khí",
            isFlying = true,
            isBoss = true,
            baseHp = 680f,
            baseSpeed = 0.28f,
            baseDps = 55f,
            sunScore = 100,
            bodyColor = Color(0xFF66BB6A),
            accentColor = Color(0xFFE63946),
            skillTitle = "Siêu Pháo Đài Trên Không",
            skillDesc = "Trùm khổng lồ mang giáp đỏ trên trời, đòi hỏi hỏa lực laser & phòng không phối hợp!"
        ),
    )

    val yardUpgrades = listOf(
        YardUpgradeDef(
            id = "yard_turret",
            name = "Bệ Pháo Laser Cuối Làn",
            accentColor = Color(0xFF00B4D8),
            desc = "Trang bị xe/bệ pháo bảo vệ cuối mỗi hàng tự động phóng tia laser quét sạch cả đất lẫn bay khi zombie chạm vạch!",
            statLabel = "Số bệ & Sức công phá",
        ),
        YardUpgradeDef(
            id = "yard_solar",
            name = "Đèn Sạc Mặt Trời Sân",
            accentColor = Color(0xFFFFB703),
            desc = "Tự động tăng tốc độ rơi mặt trời từ bầu trời và cộng thêm năng lượng mặt trời khởi đầu trận đấu.",
            statLabel = "+Mặt trời & Tốc độ rơi",
        ),
        YardUpgradeDef(
            id = "yard_fence",
            name = "Hàng Rào Năng Lượng",
            accentColor = Color(0xFF2EA44F),
            desc = "Tạo vạch điện bảo vệ trước ngôi nhà làm chậm và đốt cháy nhẹ zombie tiến vào khu vực nguy hiểm.",
            statLabel = "Độ bền & Sát thương rào",
        ),
        YardUpgradeDef(
            id = "yard_frost_grid",
            name = "Lưới Điện Hàn Băng",
            accentColor = Color(0xFF72EFDD),
            desc = "Tỏa hơi lạnh từ mặt sân làm giảm tốc độ di chuyển toàn bộ zombie đất và bay.",
            statLabel = "Hiệu ứng làm chậm",
        ),
        YardUpgradeDef(
            id = "yard_magnet",
            name = "Nam Châm Hút Nắng",
            accentColor = Color(0xFFFF4D8D),
            desc = "Tự động hút nhanh các quả cầu mặt trời rơi trên sân về kho năng lượng để bạn tập trung bắn laser.",
            statLabel = "Tốc độ tự thu thập",
        ),
    )

    val maps = listOf(
        MapDef(
            id = "meadow",
            name = "Thảo Nguyên Nắng",
            subtitle = "Bãi cỏ tươi xanh, làn gió êm dịu — khởi đầu hành trình Terra Clash.",
            bgResId = R.drawable.img_map_meadow,
            skyTop = Color(0xFF4CC9F0),
            skyBottom = Color(0xFFBDE0FE),
            tileLight = Color(0xFF7ED957),
            tileDark = Color(0xFF63BE42),
            borderColor = Color(0xFF3E8E2C),
            weatherKind = "sunbeams",
            mechanicLabel = "Mặt trời rơi +20%",
            musicBpm = 126,
            musicTag = "Vui tươi đồng quê",
            startingSunBonus = 25,
            flyingRateBonus = 0.85f,
        ),
        MapDef(
            id = "canyon",
            name = "Hẻm Núi Gió",
            subtitle = "Đất đỏ cheo leo, lốc xoáy nuôi dưỡng nhiều phi đội zombie bay!",
            bgResId = R.drawable.img_map_canyon,
            skyTop = Color(0xFF2EC4B6),
            skyBottom = Color(0xFFFFBF69),
            tileLight = Color(0xFFF0B67F),
            tileDark = Color(0xFFE09F67),
            borderColor = Color(0xFF9C5221),
            weatherKind = "wind",
            mechanicLabel = "Cảnh báo: Zombie bay +35%",
            musicBpm = 136,
            musicTag = "Phiêu lưu cao nguyên",
            startingSunBonus = 50,
            flyingRateBonus = 1.35f,
        ),
        MapDef(
            id = "volcano",
            name = "Thành Cổ Dung Nham",
            subtitle = "Hoàng hôn rực lửa, quái thiết giáp và Boss Khí Cầu dồn dập.",
            bgResId = R.drawable.img_map_volcano,
            skyTop = Color(0xFF5A189A),
            skyBottom = Color(0xFFFF7B00),
            tileLight = Color(0xFF6D597A),
            tileDark = Color(0xFF574463),
            borderColor = Color(0xFFFF6D00),
            weatherKind = "embers",
            mechanicLabel = "Tăng tốc độ hồi chiêu cây",
            musicBpm = 148,
            musicTag = "Sôi động rực lửa",
            startingSunBonus = 75,
            flyingRateBonus = 1.25f,
        ),
        MapDef(
            id = "lab",
            name = "Phòng Lab Cơ Khí",
            subtitle = "Đấu trường thử nghiệm ánh sáng xanh nơi mọi chiến thuật đều được kiểm chứng.",
            bgResId = R.drawable.img_hero_menu,
            skyTop = Color(0xFF023E8A),
            skyBottom = Color(0xFF00B4D8),
            tileLight = Color(0xFF4895EF),
            tileDark = Color(0xFF3A7CD5),
            borderColor = Color(0xFF00F5D4),
            weatherKind = "sparks",
            mechanicLabel = "Tự do thiết kế đợt quái",
            musicBpm = 142,
            musicTag = "Electro-Marimba vui nhộn",
            startingSunBonus = 100,
            flyingRateBonus = 1.2f,
        ),
    )

    val stages: List<StageDef> = buildList {
        var stage = 1
        val meadowCounts = listOf(3, 4, 4, 5)
        meadowCounts.forEachIndexed { idx, waves ->
            add(
                StageDef(
                    stageNumber = stage++,
                    mapId = "meadow",
                    title = "Ải ${idx + 1}: Thảo Nguyên",
                    startingSun = 225 + idx * 25,
                    totalWaves = waves,
                    rewardCoins = 180 + idx * 50,
                    rewardGems = 8 + idx * 2,
                    allowedZombies = if (idx == 0) listOf("walker_imp", "balloon_raider")
                    else listOf("walker_imp", "cone_scout", "balloon_raider"),
                    flyingWaveIntensity = 0.30f + idx * 0.08f,
                )
            )
        }
        val canyonCounts = listOf(4, 5, 5, 6)
        canyonCounts.forEachIndexed { idx, waves ->
            add(
                StageDef(
                    stageNumber = stage++,
                    mapId = "canyon",
                    title = "Ải ${idx + 1}: Hẻm Núi",
                    startingSun = 275 + idx * 25,
                    totalWaves = waves,
                    rewardCoins = 280 + idx * 60,
                    rewardGems = 12 + idx * 3,
                    allowedZombies = listOf("walker_imp", "cone_scout", "balloon_raider", "jetpack_baron", "storm_glider"),
                    flyingWaveIntensity = 0.45f + idx * 0.08f,
                )
            )
        }
        val volcanoCounts = listOf(5, 5, 6, 7)
        volcanoCounts.forEachIndexed { idx, waves ->
            add(
                StageDef(
                    stageNumber = stage++,
                    mapId = "volcano",
                    title = "Ải ${idx + 1}: Dung Nham",
                    startingSun = 325 + idx * 25,
                    totalWaves = waves,
                    rewardCoins = 380 + idx * 75,
                    rewardGems = 16 + idx * 4,
                    allowedZombies = if (idx >= 2)
                        listOf("cone_scout", "balloon_raider", "jetpack_baron", "storm_glider", "shield_brute", "airship_boss")
                    else listOf("cone_scout", "balloon_raider", "jetpack_baron", "shield_brute"),
                    flyingWaveIntensity = 0.50f + idx * 0.08f,
                )
            )
        }
    }

    val loginRewards = listOf(
        LoginRewardDef(1, 150, 5, "Ngày 1"),
        LoginRewardDef(2, 220, 8, "Ngày 2"),
        LoginRewardDef(3, 300, 12, "Ngày 3"),
        LoginRewardDef(4, 420, 15, "Ngày 4"),
        LoginRewardDef(5, 550, 20, "Ngày 5"),
        LoginRewardDef(6, 700, 25, "Ngày 6"),
        LoginRewardDef(7, 1000, 45, "Siêu Rương"),
    )

    fun plantById(id: String): PlantDef = plants.firstOrNull { it.id == id } ?: plants.first()
    fun zombieById(id: String): ZombieDef = zombies.firstOrNull { it.id == id } ?: zombies.first()
    fun mapById(id: String): MapDef = maps.firstOrNull { it.id == id } ?: maps.first()
    fun yardById(id: String): YardUpgradeDef = yardUpgrades.firstOrNull { it.id == id } ?: yardUpgrades.first()
    fun stageByNumber(num: Int): StageDef = stages.firstOrNull { it.stageNumber == num } ?: stages.first()
}
