package io.github.realmrlogan.toybox.system

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import io.github.realmrlogan.toybox.Toybox

/** Checks the catalog every few hours while the device is idle and online, then updates and nudges. */
class SyncJob : JobService() {
    companion object {
        private const val ID = 1
        private const val EVERY_MILLIS = 6L * 3_600_000L

        /** Safe to call on every launch: an identical pending job is left as it is. */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(ID) != null) return
            scheduler.schedule(JobInfo.Builder(ID, ComponentName(context, SyncJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setRequiresDeviceIdle(true)
                .setRequiresBatteryNotLow(true)
                .setPeriodic(EVERY_MILLIS)
                .setPersisted(true)
                .build())
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        val store = Toybox.store(this)
        store.background.execute {
            try {
                store.backgroundSync()
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true
}
