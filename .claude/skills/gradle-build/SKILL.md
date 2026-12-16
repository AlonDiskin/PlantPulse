---
name: android-gradle
description: Everyday Gradle work in this Android project on AGP 9 (built-in Kotlin, new DSL) - adding dependencies through the version catalog, creating pure Kotlin and Android modules, applying KSP/Hilt/serialization plugins, choosing dependency configurations, running the right Gradle tasks, and diagnosing build errors. Use when editing build.gradle.kts, settings.gradle.kts, gradle.properties or libs.versions.toml, adding a module or library, or when a build fails.
---

# Android Gradle (AGP 9)

Routine build work for a multi-module Android project using **Android
Gradle Plugin 9.0.x** with Kotlin DSL and a version catalog. Major
upgrades (AGP, Gradle wrapper, Kotlin) are separate tasks, done only
when explicitly requested.

---

## 1. AGP 9 facts that change how builds are written

| Topic | AGP 9 rule |
|---|---|
| Kotlin in Android modules | **Built in.** Do NOT apply `org.jetbrains.kotlin.android` / `kotlin("android")`. AGP has a runtime dependency on the Kotlin Gradle plugin (minimum 2.2.10). |
| Kotlin compiler options | `kotlin { compilerOptions { ... } }`. The old `android { kotlinOptions { } }` block is gone. |
| Annotation processing | **KSP.** `kotlin-kapt` is incompatible with built-in Kotlin. Only if a library has no KSP support: `com.android.legacy-kapt` (same version as AGP). |
| DSL | New public DSL interfaces only (`ApplicationExtension`, `LibraryExtension`, `CommonExtension`). No `BaseExtension`, no `applicationVariants`/`libraryVariants`; use `androidComponents { onVariants { } }`. |
| Kotlin source dirs | Add extra source directories to `android.sourceSets.<name>.kotlin`. |
| JDK | 17 minimum. |
| Opt-outs | Do not add `android.builtInKotlin=false` or `android.newDsl=false`; they are temporary escape hatches and stop working in AGP 10. |
| Pure Kotlin/JVM modules | Not affected by AGP: they still apply `org.jetbrains.kotlin.jvm`. |

---

## 2. Version catalog (`gradle/libs.versions.toml`)

Every library and plugin version lives here. Build files never contain
version strings.

```toml
[versions]
agp = "9.0.1"
kotlin = "2.2.10"          # keep the project's actual value
ksp = "..."                # must be compatible with the Kotlin version
hilt = "..."
room = "..."
retrofit = "..."

[libraries]
androidx-core-ktx = { module = "androidx.core:core-ktx", version = "..." }
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
hilt-android = { module = "com.google.dagger:hilt-android", version.ref = "hilt" }
hilt-compiler = { module = "com.google.dagger:hilt-compiler", version.ref = "hilt" }
javax-inject = { module = "javax.inject:javax.inject", version = "1" }

[bundles]
room = ["room-runtime", "room-ktx"]

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

### Adding a dependency
1. Check whether the catalog already has it (search the TOML). Reuse it.
2. Otherwise add a `[versions]` entry when several artifacts share a
   version, and a `[libraries]` entry. Alias naming: kebab-case,
   group-derived (`androidx-work-runtime-ktx` -> `libs.androidx.work.runtime.ktx`).
3. Use a current **stable** version. No `+`, ranges, `latest.release`
   or SNAPSHOTs. Use BOMs where the library publishes one
   (`implementation(platform(libs.okhttp.bom))`).
4. Add it only to the modules that use it, with the right configuration
   (section 4).
5. Sync/build and run the affected module's tests.
6. Report the new dependency and why it is needed.

Never add repositories, change repository order, or add a dependency
that duplicates an existing library's purpose without being asked.

---

## 3. Creating a module

1. Create the directory and build file.
2. Register it in `settings.gradle.kts`: `include(":feature:cart")`.
3. Add dependencies from the modules that use it, respecting the
   layering rules (section 5).
4. If the project has convention plugins in `build-logic/`, apply them
   instead of repeating configuration (section 7).

### 3.1 Pure Kotlin/JVM module (domain, application)
```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":domain"))
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.test { useJUnitPlatform() }
```
No Android, Hilt or AndroidX artifacts in these modules.

### 3.2 Android library module (data, device, features)
```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    // no kotlin-android plugin: Kotlin is built in
}

android {
    namespace = "com.example.app.data"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true   // only if Robolectric tests need resources
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":application"))
    implementation(project(":domain"))
    implementation(libs.bundles.room)
    ksp(libs.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
```
- Every Android module has a unique `namespace`.
- Use the project's existing `compileSdk`/`minSdk` values (or the
  convention plugin), never different ones per module.
- Enable ViewBinding only in modules with layouts:
  `android { buildFeatures { viewBinding = true } }`.

### 3.3 Application module
Same as a library with `alias(libs.plugins.android.application)`, plus
`applicationId`, `versionCode`, `versionName`, build types and signing
configuration. The app module depends on all modules Hilt must aggregate.

---

## 4. Dependency configurations

| Configuration | Use for |
|---|---|
| `implementation` | Default. Dependency used internally by the module. |
| `api` | Only when the dependency's types appear in this module's public API and consumers need them. Rare. |
| `compileOnly` | Needed at compile time, provided at runtime by something else (rare in apps). |
| `runtimeOnly` | Needed only at runtime (e.g. JUnit platform launcher with `testRuntimeOnly`). |
| `ksp` / `kspTest` / `kspAndroidTest` | Annotation processors (Room, Hilt) for main / unit tests / instrumented tests. |
| `testImplementation` | JVM unit tests (`src/test`), incl. Robolectric. |
| `androidTestImplementation` | Instrumented tests (`src/androidTest`). |
| `debugImplementation` | Debug-only tools (e.g. LeakCanary, fragment-testing manifest). |
| `testFixtures(...)` | Shared fakes/builders: JVM modules apply `java-test-fixtures`; Android libraries enable `android { testFixtures { enable = true } }`. Consumers use `testImplementation(testFixtures(project(":domain")))`. |

---

## 5. Module dependency rules

| Module | May depend on |
|---|---|
| `:domain` | nothing (Kotlin stdlib, optionally `javax.inject`, coroutines core) |
| `:application` | `:domain` |
| `:data`, `:device` | `:application`, `:domain` |
| `:feature-*` | `:application`, `:domain`, shared UI modules |
| `:app` | everything it wires together |
| `:featureTest-*` | modules under test + test libraries |

- Never add a dependency that points outward (e.g. `:domain` ->
  `:data`, `:application` -> any Android module).
- No circular module dependencies.
- If a change seems to require breaking these rules, stop and report it.

---

## 6. Running tasks

Always use the wrapper (`./gradlew`) and `--console=plain` when reading
output. Scope tasks to the affected module instead of building everything.

| Goal | Command |
|---|---|
| Build debug APK | `./gradlew :app:assembleDebug` |
| Unit tests, pure Kotlin module | `./gradlew :application:test` |
| Unit tests, Android module | `./gradlew :data:testDebugUnitTest` |
| One test class | `./gradlew :data:testDebugUnitTest --tests "com.example.RoomOrderRepositoryTest"` |
| All unit tests | `./gradlew test` (JVM) plus `testDebugUnitTest` (Android), or the project's aggregate task |
| Instrumented tests (device/emulator) | `./gradlew :app:connectedDebugAndroidTest` |
| Lint | `./gradlew :app:lintDebug` |
| Dependency tree | `./gradlew :data:dependencies --configuration debugRuntimeClasspath` |
| Why a version was chosen | `./gradlew :data:dependencyInsight --dependency okhttp --configuration debugRuntimeClasspath` |
| Check configuration only | `./gradlew help` |
| More error detail | add `--stacktrace` (or `--info`) |

Notes:
- Run the narrowest task that verifies the change, then the broader
  suite before finishing.
- Do not run `clean` routinely; use it only to rule out stale outputs.
- Do not disable tests, lint checks or warnings to make a build pass.

---

## 7. Convention plugins (if `build-logic/` exists)

- Shared configuration (SDK levels, Java/Kotlin targets, test setup,
  Hilt/KSP wiring) lives in convention plugins; module build files
  only apply plugins, set `namespace` and declare dependencies.
- Write convention plugins against the **new DSL types**:
```kotlin
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> {
            compileSdk = 36
            defaultConfig.minSdk = 26
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
        }
        extensions.configure<KotlinAndroidProjectExtension> {
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        }
    }
}
```
  Shared helpers take `CommonExtension`, never `BaseExtension`.
- `build-logic` does not see the root catalog automatically; its
  `settings.gradle.kts` declares
  `versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }`.
- Change a convention plugin rather than overriding its values in
  individual modules.

---

## 8. `gradle.properties`

Keep existing values. Typical healthy settings:
```properties
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
android.nonTransitiveRClass=true
```
- Do not add AGP opt-out flags (`android.builtInKotlin=false`,
  `android.newDsl=false`) or other behaviour-changing `android.*` flags
  without being asked.
- Never put secrets (keys, signing passwords) in committed
  `gradle.properties`; use `local.properties`, environment variables or
  the CI secret store.

---

## 9. Diagnosing build failures

Process:
1. Read the **first** error in the output; later errors are often consequences.
2. Identify the phase: settings/configuration, dependency resolution,
   compilation, KSP, tests, packaging/lint.
3. Fix the cause in the owning module or the catalog; re-run the
   narrowest failing task.

| Symptom | Likely cause | Fix |
|---|---|---|
| `Failed to apply plugin 'org.jetbrains.kotlin.android'` / "no longer required since AGP 9.0" | kotlin-android applied in an AGP module | Remove the plugin from the module and its catalog entry |
| `Cannot add extension with name 'kotlin'` | kotlin-android plus built-in Kotlin | Same as above |
| `Unresolved reference: kotlinOptions` | Old DSL | Move to `kotlin { compilerOptions { } }` |
| `ClassCastException ... cannot be cast to ... BaseExtension` | Build logic or a third-party plugin uses the old DSL | Use `CommonExtension`/`ApplicationExtension`/`LibraryExtension`; update the plugin |
| kapt errors after AGP 9 | `kotlin-kapt` incompatible | Migrate processor to KSP (or `com.android.legacy-kapt` as a stopgap) |
| `Could not resolve <artifact>` | Typo, missing catalog entry, unavailable version or repository | Check catalog alias/version; do not add repositories without asking |
| `Duplicate class ...` | Two artifacts contain the same classes | Inspect with `dependencyInsight`; exclude or align versions (BOM) |
| `Unresolved reference` in code | Missing module/library dependency or wrong configuration (`testImplementation` vs `implementation`) | Add the dependency to the module that uses it |
| KSP / Hilt / Room generated code missing | KSP or Hilt plugin not applied in that module, processor added with wrong configuration | Apply plugins; use `ksp(...)`, `kspTest(...)` correctly |
| Namespace / manifest merger errors | Missing or duplicate `namespace` | Give each module a unique namespace |
| Configuration cache problems | A build script reads something at configuration time incompatibly | Fix the script (use providers); do not disable the cache without asking |

---

## 10. Do not, unless explicitly asked

- Upgrade AGP, the Gradle wrapper, Kotlin, KSP or compileSdk.
- Add repositories, plugins or opt-out flags.
- Introduce kapt, dynamic versions or hard-coded versions in build files.
- Change module dependency directions.
- Disable tests, lint, warnings-as-errors or the configuration cache.

## 11. Checklist

- [ ] No `kotlin-android`, `kotlin-kapt` or `kotlinOptions` in AGP modules.
- [ ] All versions in the catalog; aliases reused, not duplicated.
- [ ] Correct configuration (`implementation`, `ksp`, `testImplementation`, ...).
- [ ] New modules registered in settings, with unique namespace and allowed dependencies only.
- [ ] Convention plugins used where they exist; new DSL types only.
- [ ] Narrowest verifying task run, then the affected test suites; build green without disabled checks.
- [ ] New dependencies reported with a reason.
