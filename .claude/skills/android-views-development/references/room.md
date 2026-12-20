# Room

Room is a persistence adapter. Entities and DAOs are data-layer types;
repositories map them to domain types.

## Setup
- Dependencies: `room-runtime`, `room-ktx`, `room-compiler` via **KSP**;
  `room-testing` for migration tests.
- Export the schema and commit it:
```kotlin
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
```

## Entities
```kotlin
@Entity(
    tableName = "order_lines",
    foreignKeys = [ForeignKey(
        entity = OrderEntity::class,
        parentColumns = ["id"], childColumns = ["order_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("order_id")],
)
data class OrderLineEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "order_id") val orderId: String,
    @ColumnInfo(name = "product_id") val productId: String,
    val quantity: Int,
    @ColumnInfo(name = "unit_price_minor") val unitPriceMinor: Long,
    val currency: String,
)
```
Rules:
- Entities are flat persistence models, separate from domain classes.
  Never annotate domain classes with Room annotations.
- Explicit `tableName` and `@ColumnInfo(name = ...)` in snake_case so
  Kotlin renames do not change the schema.
- Money as minor units (`Long`) plus currency; never `Double`.
- Index every foreign key column.
- Relations: `@Embedded` + `@Relation` in a separate result class
  (`OrderWithLines`), not in the entity.
- `TypeConverter`s only for simple value types (Instant <-> Long,
  enum <-> String). Do not serialize whole objects into a column.

## DAOs
```kotlin
@Dao
interface OrderDao {
    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeOrder(id: String): Flow<OrderWithLines?>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun orderById(id: String): OrderWithLines?

    @Upsert
    suspend fun upsertOrder(order: OrderEntity)

    @Upsert
    suspend fun upsertLines(lines: List<OrderLineEntity>)

    @Query("DELETE FROM order_lines WHERE order_id = :orderId")
    suspend fun deleteLines(orderId: String)

    @Transaction
    suspend fun replaceOrder(order: OrderEntity, lines: List<OrderLineEntity>) {
        upsertOrder(order)
        deleteLines(order.id)
        upsertLines(lines)
    }
}
```
Rules:
- One-shot reads/writes are `suspend`; observable reads return `Flow`.
  Room makes both main-safe.
- `@Transaction` for multi-table reads (`@Relation`) and for
  multi-statement writes that must be atomic (saving an aggregate).
- Return nullable or empty results; do not throw for "not found".
- Keep SQL in DAOs; no raw queries built from user input.

## Repository adapter
```kotlin
class RoomOrderRepository @Inject constructor(
    private val dao: OrderDao,
) : OrderRepository {
    override suspend fun byId(id: OrderId): Order? = dao.orderById(id.value)?.toDomain()
    override suspend fun save(order: Order) {
        val (entity, lines) = order.toEntities()
        dao.replaceOrder(entity, lines)
    }
}
```
- Mapping functions (`toDomain()`, `toEntities()`) live in the data
  layer next to the entities. Reconstitute aggregates through a domain
  factory designed for loading persisted state, so invariants hold.
- One repository per aggregate root; it saves/loads the whole aggregate.

## Database and migrations
```kotlin
@Database(entities = [OrderEntity::class, OrderLineEntity::class], version = 3, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao
}

Room.databaseBuilder(context, AppDatabase::class.java, "app.db")
    .addMigrations(MIGRATION_2_3)
    .build()
```
Rules:
- Increase `version` on every schema change and provide a migration.
  Prefer `@AutoMigration(from = 2, to = 3)` when Room can infer it (with
  `AutoMigrationSpec` for renames/deletes); manual `Migration` otherwise.
- `fallbackToDestructiveMigration()` only for caches that can be
  rebuilt, never for user data, and only deliberately.
- Single database instance provided as a singleton via DI.

## Testing
- DAO tests: in-memory database (`Room.inMemoryDatabaseBuilder`) with
  Robolectric or instrumented tests; test queries, relations and
  transactions.
- Migration tests: `MigrationTestHelper` with the exported schemas;
  test every migration path that exists in the wild.
- Repositories: test mapping both ways; domain/application tests use a
  fake repository instead of Room.
