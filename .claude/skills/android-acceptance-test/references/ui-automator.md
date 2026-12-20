# UI Automator (system UI and cross-app, level C)

Use UI Automator for anything outside your app's process: permission
dialogs, the notification shade, quick settings, the launcher, system
settings, the share sheet and other apps. Use Espresso inside your app.

## Basics
```kotlin
private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
private val timeout = 5_000L

fun allowPermissionDialog() {
    val allow = device.wait(Until.findObject(By.res(Pattern.compile(".*:id/permission_allow.*button"))), timeout)
        ?: device.wait(Until.findObject(By.text(Pattern.compile("(?i)allow|while using the app"))), timeout)
        ?: error("Permission dialog not shown")
    allow.click()
}

fun openNotificationAndTap(title: String) {
    device.openNotification()
    device.wait(Until.findObject(By.text(title)), timeout)?.click() ?: error("Notification '$title' not found")
}

fun goHome() = device.pressHome()
```
- Selectors: `By.res(packageName, "id")` for your own views; `By.text`,
  `By.desc` for system UI. System dialog ids and texts vary by OS
  version, vendor and language -> use patterns with fallbacks, and fix
  the device language in tests.
- Always use `device.wait(Until..., timeout)`; never sleeps.
- Return to a known state at the end (`pressBack`, `pressHome`).

## Permissions
- When a scenario is **about** consent (grant/deny/permanently deny),
  drive the real dialog with UI Automator.
- When consent is only a precondition, grant it up front:
  `GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)` or
  shell `pm grant <package> <permission>`; reset with `pm revoke` or
  `pm reset-permissions` (orchestrator `clearPackageData` also helps).
- Shell commands: `device.executeShellCommand("pm grant ${pkg} android.permission.POST_NOTIFICATIONS")`.

## Notifications and background work
- Trigger background work deterministically (WorkManager test driver or
  a debug-only trigger agreed with app developers), then verify the
  notification with `openNotification()`.
- Clear notifications between tests (`device.executeShellCommand("cmd notification ...")`
  where supported, or swipe them away) so scenarios stay independent.

## Notes
- Newer UI Automator releases add a Kotlin DSL; the `UiDevice` API above
  remains valid. Use whichever the project already uses.
- UI Automator requires the instrumentation context; it does not work
  under Robolectric.
