package com.afn.sound.player

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.afn.sound.data.Prefs

/**
 * Equalizador, reforço de graves e reforço de volume do Android, presos à sessão
 * de áudio do player. O número de bandas e as frequências vêm do aparelho.
 */
object AudioFx {
    /** Rótulo de cada banda ("60 Hz", "3,6 kHz"), na ordem do aparelho. */
    var bands by mutableStateOf<List<String>>(emptyList())
        private set
    var available by mutableStateOf(false)
        private set
    var minLevel = -1500
        private set
    var maxLevel = 1500
        private set

    /** Ganho máximo do reforço de volume, em milibéis (+12 dB em 100%). */
    private const val BOOST_MB_PER_PERCENT = 12

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudness: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null
    private var limiter: DynamicsProcessing? = null

    /** Curvas em dB para cinco pontos, do grave ao agudo; são esticadas para as bandas do aparelho. */
    private val curves = linkedMapOf(
        "Plano" to listOf(0f, 0f, 0f, 0f, 0f),
        "Graves" to listOf(6f, 4f, 0f, 0f, 0f),
        "Voz" to listOf(-2f, 0f, 4f, 3f, 0f),
        "Paredão" to listOf(7f, 4f, -1f, 3f, 6f),
        // Para som alto em caixa/paredão: graves fundos, médios abertos e agudos na frente.
        "Paredão+" to listOf(9f, 5f, -2f, 4f, 8f),
    )
    val presets: List<String> = curves.keys.toList()

    fun attach(sessionId: Int) {
        release()
        try {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            val count = eq.numberOfBands.toInt()
            minLevel = eq.bandLevelRange[0].toInt()
            maxLevel = eq.bandLevelRange[1].toInt()
            bands = (0 until count).map { label(eq.getCenterFreq(it.toShort())) }
            if (Prefs.eqLevels.size != count) {
                Prefs.eqLevels = presetLevels(Prefs.eqPreset, count)
                Prefs.save()
            }
            bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
            loudness = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
            limiter = createLimiter(sessionId)
            available = true
            apply()
        } catch (e: Exception) {
            Log.w("AfnSound", "Efeitos de áudio indisponíveis", e)
            available = false
        }
    }

    /** Limitador (DynamicsProcessing) que segura o pico antes do alto-falante estourar. */
    private fun createLimiter(sessionId: Int): DynamicsProcessing? = runCatching {
        val limiter = DynamicsProcessing.Limiter(true, true, 0, 25f, 200f, 12f, -1.5f, 0f)
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_TIME_RESOLUTION,
            1, // o limitador atua por canal; 1 cobre o uso do app
            false, 0, // pre-EQ
            false, 0, // post-EQ
            false, 0, // MBC
            false, // dinâmica
        ).setLimiterAllChannelsTo(limiter).build()
        DynamicsProcessing(0, sessionId, config)
    }.getOrNull()

    /** Aplica nos efeitos o que está em [Prefs]. */
    fun apply() {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = Prefs.eqEnabled
                Prefs.eqLevels.forEachIndexed { index, level ->
                    eq.setBandLevel(index.toShort(), level.coerceIn(minLevel, maxLevel).toShort())
                }
            }
            bassBoost?.let { bass ->
                if (bass.strengthSupported) bass.setStrength(Prefs.bass.coerceIn(0, 1000).toShort())
                bass.enabled = Prefs.eqEnabled && Prefs.bass > 0
            }
            loudness?.let { boost ->
                val active = Prefs.boostEnabled && Prefs.boostPct > 0
                boost.setTargetGain(if (active) Prefs.boostPct.coerceIn(0, 100) * BOOST_MB_PER_PERCENT else 0)
                boost.enabled = active
            }
            virtualizer?.let { wide ->
                if (wide.strengthSupported) wide.setStrength(700.toShort())
                wide.enabled = Prefs.eqEnabled && Prefs.wideEnabled
            }
            // O limitador do DynamicsProcessing é ligado pela API clássica:
            runCatching {
                val dp = limiter ?: return@runCatching
                dp.enabled = Prefs.limiterEnabled && Prefs.boostEnabled && Prefs.boostPct > 0
            }
        }.onFailure { Log.w("AfnSound", "Falha ao aplicar efeitos de áudio", it) }
    }

    /**
     * Preparações completas por predefinição: além da curva do equalizador,
     * [Paredão+] sobe graves, liga o reforço de volume e a expansão estéreo.
     */
    fun applyPresetExtras(name: String) {
        if (name != "Paredão+") return
        Prefs.bass = 700
        Prefs.boostEnabled = true
        if (Prefs.boostPct == 0) Prefs.boostPct = 30
        Prefs.wideEnabled = true
        Prefs.eqEnabled = true
        Prefs.limiterEnabled = true
        Prefs.save()
        apply()
    }

    fun presetLevels(name: String, count: Int): List<Int> {
        val curve = curves[name] ?: return List(count) { 0 }
        return List(count) { index ->
            val t = if (count <= 1) 0f else index.toFloat() / (count - 1) * (curve.size - 1)
            val low = t.toInt().coerceAtMost(curve.size - 2)
            val db = curve[low] + (curve[low + 1] - curve[low]) * (t - low)
            (db * 100).toInt().coerceIn(minLevel, maxLevel)
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudness?.release() }
        runCatching { virtualizer?.release() }
        runCatching { limiter?.release() }
        equalizer = null
        bassBoost = null
        loudness = null
        virtualizer = null
        limiter = null
        available = false
    }

    private fun label(milliHertz: Int): String {
        val hz = milliHertz / 1000
        return if (hz >= 1000) {
            val khz = hz / 1000f
            (if (khz % 1f == 0f) "%.0f".format(khz) else "%.1f".format(khz)).replace('.', ',') + " kHz"
        } else {
            "$hz Hz"
        }
    }
}
