# Presentation: ViewModel, Fragments, ViewBinding

## ViewModel and UI state
```kotlin
@HiltViewModel
class CartViewModel @Inject constructor(
    private val applyDiscount: ApplyDiscountUseCase,
    private val observeCart: ObserveCartUseCase,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CartUiState>(CartUiState.Loading)
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val _effects = Channel<CartEffect>(Channel.BUFFERED)
    val effects: Flow<CartEffect> = _effects.receiveAsFlow()

    init {
        observeCart()
            .onEach { cart -> _uiState.value = CartUiState.Content(cart.toUi()) }
            .catch { _uiState.value = CartUiState.Error(UiText.res(R.string.error_generic)) }
            .launchIn(viewModelScope)
    }

    fun onApplyDiscount(code: String) = viewModelScope.launch {
        when (val result = applyDiscount(code)) {
            ApplyDiscountResult.Applied -> _effects.send(CartEffect.ShowMessage(R.string.cart_discount_applied))
            ApplyDiscountResult.Expired -> _effects.send(CartEffect.ShowMessage(R.string.cart_discount_expired))
            // ...
        }
    }
}

sealed interface CartUiState {
    data object Loading : CartUiState
    data class Content(val cart: CartUi) : CartUiState
    data class Error(val message: UiText) : CartUiState
}
```
Rules:
- One `StateFlow<UiState>` per screen, modeled as a sealed type or an
  immutable data class. The Fragment renders state; it does not hold it.
- One-off events (navigation, snackbar) through a `Channel` exposed as
  `Flow`, not inside the state.
- UI models (`CartUi`) are mapped from domain types in the ViewModel or
  a mapper; Fragments never see domain entities' internals or DTOs.
- `SavedStateHandle` for small state that must survive process death
  (ids, query text). Navigation arguments are read from it too.
- No `Context`, `View`, `Fragment` or `Resources` references in
  ViewModels. Use `UiText` / string resource ids for text.
- Use `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`
  when exposing a transformed upstream Flow.

## Fragment with ViewBinding
```kotlin
@AndroidEntryPoint
class CartFragment : Fragment(R.layout.fragment_cart) {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CartViewModel by viewModels()
    private val adapter = CartLinesAdapter(onRemove = { viewModel.onRemove(it) })

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentCartBinding.bind(view)
        binding.rvCartItems.adapter = adapter
        binding.btnCartApplyDiscount.setOnClickListener {
            viewModel.onApplyDiscount(binding.etCartDiscount.text.toString())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::render) }
                launch { viewModel.effects.collect(::handle) }
            }
        }
    }

    private fun render(state: CartUiState) = with(binding) {
        progress.isVisible = state is CartUiState.Loading
        groupContent.isVisible = state is CartUiState.Content
        errorView.isVisible = state is CartUiState.Error
        if (state is CartUiState.Content) adapter.submitList(state.cart.lines)
    }

    override fun onDestroyView() {
        binding.rvCartItems.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
```
Rules:
- ViewBinding (not `findViewById`, not synthetics). DataBinding only if
  the project already uses it.
- Clear the binding (and RecyclerView adapter) in `onDestroyView`; the
  Fragment outlives its view.
- Collect with `viewLifecycleOwner` + `repeatOnLifecycle(STARTED)`;
  never `lifecycleScope.launchWhenStarted` or collecting with the
  Fragment's own lifecycle.
- `render(state)` is idempotent: it fully sets the UI for a given state.
- Fragments contain no business logic: listeners forward user intent to
  the ViewModel.
- Shared state between Fragments: an activity- or nav-graph-scoped
  ViewModel (`by activityViewModels()` / `by hiltNavGraphViewModels(R.id.graph)`).

## Lists
- `RecyclerView` + `ListAdapter` + `DiffUtil.ItemCallback` with stable
  identity in `areItemsTheSame` and full equality in `areContentsTheSame`.
- Item click callbacks passed into the adapter as lambdas.
- Each view holder binds from an immutable UI model; no logic in `onBind`.

## Activities
- Single-Activity app with a `NavHostFragment` (see navigation.md).
- Edge-to-edge: `enableEdgeToEdge()` and apply window insets to the
  views the design spec names (`ViewCompat.setOnApplyWindowInsetsListener`).
- Runtime permissions with `registerForActivityResult(RequestPermission())`
  from Fragments/Activities; ViewModels only receive the outcome.

## Testing notes
- ViewModels: JVM unit tests with Main dispatcher replacement and Turbine.
- Fragments: Robolectric or instrumented tests with `launchFragmentInContainer`
  (fragment-testing) and fakes injected via DI test modules.
