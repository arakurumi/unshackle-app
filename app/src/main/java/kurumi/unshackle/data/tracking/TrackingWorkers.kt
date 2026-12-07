package kurumi.unshackle.data.tracking

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.notifications.TrackingNotifier
import kurumi.unshackle.data.repository.TrackingRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@HiltWorker
class TrackingSweepWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val trackingRepository: TrackingRepository,
    private val settings: SettingsRepository,
    private val notifier: TrackingNotifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        settings.ensureLoaded()
        if (!settings.isConfigured()) return Result.success()
        val force = inputData.getBoolean("force", false)
        return when (val result = trackingRepository.checkAll(force)) {
            is AppResult.Failure -> Result.success()
            is AppResult.Success -> {
                if (settings.settings.value.trackingNotifications && result.value.newCount > 0) {
                    notifier.notifyNewEpisodes(result.value.results)
                }
                Result.success()
            }
        }
    }
}

@Singleton
class TrackingScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun schedulePeriodic(intervalMinutes: Int) {
        val interval = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<TrackingSweepWorker>(interval, TimeUnit.MINUTES)
            .setConstraints(networkConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun checkNow() {
        val request = OneTimeWorkRequestBuilder<TrackingSweepWorker>()
            .setConstraints(networkConstraints)
            .setInputData(workDataOf(KEY_FORCE to true))
            .build()
        workManager.enqueueUniqueWork(MANUAL_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val PERIODIC_WORK = "unshackle_tracking_periodic"
        const val MANUAL_WORK = "unshackle_tracking_manual"
        const val KEY_FORCE = "force"
    }
}
