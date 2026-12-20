# User presence verification (biometrics, device credential)

## What the application can ask for
- **Confirm the user is present** before a sensitive action (view
  sensitive data, confirm a payment, unlock a vault).
- Whether **strong** verification (fingerprint/face of sufficient
  security, or device PIN/pattern/password) is available.

## Semantics
- Verification classes: **strong biometric**, **weak biometric**,
  **device credential** (PIN/pattern/password). Security-relevant rules
  should require strong biometric or device credential.
- The result is pass/fail/cancelled; the app never receives biometric data.
- Verification can be tied to unlocking a stored secret.

## Delivery
**One-shot**, requires UI (the presentation layer shows the system prompt).
The application decides *when* verification is required and reacts to
the outcome.

## Availability
- No biometric hardware -> fall back to device credential.
- Hardware present but nothing enrolled -> `TemporarilyUnavailable`
  (user can enroll).
- No device lock set at all -> verification impossible; decide policy.

## Consent
None separate; the user interacts with the prompt.

## Lifecycle and background
Foreground only.

## Failure modes
Cancelled by user, too many attempts (temporarily locked out), not
enrolled, hardware unavailable, enrollment changed (stored secrets
tied to biometrics may become invalid).

## Cost
User friction: require it only for actions that need it, and remember
successful verification for a short, rule-defined period if acceptable.

## Contract sketch
```kotlin
enum class VerificationStrength { Strong, StrongOrDeviceCredential }

interface PresenceVerification {
    suspend fun status(strength: VerificationStrength): CapabilityStatus
}

// Application decides; presentation performs and reports back
sealed interface VerificationOutcome {
    data object Verified : VerificationOutcome
    data object Cancelled : VerificationOutcome
    data object LockedOut : VerificationOutcome
    data object NotAvailable : VerificationOutcome
}
```

## Do NOT put in the contract
Biometric prompt classes, authenticator constants, crypto objects,
keystore details.

## Notes (version-specific, maintained by infrastructure)
-
