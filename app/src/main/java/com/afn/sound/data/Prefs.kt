package com.afn.sound.data

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Ajustes do app. As telas leem e alteram os campos e chamam [save] para gravar. */
object Prefs {
    private lateinit var sp: SharedPreferences

    // Downloads
    var format by mutableStateOf("m4a")
    var economy by mutableStateOf(false)
    var wifiOnly by mutableStateOf(false)

    // Áudio
    var eqEnabled by mutableStateOf(false)
    var eqPreset by mutableStateOf("Plano")
    /** Nível de cada banda do equalizador, em milibéis. */
    var eqLevels by mutableStateOf(listOf<Int>())
    /** Reforço de graves, de 0 a 1000. */
    var bass by mutableIntStateOf(0)
    var boostEnabled by mutableStateOf(false)
    /** Reforço de volume, de 0 a 100. */
    var boostPct by mutableIntStateOf(0)
    /** Segundos de volume subindo no começo e descendo no fim de cada faixa; 0 desliga. */
    var fadeSec by mutableIntStateOf(0)
    /** Expansão estéreo (virtualizador) para dar "largo" no som. */
    var wideEnabled by mutableStateOf(false)
    /** Limitador que segura o sinal antes de estourar quando o volume é reforçado. */
    var limiterEnabled by mutableStateOf(true)

    fun init(context: Context) {
        sp = context.getSharedPreferences("afnsound_settings", Context.MODE_PRIVATE)
        format = sp.getString("format", "m4a") ?: "m4a"
        economy = sp.getBoolean("economy", false)
        wifiOnly = sp.getBoolean("wifi_only", false)
        eqEnabled = sp.getBoolean("eq_enabled", false)
        eqPreset = sp.getString("eq_preset", "Plano") ?: "Plano"
        eqLevels = (sp.getString("eq_levels", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }
        bass = sp.getInt("bass", 0)
        boostEnabled = sp.getBoolean("boost_enabled", false)
        boostPct = sp.getInt("boost_pct", 0)
        fadeSec = sp.getInt("fade_sec", 0)
        wideEnabled = sp.getBoolean("wide_enabled", false)
        limiterEnabled = sp.getBoolean("limiter_enabled", true)
    }

    fun save() {
        sp.edit()
            .putString("format", format)
            .putBoolean("economy", economy)
            .putBoolean("wifi_only", wifiOnly)
            .putBoolean("eq_enabled", eqEnabled)
            .putString("eq_preset", eqPreset)
            .putString("eq_levels", eqLevels.joinToString(","))
            .putInt("bass", bass)
            .putBoolean("boost_enabled", boostEnabled)
            .putInt("boost_pct", boostPct)
            .putInt("fade_sec", fadeSec)
            .putBoolean("wide_enabled", wideEnabled)
            .putBoolean("limiter_enabled", limiterEnabled)
            .apply()
    }

    fun isOnWifi(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
