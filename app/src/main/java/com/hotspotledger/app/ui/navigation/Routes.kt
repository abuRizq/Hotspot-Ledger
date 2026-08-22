package com.hotspotledger.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wallet
import com.hotspotledger.app.R
import kotlinx.serialization.Serializable

/**
 * Type-safe navigation routes.
 *
 * Navigation used to be a set of enums held as mutable fields on the ViewModel and
 * dispatched through one large `when`. That arrangement had no back stack at all: there
 * was no `BackHandler` anywhere in the app, so the system back button quit from every
 * screen, and the detail overlay painted itself over the tab bar with a single chevron as
 * the only way out.
 *
 * With `@Serializable` route objects the arguments are checked at compile time, the back
 * stack is real, and state survives process death through SavedStateHandle.
 */

// ---- top-level destinations -------------------------------------------------

@Serializable data object HomeRoute
@Serializable data object ActivityRoute
@Serializable data object CardsRoute
@Serializable data object MoneyRoute
@Serializable data object MoreRoute

// ---- detail / secondary destinations ----------------------------------------

@Serializable data object ReportsRoute
@Serializable data object NetworkReportRoute
@Serializable data class ResellerDetailRoute(val resellerId: String)
@Serializable data class AccountDetailRoute(val accountId: String)
@Serializable data class StatementRoute(val counterparty: String? = null)
@Serializable data object PartnersRoute
@Serializable data object MethodsRoute
@Serializable data object AccountsRoute
@Serializable data object CategoriesRoute
@Serializable data object AssetSalesRoute
@Serializable data class DebtDetailRoute(val counterparty: String, val direction: String)
@Serializable data object BankImportRoute
@Serializable data object SettingsRoute
@Serializable data object OnboardingRoute

/**
 * The bottom bar.
 *
 * Five tabs rather than four. The register — the most useful screen in the app — used to
 * be buried as a segment inside Cards, and the Money tab carried a six-wide segment row.
 * Promoting Activity and moving the low-frequency destinations (payment methods, virtual
 * accounts) into More brings that row down to four.
 */
enum class TopLevelDestination(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val route: Any,
) {
    HOME(R.string.nav_home, Lucide.House, HomeRoute),
    ACTIVITY(R.string.nav_activity, Lucide.ArrowLeftRight, ActivityRoute),
    CARDS(R.string.nav_cards, Lucide.CreditCard, CardsRoute),
    MONEY(R.string.nav_money, Lucide.Wallet, MoneyRoute),
    MORE(R.string.nav_more, Lucide.Ellipsis, MoreRoute),
}
