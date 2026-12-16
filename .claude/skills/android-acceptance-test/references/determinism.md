# Deterministic, hermetic environment

| Source of flakiness | Feature test (Robolectric) | Journey (device) |
|---|---|---|
| Remote backend | MockWebServer with scripted responses | MockWebServer on device, or fake backend binding |
| Persistence | In-memory Room per test | Package data cleared per test (orchestrator `clearPackageData`) |
| Background work | `WorkManagerTestInitHelper` + `TestDriver` | Test helper when timing must be controlled |
| Time | Fixed clock binding, advanced by steps | Fixed clock binding when relevant |
| Locale / time zone | `@Config(qualifiers = "en-rUS")`, fixed default `TimeZone` in setup | Fixed emulator locale and time zone |
| Permissions | Shadow grant/deny per scenario | `pm grant/revoke` or UI Automator when consent is the subject |
| Animations | n/a | `testOptions.animationsDisabled = true` |
| Async UI | Espresso + looper idling; idling resources | Espresso idling resources; bounded waits |
| OS services / hardware | Shadows; fake port only when no shadow fits | Real system or emulator controls; fake port binding otherwise |
| IDs / randomness | Deterministic generator binding | Same |

Rules:
- No `Thread.sleep`, no retry-until-green.
- Each scenario passes alone and within the full suite in any order.
- Reset fakes and MockWebServer between scenarios.
