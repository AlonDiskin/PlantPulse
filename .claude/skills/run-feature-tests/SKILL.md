---
name: run-feature-tests
description: Run all tests of one feature (unit tests of every feature module and the hermetic Green Coffee feature tests) and summarize the results. Use when asked to test or verify a feature.
argument-hint: <feature-name>
disable-model-invocation: true
---

# Run all tests of feature $0

1. Find the modules of the feature under `features/$0/`.
2. Run, in this order, only for modules that exist:
    - `./gradlew :features:$0:domain:test :features:$0:application:test --console=plain`
    - `./gradlew :features:$0:ui:testDebugUnitTest :features:$0:data:testDebugUnitTest :features:$0:device:testDebugUnitTest --console=plain`
    - `./gradlew :features:$0:featureTest:testDebugUnitTest --console=plain`
3. If something fails, read the first failure of each module and
   classify it (test problem / product problem / build problem).
   Do not fix anything.
4. Report a table: module | tests run | passed | failed, followed by a
   short explanation of each failure.