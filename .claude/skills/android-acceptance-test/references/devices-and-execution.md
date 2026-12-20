# Running tests locally and on virtual devices

## Commands
| Goal | Command |
|---|---|
| All hermetic feature tests of a feature (Robolectric) | `./gradlew :features:<feature>:featureTest:testDebugUnitTest` |
| One feature test class | `... --tests "<fully.qualified.FeatureTestClass>"` |
| Journeys on a connected emulator | `./gradlew :app:connectedDebugAndroidTest` |
| One journey class | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<fully.qualified.Class>` |
| Journeys on a Gradle Managed Device | `./gradlew <deviceName>DebugAndroidTest` |
| Devices / logs | `adb devices`, `adb logcat` |

Use `--console=plain`. Reports: `build/reports/tests/` (Robolectric) and
`build/reports/androidTests/` (instrumentation). Green Coffee's
`takeScreenshotOnFail()` stores failure screenshots on the device; pull
them with `adb pull` when diagnosing.

## Virtual devices
- AVDs with Google APIs or ATD (Automated Test Device) images for the
  target API levels; fixed locale, time zone, no screen lock, animations off.
- Gradle Managed Devices create and boot emulators from the build
  (`android.testOptions.managedDevices`); the DSL changed across AGP
  versions - check the AGP 9 documentation for exact syntax.
- Orchestrator with `clearPackageData` for independent journeys
  (instrumentation-espresso.md).

## CI
- Hermetic feature tests on every push (fast, local JVM).
- Journeys on managed devices for main-branch merges or nightly; keep
  the journey suite small.
- Archive reports, logcat and screenshots.

## Failure triage
1. Re-run the failing scenario alone.
2. Read the first failure, logcat/Robolectric logs, screenshot,
   MockWebServer requests.
3. Classify:
   - **test defect** (selector, sync, setup, wrong edge double) -> fix the test;
   - **product defect** -> report scenario, step, expected vs actual, evidence;
   - **specification gap** -> stop and ask.
   Never add sleeps or retries to hide failures.
