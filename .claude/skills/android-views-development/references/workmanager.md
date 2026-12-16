# WorkManager

Use WorkManager for **deferrable work that must complete even if the app
exits or the device restarts**: syncing, uploads, periodic refresh,
cleanup. Not for work tied to a screen (use `viewModelScope`) or exact-time
alarms (use `AlarmManager`), and not for long user-visible operations
that must start immediately (use expedited work or a foreground service).

## Worker
```kotlin
@HiltWorker
class SyncOrdersWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncOrders: SyncPendingOrdersUseCase,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        when (syncOrders()) {
            SyncOutcome.Done -> Result.success()
            SyncOutcome.TemporaryFailure ->
                if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
            SyncOutcome.PermanentFailure -> Result.failure()
        }

    companion object {
        const val UNIQUE_NAME = "sync-orders"
        private const val MAX_ATTEMPTS = 5
    }
}
```
Rules:
- `CoroutineWorker` for suspend code. Workers are thin: they call a use
  case / application service and translate its outcome to
  `success` / `retry` / `failure`.
- Work must be **idempotent**: it may run more than once.
- `retry()` only for transient failures (network, 5xx); `failure()` for
  permanent ones. Cap retries with `runAttemptCount`.
- Inputs via `inputData` (small primitives/ids only, < 10 KB);
  outputs via `Result.success(workDataOf(...))`.
- Hilt: `@HiltWorker` + `HiltWorkerFactory`; disable the default
  initializer in the manifest and provide `Configuration.Provider` in the
  `Application`.

## Scheduling
```kotlin
class WorkManagerOrderSyncScheduler @Inject constructor(
    private val workManager: WorkManager,
) : OrderSyncScheduler {                      // port defined by the application layer

    override fun scheduleSync() {
        val request = OneTimeWorkRequestBuilder<SyncOrdersWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(SyncOrdersWorker.UNIQUE_NAME, ExistingWorkPolicy.KEEP, request)
    }

    override fun schedulePeriodicRefresh() {
        val request = PeriodicWorkRequestBuilder<RefreshCatalogWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .build()
        workManager.enqueueUniquePeriodicWork("refresh-catalog", ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
```
Rules:
- Always **unique work** with an explicit policy (`KEEP`, `REPLACE`,
  `APPEND_OR_REPLACE`, `UPDATE`) to avoid duplicates.
- Declare constraints (network, charging, battery not low, storage);
  do not check them inside the worker.
- Periodic work minimum interval is 15 minutes; do not rely on exact timing.
- Chains (`beginWith(...).then(...)`) for dependent steps; pass data
  between steps through output/input data.
- Hide WorkManager behind a scheduler port so use cases and ViewModels
  do not depend on it.
- Expedited work (`setExpedited`) only for short, user-initiated,
  important tasks; long-running work uses `setForeground` with a
  notification.

## Observing work
- `workManager.getWorkInfosForUniqueWorkFlow(name)` to expose sync state;
  map `WorkInfo.State` to an app-level type before it reaches the UI.

## Testing
- Workers: `TestListenableWorkerBuilder<SyncOrdersWorker>(context)` with
  a custom `WorkerFactory` that injects fakes; assert the returned `Result`.
- Scheduling/constraints: `WorkManagerTestInitHelper` with
  `SynchronousExecutor` and `TestDriver` (`setAllConstraintsMet`,
  `setPeriodDelayMet`) in Robolectric or instrumented tests.
- Use-case logic is tested on the JVM without WorkManager.
