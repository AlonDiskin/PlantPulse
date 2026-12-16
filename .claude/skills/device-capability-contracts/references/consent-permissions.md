# Consent (permissions)

## What the application can ask for
- Whether a protected capability may be used now.
- To request the user's consent at the right moment.
- To react to consent being revoked later (users can revoke at any time
  in system settings, and unused apps can have consent reset automatically).

## Semantics
Consent states per capability:
- **Not yet asked / can ask** -> `ConsentRequired`
- **Granted**
- **Denied, can ask again** -> show rationale, may ask later
- **Denied, cannot ask again** -> only the user can change it in system
  settings; the app may only explain and offer to open settings
- **Partial**: some consents have reduced variants the user can choose
  (approximate instead of precise location; "only this time"; limited
  media selection)

Capabilities that need runtime consent (typical): notifications, location
(approximate, precise, background - each separate), physical activity,
camera, microphone, nearby devices (Bluetooth scanning/connecting), body
sensors, calendar/contacts, exact-time scheduling (special access).
Capabilities that do NOT need consent: app-private storage, network
access, most motion sensors used in the foreground, vibration, system
pickers (user selects content explicitly), share sheet.

## Delivery
- Status check: one-shot (`suspend`), may change between calls.
- Request: performed by the presentation layer (needs UI); the outcome
  is reported back to the application layer.

## Availability
Consent rules differ by OS version (some capabilities only became
consent-protected in newer versions; older devices treat them as granted).
Contracts must not assume either way: always ask the port for status.

## Consent
Ask **in context**, when the user starts the feature that needs it, not
at app start. Ask for the minimum (approximate before precise,
foreground before background). Background consent requires foreground
consent first and often a separate step in settings.

## Lifecycle and background
Consent can change while the app is in the background. Re-check status
before each use in long-running or scheduled rules.

## Failure modes
- Denied -> rule degrades (feature off, alternative path, manual input).
- Revoked while running -> streams end or emit unavailable status;
  rule must handle it.

## Cost
Each consent prompt costs user trust; repeated prompts may be blocked by
the system after denials.

## Contract sketch
```kotlin
interface ConsentStatusProvider {
    suspend fun status(consent: Consent): ConsentState
    fun changes(consent: Consent): Flow<ConsentState>
}

sealed interface ConsentState {
    data object Granted : ConsentState
    data object NotAsked : ConsentState
    data class Denied(val canAskAgain: Boolean) : ConsentState
    data object PartiallyGranted : ConsentState     // e.g. approximate location only
}

// Application decides; presentation performs the request and reports back
sealed interface ConsentDecision {
    data object Proceed : ConsentDecision
    data class AskUser(val consent: Consent, val rationale: RationaleKey) : ConsentDecision
    data class ExplainSettings(val consent: Consent) : ConsentDecision
    data class Degrade(val reason: DegradeReason) : ConsentDecision
}
```

## Do NOT put in the contract
Permission strings, request codes, result launchers, "should show
rationale" platform calls, settings screen navigation details.

## Notes (version-specific, maintained by infrastructure)
- Notifications became consent-protected in Android 13.
- Nearby-device (Bluetooth) consent replaced location-based scanning consent in Android 12.
