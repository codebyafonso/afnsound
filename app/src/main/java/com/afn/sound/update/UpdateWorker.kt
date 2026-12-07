package com.afn.sound.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.afn.sound.BuildConfig

/** Confere periodicamente (mesmo com o app fechado) se saiu versão nova no GitHub. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val update = Updater.check(BuildConfig.VERSION_CODE) ?: return Result.success()
        Updater.notifyUpdate(applicationContext, update)
        return Result.success()
    }
}
