# Background work and scheduling

## What the application can ask for
- **Run a task later** (after a delay), even if the app is closed or the
  device restarted.
- **Run a task periodically** (e.g. every few hours).
- **Run a task when conditions are met**: online, unmetered network,
  charging, battery not low, storage not low.
- **Run a short task now, reliably**, even if the user leaves the app.
- **Run at an exact time** (alarm-like) - restricted, see below.
- **Keep a long user-visible operation running** (tracking a workout,
  playing audio, an upload with progress).
- Know the **state** of scheduled work (pending, running, succeeded, failed).

## Semantics
- Deferred/periodic work is **inexact**: it runs at or after the
  requested time, possibly much later (battery saving, idle device).
- Periodic work has a **minimum interval** (around 15 minutes) and
  drifts; it is not a clock.
- Work may run **more than once** (retries) -> tasks must be idempotent.
- Unique work: scheduling the same task again can keep, replace or
  append to the existing one - the contract must say which.

## Delivery
Commands (`schedule`, `cancel`) with identifiers; optional **stream** of
work state.

## Availability
Always available. Exact timing may be refused by the system or user.

## Consent
- Normal deferred/periodic work: none.
- **Exact-time execution**: special access (`ExactTiming`) that the user
  or system may deny; design rules to work with inexact timing unless
  the feature is genuinely an alarm/reminder at a precise time.
- Long user-visible operations require showing an ongoing notification
  (and notification consent for it to be visible).

## Lifecycle and background
- Background execution is limited: the app cannot run continuously in
  the background.
- Scheduled work survives app close and device reboot.
- Long-running operations must be user-visible and justified by type
  (location tracking, media, data sync, health).

## Failure modes
Delayed execution, constraints never met, task failure (transient ->
retry, permanent -> give up), exact timing denied, user force-stopping
the app (cancels scheduled work until next launch).

## Cost
Each execution costs battery; frequent periodic work is discouraged.
Batch work and use constraints (charging/unmetered) for heavy tasks.

## Contract sketch
```kotlin
data class TaskConstraints(
    val requiresNetwork: Boolean = false,
    val requiresUnmetered: Boolean = false,
    val requiresCharging: Boolean = false,
)
enum class ReschedulePolicy { KeepExisting, Replace }

interface TaskScheduler {
    fun scheduleOnce(task: TaskId, after: Duration, constraints: TaskConstraints = TaskConstraints(),
                     policy: ReschedulePolicy = ReschedulePolicy.Replace)
    fun schedulePeriodic(task: TaskId, every: Duration, constraints: TaskConstraints = TaskConstraints())
    fun cancel(task: TaskId)
    fun states(task: TaskId): Flow<TaskState>     // Scheduled | Running | Succeeded | Failed | Cancelled
}

interface ExactTimeScheduler {                    // only for true alarm-like needs
    suspend fun status(): CapabilityStatus        // ConsentRequired/Denied(ExactTiming)
    suspend fun scheduleAt(task: TaskId, at: Instant): ScheduleResult
}
```
Prefer **task-specific ports** (`InactivityCheckScheduler`,
`OrderSyncScheduler`) built on these semantics over a generic scheduler,
so each rule states its own timing needs.

The task body is an application service invoked by infrastructure;
it returns an outcome (`Done`, `RetryLater`, `GiveUp`).

## Do NOT put in the contract
Worker classes, work request builders, alarm types, wake locks,
foreground service types, job IDs.

## Notes (version-specific, maintained by infrastructure)
- Exact alarms require special access since Android 12 and are denied by default for most apps since Android 14.
