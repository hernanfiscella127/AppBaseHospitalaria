package com.hernan.fiscela.basemovil

import android.app.Application
import androidx.work.*
import com.hernan.fiscela.basemovil.notifications.NotificationHelper
import com.hernan.fiscela.basemovil.workers.NotificationWorker
import java.util.concurrent.TimeUnit

class BaseMovilApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createNotificationChannel(this)

        programarNotificacionesPeriodicas()
    }

    private fun programarNotificacionesPeriodicas() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val notificationWork = PeriodicWorkRequestBuilder<NotificationWorker>(
            repeatInterval = 12,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setInitialDelay(1, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "notificaciones_periodicas",
            ExistingPeriodicWorkPolicy.KEEP,
            notificationWork
        )
    }
}