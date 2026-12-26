package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    PLANT,
    SUN_COLLECT,
    LASER_FIRE,
    VOLT_SHOT,
    FLAK_BOOM,
    PLASMA_BOOM,
    CHRONO_ZAP,
    ZOMBIE_POP,
    WING_WHOOSH,
    TURRET_SWEEP,
    UPGRADE_OK,
    WAVE_HORN,
    MISSION_CLAIM,
    VICTORY,
    DEFEAT,
    UI_TAP,
}

class AdaptiveAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.65f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var currentMapId: String = "meadow"
    @Volatile var intenseMode: Boolean = false

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    fun startMusic(mapId: String = currentMapId) {
        currentMapId = mapId
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }
            musicTrack = track
            try {
                track.play()
                var step = 0
                while (isActive && musicEnabled) {
                    val map = currentMapId
                    val bpm = when (map) {
                        "canyon" -> if (intenseMode) 152 else 136
                        "volcano" -> if (intenseMode) 164 else 146
                        "lab" -> if (intenseMode) 158 else 142
                        else -> if (intenseMode) 144 else 126
                    }
                    val stepSamples = ((sampleRate * 60.0) / (bpm * 2.0)).toInt().coerceAtLeast(1024)
                    val buffer = ShortArray(stepSamples)
                    renderMusicStep(map, step, intenseMode, buffer)
                    track.write(buffer, 0, buffer.size)
                    step = (step + 1) % 32
                }
            } catch (_: Exception) {
                // Ignore audio hardware interruption cleanly
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) { }
                if (musicTrack === track) musicTrack = null
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Exception) { }
        musicTrack = null
    }

    fun updateSettings(
        musicOn: Boolean,
        sfxOn: Boolean,
        musicVol: Float,
        sfxVol: Float,
    ) {
        val wasMusicOn = musicEnabled
        musicEnabled = musicOn
        sfxEnabled = sfxOn
        musicVolume = musicVol.coerceIn(0f, 1f)
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        if (!musicOn) {
            stopMusic()
        } else if (!wasMusicOn) {
            startMusic(currentMapId)
        }
    }

    fun setMapTheme(mapId: String, intense: Boolean = false) {
        currentMapId = mapId
        intenseMode = intense
        if (musicEnabled && musicJob?.isActive != true) {
            startMusic(mapId)
        }
    }

    private fun renderMusicStep(mapId: String, step: Int, intense: Boolean, out: ShortArray) {
        val vol = musicVolume * 0.24f
        if (vol <= 0.002f) {
            out.fill(0)
            return
        }

        // Joyful pentatonic/major scales distinct per map (MIDI note numbers)
        val melody = when (mapId) {
            "canyon" -> intArrayOf(
                62, 0, 66, 69, 74, 0, 71, 69, 67, 0, 69, 71, 74, 0, 69, 0,
                64, 0, 67, 71, 76, 0, 74, 71, 69, 71, 74, 0, 78, 0, 74, 0
            )
            "volcano" -> intArrayOf(
                60, 60, 63, 67, 70, 0, 67, 65, 63, 0, 67, 70, 72, 0, 70, 67,
                60, 63, 67, 72, 75, 0, 72, 70, 67, 65, 63, 67, 70, 0, 72, 0
            )
            "lab" -> intArrayOf(
                64, 67, 71, 76, 0, 74, 71, 67, 69, 72, 76, 79, 0, 76, 72, 69,
                67, 71, 74, 79, 0, 76, 74, 71, 72, 76, 79, 83, 0, 79, 76, 72
            )
            else -> intArrayOf( // Sunny Meadow bouncy cartoon motif
                60, 0, 64, 67, 72, 0, 69, 67, 65, 0, 69, 72, 67, 0, 64, 0,
                62, 0, 67, 71, 74, 0, 72, 69, 67, 0, 64, 62, 60, 0, 67, 0
            )
        }
        val bass = when (mapId) {
            "canyon" -> intArrayOf(38, 0, 45, 0, 43, 0, 45, 0, 40, 0, 47, 0, 45, 0, 43, 0)
            "volcano" -> intArrayOf(36, 36, 43, 0, 41, 41, 43, 0, 39, 39, 46, 0, 43, 0, 41, 43)
            "lab" -> intArrayOf(40, 0, 47, 52, 45, 0, 52, 45, 43, 0, 50, 55, 48, 0, 55, 48)
            else -> intArrayOf(48, 0, 43, 0, 41, 0, 43, 0, 45, 0, 43, 0, 48, 0, 43, 0)
        }

        val melNote = melody[step % melody.size]
        val bassNote = bass[(step / 2) % bass.size]
        val melFreq = if (melNote > 0) midiToHz(melNote) else 0.0
        val bassFreq = if (bassNote > 0) midiToHz(bassNote) else 0.0
        val harmonyFreq = if (melNote > 0 && intense) midiToHz(melNote + 7) else 0.0

        val isKick = step % 4 == 0 || (intense && step % 8 == 6)
        val isHat = (step % 2 == 1) || intense

        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            val envMel = exp(-t * (if (mapId == "lab") 12.0 else 7.5))
            val envBass = exp(-t * 6.0)
            var sample = 0.0

            if (melFreq > 0.0) {
                val mainWave = when (mapId) {
                    "lab" -> sin(2 * PI * melFreq * t) + 0.35 * sin(2 * PI * melFreq * 2 * t)
                    "volcano" -> (sin(2 * PI * melFreq * t) * 0.7 + (if (sin(2 * PI * melFreq * t) > 0) 0.3 else -0.3))
                    "canyon" -> sin(2 * PI * melFreq * t) + 0.25 * sin(2 * PI * melFreq * 3 * t)
                    else -> sin(2 * PI * melFreq * t) + 0.2 * sin(2 * PI * melFreq * 2 * t)
                }
                sample += mainWave * envMel * 0.55
            }
            if (harmonyFreq > 0.0) {
                sample += sin(2 * PI * harmonyFreq * t) * envMel * 0.18
            }
            if (bassFreq > 0.0) {
                sample += sin(2 * PI * bassFreq * t) * envBass * 0.42
            }
            if (isKick) {
                val kickEnv = exp(-t * 28.0)
                val kickHz = 125.0 * exp(-t * 18.0) + 46.0
                sample += sin(2 * PI * kickHz * t) * kickEnv * 0.48
            }
            if (isHat) {
                val hatEnv = exp(-t * 55.0)
                sample += (Random.nextDouble() * 2.0 - 1.0) * hatEnv * 0.09
            }

            val finalVal = (sample * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = finalVal.toShort()
        }
    }

    fun playSfx(type: SfxType) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        scope.launch {
            val durSec = when (type) {
                SfxType.VICTORY -> 0.65
                SfxType.DEFEAT -> 0.55
                SfxType.WAVE_HORN -> 0.52
                SfxType.UPGRADE_OK, SfxType.MISSION_CLAIM -> 0.36
                SfxType.TURRET_SWEEP -> 0.34
                SfxType.PLASMA_BOOM, SfxType.FLAK_BOOM -> 0.22
                SfxType.LASER_FIRE, SfxType.CHRONO_ZAP -> 0.18
                SfxType.SUN_COLLECT -> 0.19
                else -> 0.12
            }
            val len = (sampleRate * durSec).toInt()
            val buf = ShortArray(len)
            val vol = sfxVolume * 0.36f
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val norm = i.toDouble() / len
                val s = when (type) {
                    SfxType.LASER_FIRE -> {
                        val f = 1480.0 - 1080.0 * norm
                        (sin(2 * PI * f * t) * 0.75 + sin(2 * PI * f * 2 * t) * 0.25) * exp(-t * 14.0)
                    }
                    SfxType.CHRONO_ZAP -> {
                        val f = 880.0 + 360.0 * sin(2 * PI * 22.0 * t)
                        sin(2 * PI * f * t) * (1.0 - norm)
                    }
                    SfxType.VOLT_SHOT -> {
                        val f = 920.0 - 460.0 * norm
                        (if (sin(2 * PI * f * t) > 0) 0.6 else -0.6) * exp(-t * 22.0)
                    }
                    SfxType.FLAK_BOOM, SfxType.PLASMA_BOOM -> {
                        val f = 220.0 * exp(-t * 14.0) + 55.0
                        val noise = (Random.nextDouble() * 2 - 1) * exp(-t * 18.0) * 0.55
                        (sin(2 * PI * f * t) * exp(-t * 10.0) * 0.65) + noise
                    }
                    SfxType.SUN_COLLECT -> {
                        val f = if (norm < 0.45) 784.0 else 1046.5
                        sin(2 * PI * f * t) * exp(-t * 9.0)
                    }
                    SfxType.PLANT -> {
                        val f = 260.0 + 280.0 * norm
                        sin(2 * PI * f * t) * exp(-t * 18.0)
                    }
                    SfxType.ZOMBIE_POP -> {
                        val f = 310.0 + 220.0 * norm
                        sin(2 * PI * f * t) * exp(-t * 20.0) + (Random.nextDouble() * 2 - 1) * exp(-t * 32.0) * 0.3
                    }
                    SfxType.WING_WHOOSH -> (Random.nextDouble() * 2 - 1) * sin(PI * norm) * 0.38
                    SfxType.TURRET_SWEEP -> {
                        val f = 520.0 + 980.0 * norm
                        sin(2 * PI * f * t) * (1.0 - norm * 0.6)
                    }
                    SfxType.WAVE_HORN -> {
                        val f = 196.0 + 65.0 * norm.coerceAtMost(0.4)
                        (sin(2 * PI * f * t) + 0.4 * sin(2 * PI * f * 2 * t)) * sin(PI * norm)
                    }
                    SfxType.UPGRADE_OK, SfxType.MISSION_CLAIM -> {
                        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
                        val idx = (norm * notes.size).toInt().coerceIn(0, notes.lastIndex)
                        sin(2 * PI * notes[idx] * t) * (1.0 - (norm * 4 - idx) * 0.35)
                    }
                    SfxType.VICTORY -> {
                        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5)
                        val idx = (norm * notes.size).toInt().coerceIn(0, notes.lastIndex)
                        (sin(2 * PI * notes[idx] * t) + 0.25 * sin(2 * PI * notes[idx] * 2 * t)) * (1.0 - norm * 0.35)
                    }
                    SfxType.DEFEAT -> {
                        val f = 310.0 - 150.0 * norm
                        sin(2 * PI * f * t) * (1.0 - norm * 0.5)
                    }
                    SfxType.UI_TAP -> sin(2 * PI * 680.0 * t) * exp(-t * 42.0) * 0.6
                }
                buf[i] = (s * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buf.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buf, 0, buf.size)
                track.play()
                Thread.sleep((durSec * 1000).toLong() + 40L)
                track.stop()
                track.release()
            } catch (_: Exception) { }
        }
    }

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)
}
