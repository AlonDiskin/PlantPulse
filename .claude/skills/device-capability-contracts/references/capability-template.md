# Capability file template

Every capability reference uses these sections, in this order. Keep the
content implementation-free: describe properties, never APIs or classes.

```markdown
# <Capability>

## What the application can ask for
Bullet list of the needs this capability can serve, in domain terms.

## Semantics
Units, accuracy, frequency, meaning of values, timestamps.

## Delivery
one-shot | stream | event | command - and what that implies.

## Availability
Hardware presence, OS-version variability, user can turn it off, etc.

## Consent
Which consent(s), whether they can be partial (e.g. approximate only),
whether asking again is possible after denial.

## Lifecycle and background
Foreground only? Works while the app is closed? Delayed by battery
saving? Survives reboot?

## Failure modes
What can go wrong at runtime and how it should surface in the contract.

## Cost
Battery, data, latency; how to request "just enough".

## Contract sketch
Kotlin interface and domain types (no platform types).

## Do NOT put in the contract
Implementation details that would leak into the application layer.

## Notes (version-specific, maintained by infrastructure)
Short, dated notes about OS-version differences.
```
