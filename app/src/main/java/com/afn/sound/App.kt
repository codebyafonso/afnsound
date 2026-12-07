package com.afn.sound

import android.app.Application
import android.util.Log
import androidx.room.Room
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.afn.sound.data.AppDb
import com.afn.sound.data.MIGRATION_1_2
import com.afn.sound.data.Prefs
import com.afn.sound.download.Downloader
import com.afn.sound.update.UpdateWorker
import com.afn.sound.update.Updater
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var db: AppDb
        private set
    lateinit var downloads: Downloader
        private set

    /** null enquanto o extrator carrega, depois true (pronto) ou false (falhou). */
    val extractorReady = MutableStateFlow<Boolean?>(null)

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        db = Room.databaseBuilder(this, AppDb::class.java, "afnsound.db")
            .addMigrations(MIGRATION_1_2)
            .build()
        downloads = Downloader(this)
        scheduleUpdateCheck()
        scope.launch {
            Updater.check(BuildConfig.VERSION_CODE)?.let { Updater.notifyUpdate(this@App, it) }
        }

        scope.launch(Dispatchers.IO) {
            val started = try {
                YoutubeDL.getInstance().init(this@App)
                FFmpeg.getInstance().init(this@App)
                true
            } catch (e: Exception) {
                Log.e("AfnSound", "Falha ao iniciar o extrator", e)
                false
            }
            if (!started) {
                extractorReady.value = false
                return@launch
            }
            // A versão embutida na biblioteca é antiga e o YouTube a recusa. Na primeira
            // abertura a atualização vem antes de liberar os downloads; depois disso,
            // roda em segundo plano no máximo uma vez por dia.
            val prefs = getSharedPreferences("afnsound", MODE_PRIVATE)
            val last = prefs.getLong(KEY_EXTRACTOR_UPDATE, 0L)
            if (last == 0L) {
                updateExtractor()
                extractorReady.value = true
            } else {
                extractorReady.value = true
                if (System.currentTimeMillis() - last > DAY_MS) updateExtractor()
            }
        }
    }

    /** Baixa a versão mais recente do extrator. Devolve true se trocou de versão e null se falhou. */
    fun updateExtractor(): Boolean? = try {
        val status = YoutubeDL.getInstance().updateYoutubeDL(this, YoutubeDL.UpdateChannel.STABLE)
        getSharedPreferences("afnsound", MODE_PRIVATE).edit()
            .putLong(KEY_EXTRACTOR_UPDATE, System.currentTimeMillis())
            .apply()
        status == YoutubeDL.UpdateStatus.DONE
    } catch (e: Exception) {
        Log.w("AfnSound", "Não foi possível atualizar o extrator", e)
        null
    }

    /** Agenda a conferência de atualização a cada 12 horas, mesmo com o app fechado. */
    private fun scheduleUpdateCheck() {
        val request = PeriodicWorkRequestBuilder<UpdateWorker>(12, java.util.concurrent.TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "checar-atualizacao",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    private companion object {
        const val KEY_EXTRACTOR_UPDATE = "extractor_update_at"
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}
