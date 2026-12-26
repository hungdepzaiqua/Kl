package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TerraRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream

private const val TAG = "TerraAiViewModel"

sealed interface SkinGenUiState {
    data object Idle : SkinGenUiState
    data class Loading(val sizeLabel: String) : SkinGenUiState
    data class Success(val bitmap: Bitmap, val fileName: String, val sizeLabel: String, val entityId: String, val prompt: String) : SkinGenUiState
    data class Error(val message: String) : SkinGenUiState
}

sealed interface StrategyUiState {
    data object Idle : StrategyUiState
    data object Loading : StrategyUiState
    data class Streaming(val text: String) : StrategyUiState
    data class Success(val text: String) : StrategyUiState
    data class Error(val message: String) : StrategyUiState
}

sealed interface MusicAiUiState {
    data object Idle : MusicAiUiState
    data object Loading : MusicAiUiState
    data class Success(val message: String) : MusicAiUiState
    data class Error(val message: String) : MusicAiUiState
}

class TerraAiViewModel(
    private val appContext: Context,
    private val repository: TerraRepository,
) : ViewModel() {

    private val _skinState = MutableStateFlow<SkinGenUiState>(SkinGenUiState.Idle)
    val skinState: StateFlow<SkinGenUiState> = _skinState.asStateFlow()

    private val _strategyState = MutableStateFlow<StrategyUiState>(StrategyUiState.Idle)
    val strategyState: StateFlow<StrategyUiState> = _strategyState.asStateFlow()

    private val _musicAiState = MutableStateFlow<MusicAiUiState>(MusicAiUiState.Idle)
    val musicAiState: StateFlow<MusicAiUiState> = _musicAiState.asStateFlow()

    // Deep-thinking Strategy Advisor model: gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens!
    private val strategyModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            }
        )
    }

    private fun buildImageModel(sizeLabel: String): GenerativeModel {
        val imageSize = when (sizeLabel) {
            "2K" -> ImageSize.SIZE_2K
            "4K" -> ImageSize.SIZE_4K
            else -> ImageSize.SIZE_1K
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.SQUARE_1x1)
                .setImageSize(imageSize)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-3",
            generationConfig = config,
        )
    }

    fun generateSkin(
        entityId: String,
        entityCategory: String,
        entityName: String,
        userPrompt: String,
        sizeLabel: String, // "1K", "2K", or "4K"
    ) {
        viewModelScope.launch {
            _skinState.value = SkinGenUiState.Loading(sizeLabel)
            try {
                val model = buildImageModel(sizeLabel)
                val fullPrompt = "Classic 2D hand-drawn cartoon game character skin card art for '$entityName' in Terra Clash: $userPrompt. Bold crisp dark comic ink outlines, vibrant glossy colors, playful expressive eyes, centered hero framing, solid soft warm sky backdrop, no text, no watermark."
                val bitmap = withTimeout(90_000L) {
                    val response = model.generateContent(fullPrompt)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }
                if (bitmap != null) {
                    val fileName = "skin_${entityId}_${sizeLabel}_${System.currentTimeMillis()}.png"
                    withContext(Dispatchers.IO) {
                        val dir = File(appContext.filesDir, "ai_skins").apply { mkdirs() }
                        FileOutputStream(File(dir, fileName)).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                        }
                    }
                    repository.saveAiCreation(
                        creationType = "skin",
                        title = "Skin $entityName ($sizeLabel)",
                        prompt = userPrompt,
                        imageSize = sizeLabel,
                        targetEntityId = entityId,
                        localImagePath = fileName,
                    )
                    repository.equipCustomSkin(entityCategory, entityId, fileName, userPrompt, 1)
                    _skinState.value = SkinGenUiState.Success(bitmap, fileName, sizeLabel, entityId, userPrompt)
                } else {
                    _skinState.value = SkinGenUiState.Error("Mô hình không trả về hình ảnh nào. Hãy thử mô tả khác.")
                }
            } catch (e: TimeoutCancellationException) {
                _skinState.value = SkinGenUiState.Error("Tạo ảnh $sizeLabel quá thời gian (90s). Vui lòng thử lại hoặc chọn 1K.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image quota exceeded", e)
                _skinState.value = SkinGenUiState.Error("Đã hết hạn mức tạo ảnh hoặc dự án chưa bật gói Blaze.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Skin generation failed", e)
                _skinState.value = SkinGenUiState.Error(e.localizedMessage ?: "Không thể tạo ảnh skin lúc này.")
            }
        }
    }

    fun loadLocalSkin(fileName: String?): Bitmap? {
        if (fileName.isNullOrBlank()) return null
        return try {
            val file = File(File(appContext.filesDir, "ai_skins"), fileName)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } catch (_: Exception) {
            null
        }
    }

    fun askStrategyAdvisor(
        mapName: String,
        mechanicDesc: String,
        plantSummary: String,
        yardSummary: String,
        waveSummary: String,
        userQuestion: String,
    ) {
        viewModelScope.launch {
            _strategyState.value = StrategyUiState.Loading
            try {
                val prompt = """
                    Bạn là Cố Vấn Chiến Thuật bậc thầy của game thủ thành hoạt hình 2D Terra Clash (có zombie mặt đất + zombie biết bay + cây bắn tia laser xuyên hàng + phòng không + 5 nâng cấp sân đấu).
                    Hãy suy luận sâu và trả lời bằng tiếng Việt rõ ràng, hào hứng, chia mục gọn gàng:
                    1. Phân tích điểm yếu/mạnh của bản đồ & đợt quái
                    2. Sơ đồ bố trí cây đề xuất theo từng làn (0–4) và thời điểm đặt cây
                    3. Thứ tự nâng cấp Cây / Sân Đấu tối ưu để tiết kiệm vàng & đá quý
                    4. Mẹo xử lý zombie biết bay & đợt cuối.

                    Dữ liệu hiện tại:
                    - Bản đồ: $mapName ($mechanicDesc)
                    - Cấp cây hiện có: $plantSummary
                    - Cấp nâng cấp sân: $yardSummary
                    - Kịch bản đợt quái: $waveSummary
                    - Câu hỏi người chơi: $userQuestion
                """.trimIndent()

                val buffer = StringBuilder()
                withTimeout(90_000L) {
                    strategyModel.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _strategyState.value = StrategyUiState.Streaming(buffer.toString())
                        }
                    }
                }
                val finalText = buffer.toString().trim()
                if (finalText.isNotEmpty()) {
                    _strategyState.value = StrategyUiState.Success(finalText)
                    repository.saveAiCreation(
                        creationType = "strategy",
                        title = "Chiến thuật $mapName",
                        prompt = userQuestion.ifBlank { "Tối ưu đội hình $mapName" },
                        responseText = finalText,
                        mapId = mapName,
                    )
                } else {
                    _strategyState.value = StrategyUiState.Error("Cố vấn AI không trả về nội dung.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Strategy advisor timeout", e)
                _strategyState.value = StrategyUiState.Error("Cố vấn AI suy luận quá lâu (90s). Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Strategy advisor failed", e)
                _strategyState.value = StrategyUiState.Error(e.localizedMessage ?: "Lỗi kết nối Cố Vấn AI (gemini-4-carbon cần gói Blaze).")
            }
        }
    }

    fun requestAiMusicTrack(mapId: String, mapName: String, moodPrompt: String) {
        viewModelScope.launch {
            _musicAiState.value = MusicAiUiState.Loading
            try {
                // Attempt calling Firebase AI Logic lyria-4 transparently; report real backend status if unavailable.
                val musicModel = Firebase.ai.generativeModel(modelName = "lyria-4")
                val response = withTimeout(45_000L) {
                    musicModel.generateContent("Upbeat joyful 2D cartoon tower defense game soundtrack for '$mapName': $moodPrompt")
                }
                val note = response.text
                repository.saveAiCreation(
                    creationType = "music",
                    title = "Nhạc nền $mapName",
                    prompt = moodPrompt,
                    mapId = mapId,
                    responseText = note ?: "Đã gửi yêu cầu tới lyria-4.",
                )
                _musicAiState.value = MusicAiUiState.Success(
                    if (!note.isNullOrBlank()) note else "Đã nhận phản hồi từ mô hình âm nhạc cho $mapName!"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "lyria-4 not available on current Firebase AI Logic backend", e)
                repository.saveAiCreation(
                    creationType = "music",
                    title = "Bản phối $mapName",
                    prompt = moodPrompt,
                    mapId = mapId,
                )
                _musicAiState.value = MusicAiUiState.Error(
                    "Mô hình lyria-4 hiện chưa khả dụng trên máy chủ Firebase AI Logic Android (${e.localizedMessage ?: "không hỗ trợ"}). Đang dùng bộ tổng hợp nhạc nền vui tươi tích hợp sẵn cho $mapName — hãy bấm Nghe Thử bên dưới!"
                )
            }
        }
    }

    fun clearMusicAiStatus() {
        _musicAiState.value = MusicAiUiState.Idle
    }
}
