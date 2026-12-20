# Storage and persistence

## What the application can ask for
- **Persist domain data** (aggregates, records) and query it -> repositories.
- **Small settings/preferences** (key-value, user choices, flags).
- **Files** owned by the app (exports, cached media, documents).
- **Secrets** (tokens, keys) kept encrypted.
- **User-chosen files** outside the app (via external-apps pickers).

## Semantics
- App-private data is **not visible to other apps** and is deleted when
  the app is uninstalled or the user clears app data.
- Data may be included in **device backups** and restored to a new
  device; secrets usually must not be (rules must cope with missing secrets).
- Writes can fail (disk full); reads can find nothing (first launch,
  cleared data).
- Observing data changes is possible (stream of current state).

## Delivery
- Read/write: **one-shot** (`suspend`).
- Observe: **stream** with initial value.

## Availability
Always available; free space varies.

## Consent
None for app-private storage. Shared media/files need consent or a
user-driven picker (preferred).

## Lifecycle and background
Available at any time the app process runs, including background work.

## Failure modes
Storage full, data missing after clear/reinstall, data migrated from an
older app version, secret lost after restore to another device.

## Cost
Low; large files consume user storage (clean up caches).

## Contract sketch
```kotlin
interface OrderRepository {                      // one per aggregate root (see DDD skill)
    suspend fun byId(id: OrderId): Order?
    suspend fun save(order: Order)
    fun observe(id: OrderId): Flow<Order?>
}

interface UserSettings {
    fun reminderPreferences(): Flow<ReminderPreferences>
    suspend fun update(prefs: ReminderPreferences)
}

interface SecretStore {
    suspend fun read(key: SecretKey): Secret?    // null after reinstall/restore is a normal case
    suspend fun write(key: SecretKey, secret: Secret)
    suspend fun delete(key: SecretKey)
}
```

## Do NOT put in the contract
Databases, tables, SQL, file paths, preference file names, encryption
algorithms, serialization formats.

## Notes (version-specific, maintained by infrastructure)
-
