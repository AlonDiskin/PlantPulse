---
name: android-acceptance-test
description: Android acceptance and end-to-end testing with Green Coffee - hermetic feature tests run locally with Green Coffee on Robolectric against the real feature code (in-memory Room, WorkManager test helper, MockWebServer, Robolectric shadows), and app journey tests run with Green Coffee on Android instrumentation on virtual devices (Espresso, UI Automator), both configured with Hilt test modules. Use when setting up, writing, running or debugging feature acceptance tests or E2E journey tests for an Android app.
---

# Android acceptance and E2E testing (Green Coffee)

Gherkin feature files are executed with **Green Coffee** in two ways:

| Test type | Purpose | Runs on | Code under test | Test doubles |
|---|---|---|---|---|
| **Hermetic feature test** | Prove a feature's rules end to end inside the feature | **Locally**, Green Coffee + **Robolectric** (JVM) | The real feature: screens, ViewModels, use cases, domain, data and device adapters | Test SDK doubles at the edges: in-memory Room, WorkManager test helper, MockWebServer, Robolectric shadows; Hilt test modules for anything provided from outside the feature |
| **E2E journey test** | Prove a user goal across the whole app on a real Android system | **Virtual device**, Green Coffee + **instrumentation** | The whole app | Only what cannot be real in a test: remote backend (MockWebServer or a fake backend binding), time when needed; Hilt test modules |

Gherkin writing and Green Coffee basics: `behaviour-driven-development`
skill (this project does **not** use Cucumber-JVM or Cucumber-Android;
ignore those parts). Unit-test conventions: `kotlin-unit-testing`.

---

## 1. Topic map

| Task | Reference |
|---|---|
| What is real and what is replaced; drivers; where test code lives | [references/test-types-and-drivers.md](references/test-types-and-drivers.md) |
| Hermetic feature tests: real feature + test SDK doubles | [references/hermetic-feature-tests.md](references/hermetic-feature-tests.md) |
| Robolectric setup for Green Coffee feature tests | [references/robolectric.md](references/robolectric.md) |
| Feature files -> Green Coffee tests (local and device) | [references/green-coffee-mapping.md](references/green-coffee-mapping.md) |
| Hilt test modules for Robolectric and instrumentation | [references/hilt-testing.md](references/hilt-testing.md) |
| Instrumented journeys: Espresso, orchestrator, idling, intents | [references/instrumentation-espresso.md](references/instrumentation-espresso.md) |
| System UI: permission dialogs, notifications, home/back, other apps | [references/ui-automator.md](references/ui-automator.md) |
| Determinism: time, state, network, animations | [references/determinism.md](references/determinism.md) |
| Running locally and on virtual devices, reports, triage | [references/devices-and-execution.md](references/devices-and-execution.md) |

---

## 2. Core rules

1. **Feature files are the specification.** Never edit scenario text to
   make a test pass. One source of truth per feature file; tests load it,
   never a hand-made copy.
2. **Real code, replaced edges.** In feature tests everything the
   feature owns runs for real. Replace only the outside world: remote
   servers, OS services and hardware, persistence engines (with their
   test variants), time, and modules provided from outside the feature.
   Never replace the feature's own repositories, use cases or ViewModels
   with fakes.
3. **Test SDK doubles first.** Prefer the official test variants
   (in-memory Room, `WorkManagerTestInitHelper`, MockWebServer,
   Robolectric shadows) over hand-written fakes. Hand-written fakes only
   for outside-feature dependencies or hardware that has no test variant.
4. **Same steps, two runners.** A steps class and its UI driver work
   under both Robolectric and instrumentation; only the Hilt test
   configuration and environment differ.
5. **Drivers, not scripts.** Step definitions translate; drivers act.
   Espresso, UI Automator and Robolectric calls live only in drivers.
6. **Stable selectors**: view ids from the screen specs; text only to
   assert copy.
7. **Hermetic and deterministic**: no real network, no real time, no
   leftover state, no sleeps.
8. **Production code is not changed for tests** except through agreed
   seams (granular Hilt modules, view ids, idling hooks); request missing seams.
9. **Every failure is classified**: test defect, product defect, or
   specification gap.

---

## 3. Checklist

- [ ] Feature scenarios run locally with Green Coffee + Robolectric against the real feature.
- [ ] Journeys run with Green Coffee on the agreed virtual device(s).
- [ ] Only edges replaced; test SDK doubles preferred; outside-feature modules replaced via Hilt.
- [ ] Feature files loaded from one source; no copies.
- [ ] Steps thin; drivers shared by both runners; selectors by id.
- [ ] Time fixed, state reset per scenario, network scripted, animations off, no sleeps.
- [ ] Failures reported with classification and evidence.
