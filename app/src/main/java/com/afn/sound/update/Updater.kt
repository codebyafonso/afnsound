package com.afn.sound.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.afn.sound.R
import com.afn.sound.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Verificação de atualização estilo open source: o app compara a versão da
 * release "latest" no GitHub com a sua e baixa o APK quando sai uma nova.
 */
object Updater {
    const val REPO = "codebyafonso/afnsound"
    const val CHANNEL_ID = "atualizacoes"
    const val NOTIFICATION_ID = 1001
    const val EXTRA_UPDATE = "atualizacao_disponivel"

    data class Update(val versionCode: Int, val versionName: String, val apkUrl: String)

    /** Pergunta ao GitHub se existe release mais nova que [currentCode]. */
    suspend fun check(currentCode: Int): Update? = withContext(Dispatchers.IO) {
        runCatching {
            val json = get("https://api.github.com/repos/$REPO/releases/latest")
            val release = JSONObject(json)
            val assets = release.optJSONArray("assets") ?: return@runCatching null
            var apkUrl: String? = null
            var meta: JSONObject? = null
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                when (asset.optString("name")) {
                    "AfnSound.apk" -> apkUrl = asset.optString("browser_download_url")
                    "latest.json" -> meta = runCatching { JSONObject(get(asset.optString("browser_download_url"))) }.getOrNull()
                }
            }
            val code = meta?.optInt("versionCode") ?: return@runCatching null
            val url = apkUrl ?: return@runCatching null
            if (code > currentCode) Update(code, meta?.optString("versionName").orEmpty(), url) else null
        }.getOrNull()
    }

    /** Baixa o APK da atualização para a pasta de cache do app. */
    suspend fun download(context: Context, url: String): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        val out = File(dir, "AfnSound.apk")
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.setRequestProperty("User-Agent", "AfnSound")
        connection.connectTimeout = 15000
        connection.readTimeout = 30000
        try {
            connection.inputStream.use { input ->
                out.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
            }
        } catch (e: Exception) {
            out.delete()
            throw e
        } finally {
            connection.disconnect()
        }
        out
    }

    /** Intent que abre a instalação do APK baixado (o Android pede a confirmação). */
    fun installIntent(context: Context, apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "com.afn.sound.updates", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Notifica que existe atualização; ao tocar, abre o app com a oferta de instalar. */
    fun notifyUpdate(context: Context, update: Update) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Atualizações", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val intent = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .putExtra(EXTRA_UPDATE, true)
        val pending = PendingIntent.getActivity(
            context, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("AfnSound ${update.versionName} disponível")
            .setContentText("Toque para atualizar o app.")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun get(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.setRequestProperty("User-Agent", "AfnSound")
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        try {
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
