# External apps and system UI (share, open, pick)

## What the application can ask for
- **Share** content (text, link, file) with another app chosen by the user.
- **Open** a web link, map location, phone number, email draft, or app
  settings page.
- **Pick** content chosen by the user: a file/document, photo/video, a contact.
- **Create/save** a document at a location the user chooses.

## Semantics
- The user stays in control: they choose the target app or the item.
- Results are **opaque references** to the chosen content (readable
  for a limited time/scope), not unrestricted access.
- There may be **no app** able to handle a request (no browser, no email app).

## Delivery
**One-shot with UI**, performed by the presentation layer; the
application receives the outcome (chosen item, cancelled, no handler).

## Availability
Depends on installed apps; system pickers are always present on
standard devices.

## Consent
None for pickers and sharing (user action is the consent). Reading all
media or contacts without a picker requires consent - prefer pickers.

## Lifecycle and background
Foreground only (requires the user).

## Failure modes
Cancelled, no app can handle the request, chosen content unreadable or
too large.

## Cost
Negligible.

## Contract sketch
```kotlin
// The application decides what to share/open/pick; presentation executes.
sealed interface ExternalRequest {
    data class Share(val content: ShareContent) : ExternalRequest
    data class OpenLink(val url: WebLink) : ExternalRequest
    data class PickDocument(val types: Set<DocumentType>) : ExternalRequest
    data object PickContact : ExternalRequest
}
sealed interface ExternalOutcome {
    data class Picked(val item: ContentRef) : ExternalOutcome
    data object Done : ExternalOutcome
    data object Cancelled : ExternalOutcome
    data object NoHandler : ExternalOutcome
}

interface ContentReader {                  // read a picked item through infrastructure
    suspend fun read(item: ContentRef): ReadResult
}
```

## Do NOT put in the contract
Intents, actions, MIME handling details, URIs, content resolvers,
activity result contracts.

## Notes (version-specific, maintained by infrastructure)
-
