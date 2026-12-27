---
name: run-project-tests
description: Run the whole test suite of the project - all local unit tests (unitTests), all hermetic feature/acceptance tests (featureTests) and the instrumented E2E tests (:app:connectedDebugAndroidTest) on a chosen Android Studio virtual device - building in parallel while the emulator boots, then report the results per suite.
argument-hint: <avd-name>
disable-model-invocation: true
---

# Run all project tests on virtual device "$ARGUMENTS"

| Suite | Gradle task | Runs on |
|---|---|---|
| Unit tests | `unitTests` | JVM (local) |
| Feature / acceptance tests | `featureTests` | JVM + Robolectric (local) |
| E2E journeys | `:app:connectedDebugAndroidTest` | The virtual device named in the input |

Efficiency rules:
- Local tests and all compilation (including the app and test APKs) run
  in **one parallel Gradle build** while the emulator boots.
- Never start several Gradle builds in this project at the same time:
  they block each other on build directories and locks and repeat work.

Do not fix anything during this task. Only run and report.

If `emulator` / `adb` are not on the PATH, use
`$ANDROID_HOME/emulator/emulator` and `$ANDROID_HOME/platform-tools/adb`
(Windows: `%ANDROID_HOME%\emulator\emulator.exe` and
`%ANDROID_HOME%\platform-tools\adb.exe`).

---

## Step 1 - Resolve the requested virtual device

1. List the virtual devices known to Android Studio's Device Manager:
   `emulator -list-avds`
2. Match the input `$ARGUMENTS` against that list:
   - exact match first;
   - otherwise case-insensitive, treating spaces and underscores as equal
     (Device Manager shows "Pixel 8 API 35", the AVD name is `Pixel_8_API_35`).
3. If **no input** was given, or **no match** is found: STOP. Show the
   list of available AVD names and ask which one to use. Do not pick one
   yourself.

## Step 2 - Start the device (in the background)

1. Check whether the chosen AVD is already running: for each emulator in
   `adb devices` (serials like `emulator-5554`), run
   `adb -s <serial> emu avd name`; the first line is the AVD name.
   - If it is running: use that serial, record that you did **not**
     start it, and go to step 3.
2. Otherwise start it **as a background process** on a free port pair so
   its serial is known in advance (e.g. port 5580 -> serial
   `emulator-5580`; pick another even port between 5554 and 5682 if that
   serial is already listed in `adb devices`):
   ```
   emulator -avd <avd-name> -port 5580 -no-snapshot-load -no-audio -no-boot-anim
   ```
   Record the serial and that **you** started it.

## Step 3 - Run local suites and build the device APKs while it boots

Start the build **in the background**, writing its output to a log file:

```
./gradlew unitTests featureTests :app:assembleDebug :app:assembleDebugAndroidTest --parallel --continue --console=plain > build/run-project-tests-local.log 2>&1
```

- `--parallel` runs tests and compilation of different modules at once.
- `--continue` keeps the other suites running when one fails.
- Building the APKs now means the device step later only installs and runs.

## Step 4 - Wait for the device to finish booting

While step 3 runs:
1. `adb -s <serial> wait-for-device`
2. Poll `adb -s <serial> shell getprop sys.boot_completed` until it prints
   `1` (every 10 seconds; give up after 5 minutes and report the E2E
   suite as not run, with the reason).
3. Disable animations on that device:
   ```
   adb -s <serial> shell settings put global window_animation_scale 0
   adb -s <serial> shell settings put global transition_animation_scale 0
   adb -s <serial> shell settings put global animator_duration_scale 0
   ```

## Step 5 - Run the E2E suite on that device only

When the device has booted **and** the step 3 build has finished, run
the device suite in the background, limited to the chosen device with
`ANDROID_SERIAL` (otherwise Gradle runs the tests on every connected
device):

```
ANDROID_SERIAL=<serial> ./gradlew :app:connectedDebugAndroidTest --continue --console=plain > build/run-project-tests-device.log 2>&1
```
(Windows PowerShell: `$env:ANDROID_SERIAL="<serial>"; .\gradlew.bat :app:connectedDebugAndroidTest --continue --console=plain *> build\run-project-tests-device.log`)

Monitor the background builds until they finish; do not stop them early.

## Step 6 - Collect results

Read the JUnit XML results, not only the console logs:

| Suite | Result files |
|---|---|
| Unit tests | `**/build/test-results/test/**/*.xml` and `**/build/test-results/testDebugUnitTest/**/*.xml` of modules other than `featureTest` |
| Feature tests | `features/*/featureTest/build/test-results/testDebugUnitTest/**/*.xml` |
| E2E | `app/build/outputs/androidTest-results/connected/**/*.xml` |

Count tests, failures, errors and skipped per suite and per module. For
each failing test, take the test name and the first line of its failure
message. If a suite did not run (build failure, device problem), read
the first error in its log.

HTML reports to point to:
- `<module>/build/reports/tests/<task>/index.html`
- `app/build/reports/androidTests/connected/index.html`

## Step 7 - Clean up

- If **you** started the emulator, shut it down: `adb -s <serial> emu kill`.
- If it was already running, leave it running.
- Keep the log files in `build/`.

## Step 8 - Report

```
Project test run - <date/time> - device: <avd-name> (<serial>)

| Suite | Tests | Passed | Failed | Skipped | Duration |
|---|---|---|---|---|---|
| Unit tests | | | | | |
| Feature tests | | | | | |
| E2E | | | | | |

Failures
- <module> / <TestClass>.<test>: <first line of message>

Not run / problems
- <suite>: <reason, first build or device error>

Reports: <paths>
```

Classify each failure briefly as test problem, product problem or
build/environment problem, without fixing it.
