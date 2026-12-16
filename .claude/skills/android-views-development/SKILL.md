---
name: android-views-development
description: Native Android development with Kotlin and the View system - Jetpack architecture components (ViewModel, Lifecycle, SavedState), Fragments and ViewBinding, Navigation component, WorkManager, Room, networking with Retrofit/OkHttp, and device sensors. Use when implementing or reviewing Android framework-facing code - screens, ViewModels, persistence, API clients, background work, navigation or sensor access - in an XML/Views app.
---

# Android development (Kotlin + Views)

How to implement Android framework-facing code in an app built with XML
layouts and Views. Load only the reference file for the topic at hand.

This skill covers implementation of platform code. Related concerns live
in other skills: visual/UX design and XML layout authoring
(`android-ui-design`), domain modeling (`domain-driven-design`),
architecture layering, unit testing and BDD.

---

## 1. Topic map - read the matching reference

| Task | Reference |
|---|---|
| ViewModel, UI state, Fragments, ViewBinding, lists, lifecycle-aware collection, DI | [references/presentation.md](references/presentation.md) |
| Screens, destinations, arguments, back stack, deep links, bottom navigation | [references/navigation.md](references/navigation.md) |
| Local database: entities, DAOs, migrations, Flow queries | [references/room.md](references/room.md) |
| REST APIs: Retrofit services, OkHttp, serialization, errors | [references/networking-retrofit.md](references/networking-retrofit.md) |
| Deferrable/guaranteed background work | [references/workmanager.md](references/workmanager.md) |
| Accelerometer, gyroscope, step counter and other sensors | [references/sensors.md](references/sensors.md) |

---

## 2. Cross-cutting rules (always apply)

### 2.1 Boundaries
- Framework types (Room entities, Retrofit DTOs, `SensorEvent`,
  `WorkInfo`, `Context`) never cross into domain or application code.
  Adapters map them to domain types at the boundary.
- Data and device code implement interfaces (ports) defined by the
  inner layers: `OrderRepository` is implemented with Room + Retrofit;
  `MotionSensor` is implemented with `SensorManager`.
- ViewModels depend on use cases / application services, not on DAOs,
  Retrofit services or `SensorManager` directly.

### 2.2 Concurrency
- Coroutines and Flow everywhere; no callbacks leaking upward (wrap them
  with `suspendCancellableCoroutine` / `callbackFlow`).
- Dispatchers are injected (`@IoDispatcher`), never hard-coded in
  classes that need tests.
- Repositories and data sources are **main-safe**: suspend functions
  switch dispatchers internally when needed.
- No `GlobalScope`. Scope work to `viewModelScope`, a lifecycle, an
  injected application scope, or WorkManager.

### 2.3 Errors
- Expected failures (no network, HTTP 4xx, constraint violation, sensor
  unavailable) are mapped to typed results at the adapter boundary
  (`Result`/sealed types with domain-meaningful errors).
- Exceptions do not propagate into ViewModels uncaught. Cancellation
  (`CancellationException`) is always rethrown, never swallowed.

### 2.4 Dependency injection
- Use the project's DI framework (Hilt by default). Bind ports to
  adapters in DI modules; inject dispatchers, clocks and scopes.
- Singletons only for things that must be shared (database, OkHttp
  client, Retrofit instance).

### 2.5 Dependencies
- All versions in the version catalog (`gradle/libs.versions.toml`).
  Use KSP, not kapt, for annotation processing (Room, Hilt).
- Do not add a library when a Jetpack or existing project library covers
  the need. Report any new dependency with a reason.

### 2.6 Testability
- Every adapter is replaceable by a fake through its port.
- Prefer Robolectric or instrumented tests only for code that truly
  needs the framework (DAOs, Fragments, workers); keep logic out of
  framework classes so it can be unit tested on the JVM.

---

## 3. Review checklist

- [ ] No framework types in domain/application signatures.
- [ ] Adapters map DTOs/entities <-> domain types in one place.
- [ ] Main-safe suspend APIs; dispatchers injected; no `GlobalScope`.
- [ ] Flows collected lifecycle-aware in Fragments (`repeatOnLifecycle`).
- [ ] ViewBinding cleared in `onDestroyView`.
- [ ] Expected failures mapped to typed results; cancellation rethrown.
- [ ] Room schema exported; every version change has a migration (or a deliberate fallback).
- [ ] Unique, constrained WorkManager requests; workers idempotent.
- [ ] Sensor listeners registered and unregistered with the lifecycle.
- [ ] New dependencies in the version catalog and justified.
