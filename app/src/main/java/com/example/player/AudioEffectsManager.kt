package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Log

class AudioEffectsManager {
    private val TAG = "AudioEffectsManager"

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId

        try {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                    enabled = true
                }
            }
            Log.i(TAG, "Audio effects attached to session $audioSessionId")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize audio effects: ${e.message}")
        }
    }

    fun applyPreset(presetName: String) {
        val eq = equalizer ?: return
        val bb = bassBoost
        try {
            when (presetName) {
                "Bass Boost + Clear Vocals" -> {
                    bb?.setStrength(800.toShort())
                    setBandGainSafe(eq, 0, 400) // Bass
                    setBandGainSafe(eq, 1, 200)
                    setBandGainSafe(eq, 2, 0)
                    setBandGainSafe(eq, 3, 300) // Vocals
                    setBandGainSafe(eq, 4, 400) // Treble
                }
                "Acoustic & Melody" -> {
                    bb?.setStrength(400.toShort())
                    setBandGainSafe(eq, 0, 100)
                    setBandGainSafe(eq, 1, 200)
                    setBandGainSafe(eq, 2, 300)
                    setBandGainSafe(eq, 3, 400)
                    setBandGainSafe(eq, 4, 300)
                }
                "Mass Beats & Punch" -> {
                    bb?.setStrength(1000.toShort())
                    setBandGainSafe(eq, 0, 600)
                    setBandGainSafe(eq, 1, 400)
                    setBandGainSafe(eq, 2, -100)
                    setBandGainSafe(eq, 3, 200)
                    setBandGainSafe(eq, 4, 300)
                }
                "Classical & Carnatic" -> {
                    bb?.setStrength(200.toShort())
                    setBandGainSafe(eq, 0, 0)
                    setBandGainSafe(eq, 1, 200)
                    setBandGainSafe(eq, 2, 400)
                    setBandGainSafe(eq, 3, 300)
                    setBandGainSafe(eq, 4, 200)
                }
                "Club / Party Anthems" -> {
                    bb?.setStrength(900.toShort())
                    setBandGainSafe(eq, 0, 500)
                    setBandGainSafe(eq, 1, 300)
                    setBandGainSafe(eq, 2, 0)
                    setBandGainSafe(eq, 3, 300)
                    setBandGainSafe(eq, 4, 500)
                }
                "Flat / Studio Monitor" -> {
                    bb?.setStrength(0.toShort())
                    for (i in 0 until eq.numberOfBands) {
                        setBandGainSafe(eq, i, 0)
                    }
                }
                else -> {
                    bb?.setStrength(500.toShort())
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply preset $presetName: ${e.message}")
        }
    }

    fun setVolumeNormalization(enabled: Boolean) {
        try {
            loudnessEnhancer?.let {
                it.enabled = enabled
                if (enabled) {
                    it.setTargetGain(300) // 3dB normalization boost
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error toggling normalization: ${e.message}")
        }
    }

    private fun setBandGainSafe(eq: Equalizer, band: Int, millibels: Short) {
        if (band < eq.numberOfBands) {
            val range = eq.bandLevelRange
            val clamped = millibels.coerceIn(range[0], range[1])
            eq.setBandLevel(band.toShort(), clamped)
        }
    }

    private fun setBandGainSafe(eq: Equalizer, band: Int, millibels: Int) {
        setBandGainSafe(eq, band, millibels.toShort())
    }

    fun release() {
        try {
            equalizer?.release()
            bassBoost?.release()
            loudnessEnhancer?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing audio effects: ${e.message}")
        } finally {
            equalizer = null
            bassBoost = null
            loudnessEnhancer = null
            currentSessionId = 0
        }
    }
}
