# Navigation component (Fragments)

## Setup
- Single Activity hosting a `NavHostFragment`:
```xml
<androidx.fragment.app.FragmentContainerView
    android:id="@+id/nav_host"
    android:name="androidx.navigation.fragment.NavHostFragment"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    app:defaultNavHost="true"
    app:navGraph="@navigation/nav_main" />
```
- Obtain the controller from the host, not from the view in `onCreate`:
```kotlin
val navController = (supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment).navController
```
- Dependencies: `navigation-fragment-ktx`, `navigation-ui-ktx`; Safe Args
  Gradle plugin (`androidx.navigation.safeargs.kotlin`) for type-safe arguments.

## Graph (`res/navigation/nav_main.xml`)
```xml
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_main"
    app:startDestination="@id/cartFragment">

    <fragment
        android:id="@+id/cartFragment"
        android:name="com.example.cart.CartFragment"
        android:label="@string/cart_title">
        <action
            android:id="@+id/action_cart_to_checkout"
            app:destination="@id/checkoutFragment" />
    </fragment>

    <fragment
        android:id="@+id/checkoutFragment"
        android:name="com.example.checkout.CheckoutFragment"
        android:label="@string/checkout_title">
        <argument android:name="orderId" app:argType="string" />
        <deepLink app:uri="myapp://checkout/{orderId}" />
    </fragment>
</navigation>
```
Rules:
- One graph per feature as a nested graph (`<include app:graph=...>` or
  `<navigation>` element); the main graph composes feature graphs.
- Destinations referenced by action ids; avoid navigating by destination
  ids across features.
- Pass **only ids and small primitives** as arguments; the destination
  loads its data. Never pass domain objects or large Parcelables.
- Pop behaviour declared on actions (`app:popUpTo`, `app:popUpToInclusive`,
  `app:launchSingleTop`) rather than manual back stack manipulation.
- Dialogs and bottom sheets as `<dialog>` destinations.

## Navigating
```kotlin
// From a Fragment, triggered by a ViewModel effect
private fun handle(effect: CartEffect) = when (effect) {
    is CartEffect.GoToCheckout ->
        findNavController().navigate(CartFragmentDirections.actionCartToCheckout(effect.orderId.value))
    // ...
}

// Receiving arguments
private val args: CheckoutFragmentArgs by navArgs()          // in the Fragment
val orderId: String = savedStateHandle["orderId"]!!          // in the ViewModel
```
Rules:
- ViewModels never hold a `NavController`. They emit navigation effects;
  the Fragment performs the navigation.
- Results back to a previous destination via
  `previousBackStackEntry?.savedStateHandle?.set(key, value)` and observe
  on `currentBackStackEntry?.savedStateHandle?.getStateFlow(key, default)`.
- Guard against double navigation from fast taps (navigate from
  effects, or check `currentDestination?.id` before navigating).

## Bottom navigation and app bar
```kotlin
binding.bottomNav.setupWithNavController(navController)
val appBarConfig = AppBarConfiguration(setOf(R.id.homeFragment, R.id.cartFragment, R.id.profileFragment))
binding.toolbar.setupWithNavController(navController, appBarConfig)
```
- Menu item ids must equal destination ids for `setupWithNavController`.
- Top-level destinations listed in `AppBarConfiguration` so they show no
  Up arrow. Multiple back stacks per tab are supported by NavigationUI.

## Deep links
- Declare in the graph (`<deepLink>`) and add `<nav-graph android:value="@navigation/nav_main" />`
  to the Activity in the manifest.
- Validate deep link arguments in the destination ViewModel; treat them
  as untrusted input.

## Testing
- `TestNavHostController` with `launchFragmentInContainer` to assert the
  current destination and arguments after an action.
