package com.example.melo.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.example.melo.data.EqBandInfo
import com.example.melo.data.EqState
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Wraps Android's system Equalizer, BassBoost, and LoudnessEnhancer.
 * Resamples Melo's 10-point EQ curve (31 Hz .. 16 kHz) onto whatever
 * hardware band count the current device supports (typically 5 bands).
 */
class AudioFx {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0
    private var minBandLevelMb: Short = -1500
    private var maxBandLevelMb: Short = 1500
    private var deviceBands: List<EqBandInfo> = emptyList()

    val isAttached: Boolean
        get() = equalizer != null && attachedSessionId > 0

    fun getDeviceBands(): List<EqBandInfo> = deviceBands

    fun attach(audioSessionId: Int, currentState: EqState): List<EqBandInfo> {
        if (audioSessionId <= 0) return deviceBands
        if (audioSessionId == attachedSessionId && equalizer != null) {
            apply(currentState)
            return deviceBands
        }
        release()
        attachedSessionId = audioSessionId

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val range = eq.bandLevelRange
            minBandLevelMb = range.getOrElse(0) { (-1500).toShort() }
            maxBandLevelMb = range.getOrElse(1) { 1500.toShort() }
            val count = eq.numberOfBands.toInt()
            deviceBands = (0 until count).map { idx ->
                val centerHz = (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(1)
                EqBandInfo(
                    index = idx,
                    centerFreqHz = centerHz,
                    label = formatFreq(centerHz)
                )
            }
            equalizer = eq
        }

        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
        }

        apply(currentState)
        return deviceBands
    }

    fun apply(state: EqState) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = state.enabled
                val bandCount = eq.numberOfBands.toInt()
                for (i in 0 until bandCount) {
                    val centerHz = (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(1)
                    val targetDb = resampleTenBandToFreq(state.tenBandDb, centerHz)
                    val targetMb = (targetDb * 100f)
                        .roundToInt()
                        .coerceIn(minBandLevelMb.toInt(), maxBandLevelMb.toInt())
                        .toShort()
                    eq.setBandLevel(i.toShort(), targetMb)
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = state.enabled && state.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = state.enabled && state.loudnessGainMb > 0
                le.setTargetGain(state.loudnessGainMb.coerceIn(0, 1500))
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        attachedSessionId = 0
        deviceBands = emptyList()
    }

    companion object {
        val TEN_BAND_FREQS_HZ: List<Int> = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
        val TEN_BAND_LABELS: List<String> = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

        fun resampleTenBandToFreq(tenBandDb: List<Float>, targetHz: Int): Float {
            if (tenBandDb.size != 10) return 0f
            val hz = targetHz.coerceIn(TEN_BAND_FREQS_HZ.first(), TEN_BAND_FREQS_HZ.last()).toDouble()
            val logTarget = ln(hz)
            for (i in 0 until TEN_BAND_FREQS_HZ.lastIndex) {
                val f0 = TEN_BAND_FREQS_HZ[i].toDouble()
                val f1 = TEN_BAND_FREQS_HZ[i + 1].toDouble()
                if (hz <= f1) {
                    val log0 = ln(f0)
                    val log1 = ln(f1)
                    val t = ((logTarget - log0) / (log1 - log0)).toFloat().coerceIn(0f, 1f)
                    return tenBandDb[i] * (1f - t) + tenBandDb[i + 1] * t
                }
            }
            return tenBandDb.last()
        }

        private fun formatFreq(hz: Int): String = if (hz >= 1000) {
            val k = hz / 1000.0
            if (k % 1.0 == 0.0) "${k.toInt()}k" else "%.1fk".format(k)
        } else {
            "${hz}"
        }
    }
}
