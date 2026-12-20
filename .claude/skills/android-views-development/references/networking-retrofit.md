# Networking with Retrofit and OkHttp

Retrofit services are network adapters. DTOs mirror the API; mappers
convert them to domain types; external models never enter the domain.

## Setup
- Dependencies: `retrofit`, a converter matching the project's
  serialization library (kotlinx.serialization by default, or Moshi),
  `okhttp`, `logging-interceptor` (debug only), `mockwebserver` for tests.
- One `OkHttpClient` and one `Retrofit` per base URL, provided as DI singletons.

```kotlin
@Provides @Singleton
fun okHttp(authInterceptor: AuthInterceptor): OkHttpClient =
    OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .apply { if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().setLevel(BODY)) }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

@Provides @Singleton
fun retrofit(client: OkHttpClient, json: Json): Retrofit =
    Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

@Provides @Singleton
fun json() = Json { ignoreUnknownKeys = true; explicitNulls = false }
```
Rules:
- Base URLs and keys from build config, never hard-coded in services.
- Logging at `BODY` level only in debug builds; never log tokens or
  personal data (redact headers with `redactHeader`).
- `ignoreUnknownKeys = true` so additive API changes do not crash the app.

## Service interfaces
```kotlin
interface PricingApi {
    @GET("discounts/{code}")
    suspend fun discount(@Path("code") code: String): DiscountDto

    @POST("orders/{id}/discount")
    suspend fun applyDiscount(@Path("id") orderId: String, @Body body: ApplyDiscountRequest): Response<OrderDto>
}

@Serializable
data class DiscountDto(
    val code: String,
    @SerialName("percent_off") val percentOff: Int? = null,
    @SerialName("valid_until") val validUntil: String? = null,
)
```
Rules:
- `suspend` functions; no `Call<T>` or RxJava unless the project uses them.
- Return the body type directly when any non-2xx is an error; return
  `Response<T>` when status codes carry meaning (404 = not found, 409 = conflict).
- DTO fields nullable unless the API guarantees them; validate during mapping.
- DTOs are data-layer types, named `...Dto` / `...Request`.

## Data source and error mapping
```kotlin
class RemotePricingDataSource @Inject constructor(
    private val api: PricingApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend fun discount(code: DiscountCode): Result<Discount> = withContext(io) {
        apiCall { api.discount(code.value) }.mapCatching { it.toDomain() }
    }
}

suspend inline fun <T> apiCall(crossinline block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        Result.failure(when (e.code()) {
            401 -> RemoteError.Unauthorized
            404 -> RemoteError.NotFound
            in 500..599 -> RemoteError.Server(e.code())
            else -> RemoteError.Http(e.code())
        })
    } catch (e: IOException) {
        Result.failure(RemoteError.Network)
    } catch (e: SerializationException) {
        Result.failure(RemoteError.InvalidResponse)
    }
```
Rules:
- One place maps transport failures to typed errors; repositories map
  those to domain outcomes where the domain cares (e.g. NotFound ->
  `DiscountNotFound`).
- Always rethrow `CancellationException`.
- Mapping DTO -> domain validates and fails with `InvalidResponse`
  instead of producing invalid domain objects.

## Interceptors and auth
- `Interceptor` for headers common to all calls (auth token, locale,
  app version). Token refresh with an OkHttp `Authenticator` (handles
  401 and retries once with a new token); synchronise refreshes.
- No business logic in interceptors.

## Offline-first (when the feature needs it)
- Room is the single source of truth; the UI observes Room `Flow`s.
- Network refresh writes into Room; it never feeds the UI directly.
- Pending writes are queued and synced by WorkManager (see workmanager.md).

## Testing
- `MockWebServer` tests for each service: request path/method/body,
  parsing of real JSON samples (stored as test resources), and error
  codes -> typed errors.
- Mapper unit tests for DTO -> domain, including missing and invalid fields.
- Application/domain tests use fakes for the repository/gateway port,
  never MockWebServer.
