package com.hotspotledger.app.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.hotspotledger.app.LedgerApp
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.TxSource
import com.hotspotledger.app.data.todayIso
import com.hotspotledger.app.ui.LedgerUiState
import com.hotspotledger.app.ui.LedgerViewModel
import com.hotspotledger.app.ui.components.ErrorState
import com.hotspotledger.app.ui.components.LoadingState
import com.hotspotledger.app.ui.forms.AssetSaleForm
import com.hotspotledger.app.ui.forms.CardTxForm
import com.hotspotledger.app.ui.forms.DebtForm
import com.hotspotledger.app.ui.screens.AccountDetailScreen
import com.hotspotledger.app.ui.screens.ActivityBarActions
import com.hotspotledger.app.ui.screens.ActivityScreen
import com.hotspotledger.app.ui.screens.AssetSalesScreen
import com.hotspotledger.app.ui.screens.CardsScreen
import com.hotspotledger.app.ui.screens.CategoriesScreen
import com.hotspotledger.app.ui.screens.DebtDetailScreen
import com.hotspotledger.app.ui.screens.HomeScreen
import com.hotspotledger.app.ui.screens.MoneyScreen
import com.hotspotledger.app.ui.screens.MoreMenuEntry
import com.hotspotledger.app.ui.screens.MoreMenuScreen
import com.hotspotledger.app.ui.screens.OnboardingScreen
import com.hotspotledger.app.ui.screens.PartnersScreen
import com.hotspotledger.app.ui.screens.PaymentMethodsScreen
import com.hotspotledger.app.ui.screens.ReportsScreen
import com.hotspotledger.app.ui.screens.rememberActivityPanels
import com.hotspotledger.app.ui.screens.ResellerDetailScreen
import com.hotspotledger.app.ui.screens.SettingsScreen
import com.hotspotledger.app.ui.screens.StatementScreen
import com.hotspotledger.app.ui.screens.VirtualAccountsScreen
import com.hotspotledger.app.ui.sheets.SheetRequest
import com.hotspotledger.app.ui.sheets.SheetRouter

/**
 * The navigation graph.
 *
 * Every destination here is a real back-stack entry, which is the substantive change from
 * the old enum-and-`when` arrangement: system back now works everywhere, detail screens can
 * be left by the gesture as well as the arrow, and the tab you return to is the tab you left.
 */
@Composable
fun LedgerNavHost(
    viewModel: LedgerViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val undoLabel = stringResource(R.string.action_undo)

    // One-shot messages, including the undo affordance that replaces the old hand-drawn
    // toast pinned 76dp above the bottom of the screen.
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = context.getString(message.messageRes),
                actionLabel = if (message.undo != null) undoLabel else null,
                duration = if (message.undo != null) SnackbarDuration.Long else SnackbarDuration.Short,
                withDismissAction = message.undo == null,
            )
            if (result == SnackbarResult.ActionPerformed) {
                message.undo?.let(viewModel::runUndo)
            }
        }
    }

    when (val s = uiState) {
        is LedgerUiState.Loading -> LoadingState(modifier)

        is LedgerUiState.Error -> ErrorState(modifier = modifier)

        is LedgerUiState.Content -> LedgerContent(
            state = s.state,
            viewModel = viewModel,
            navController = navController,
            snackbarHostState = snackbarHostState,
            modifier = modifier,
        )
    }
}

@Composable
private fun LedgerContent(
    state: LedgerState,
    viewModel: LedgerViewModel,
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTop = TopLevelDestination.entries.firstOrNull { destination ->
        backStackEntry?.destination?.hierarchy?.any { navDestination ->
            when (destination) {
                TopLevelDestination.HOME -> navDestination.hasRoute(HomeRoute::class)
                TopLevelDestination.ACTIVITY -> navDestination.hasRoute(ActivityRoute::class)
                TopLevelDestination.CARDS -> navDestination.hasRoute(CardsRoute::class)
                TopLevelDestination.MONEY -> navDestination.hasRoute(MoneyRoute::class)
                TopLevelDestination.MORE -> navDestination.hasRoute(MoreRoute::class)
            }
        } == true
    }

    // The single sheet slot. Which form is open is state, not a route: a sheet is a modal
    // over the current screen, not a place you can navigate back into.
    var sheet by remember { mutableStateOf<SheetRequest?>(null) }

    val app = LocalContext.current.applicationContext as LedgerApp
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let { viewModel.exportBackup(context.contentResolver, it) } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.importBackup(context.contentResolver, it) } }

    // A brand-new ledger goes to onboarding rather than to a wall of zeroes.
    val isEmpty = state.packages.isEmpty() &&
        state.rawCardTx.isEmpty() &&
        state.rawExpenses.isEmpty()

    LedgerNavigationSuite(
        currentDestination = currentTop,
        onNavigate = { destination ->
            navController.navigate(destination.route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = if (isEmpty) OnboardingRoute else HomeRoute,
            modifier = modifier,
        ) {
            composable<OnboardingRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.app_name),
                    snackbarHostState = snackbarHostState,
                ) { padding ->
                    OnboardingScreen(
                        contentPadding = padding,
                        onAddPackage = { sheet = SheetRequest.NewPackage },
                        onLoadSample = { viewModel.seedSampleData(app.database) },
                        onRestoreBackup = { importLauncher.launch(arrayOf("application/json")) },
                    )
                }
            }

            composable<HomeRoute> {
                // No app bar: the ink hero is this screen's header, and it carries the
                // wordmark and the search / settings actions itself.
                LedgerScreenScaffold(
                    title = null,
                    snackbarHostState = snackbarHostState,
                    onAdd = { sheet = SheetRequest.NewCardTx },
                ) { padding ->
                    HomeScreen(
                        state = state,
                        contentPadding = padding,
                        onOpenActivity = { navController.navigate(ActivityRoute) },
                        onOpenReports = { navController.navigate(ReportsRoute) },
                        onOpenDebts = { navController.navigate(MoneyRoute) },
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                    )
                }
            }

            composable<ReportsRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_reports),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    ReportsScreen(state = state, contentPadding = padding)
                }
            }

            composable<ActivityRoute> {
                val result by viewModel.registerResult.collectAsStateWithLifecycle()
                val query by viewModel.registerQuery.collectAsStateWithLifecycle()
                // Held here because the toggles live in the app bar, which this scaffold
                // owns, while the panels they open are drawn by the screen inside it.
                val panels = rememberActivityPanels()
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_activity),
                    snackbarHostState = snackbarHostState,
                    onAdd = { sheet = SheetRequest.NewCardTx },
                    actions = {
                        ActivityBarActions(
                            panels = panels,
                            query = query,
                            onQueryChange = viewModel::setRegisterQuery,
                        )
                    },
                ) { padding ->
                    ActivityScreen(
                        state = state,
                        result = result,
                        query = query,
                        panels = panels,
                        contentPadding = padding,
                        onQueryChange = viewModel::setRegisterQuery,
                        onClearFilters = viewModel::clearRegisterFilters,
                        onEditRow = { row -> sheet = row.toEditRequest() },
                        onDeleteRow = { row -> viewModel.deleteRegisterRow(row) },
                    )
                }
            }

            composable<CardsRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.nav_cards),
                    snackbarHostState = snackbarHostState,
                    onAdd = { sheet = SheetRequest.NewPackage },
                ) { padding ->
                    CardsScreen(
                        state = state,
                        contentPadding = padding,
                        onOpenReseller = { navController.navigate(ResellerDetailRoute(it)) },
                        onEditPackage = { sheet = SheetRequest.EditPackage(it.id) },
                        onDeletePackage = viewModel::deletePackage,
                        onEditReseller = { sheet = SheetRequest.EditReseller(it.id) },
                        onDeleteReseller = viewModel::deleteReseller,
                        onEditNetwork = { sheet = SheetRequest.EditNetwork(it.id) },
                        onDeleteNetwork = viewModel::deleteNetwork,
                    )
                }
            }

            composable<MoneyRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.nav_money),
                    snackbarHostState = snackbarHostState,
                    onAdd = { sheet = SheetRequest.NewExpense },
                ) { padding ->
                    MoneyScreen(
                        state = state,
                        contentPadding = padding,
                        onEditExpense = { sheet = SheetRequest.EditExpense(it.id) },
                        onDeleteExpense = viewModel::deleteExpense,
                        onEditPurchase = { sheet = SheetRequest.EditPurchase(it.id) },
                        onDeletePurchase = viewModel::deletePurchase,
                        onEditAsset = { sheet = SheetRequest.EditAsset(it.id) },
                        onDeleteAsset = viewModel::deleteAsset,
                        onSellAsset = { asset ->
                            sheet = SheetRequest.SellAsset(
                                AssetSaleForm(
                                    assetId = asset.id,
                                    assetName = asset.name,
                                    availableQty = asset.qty,
                                ),
                            )
                        },
                        onOpenAssetSales = { navController.navigate(AssetSalesRoute) },
                        onSettleDebt = { row, dir ->
                            sheet = SheetRequest.NewDebt(
                                DebtForm(
                                    direction = dir,
                                    action = "settle",
                                    counterparty = row.counterparty,
                                    amount = row.balance.toLong().toString(),
                                ),
                            )
                        },
                        onOpenDebt = { row, dir ->
                            navController.navigate(DebtDetailRoute(row.counterparty, dir))
                        },
                    )
                }
            }

            composable<MoreRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.nav_more),
                    snackbarHostState = snackbarHostState,
                ) { padding ->
                    MoreMenuScreen(
                        entries = listOf(
                            MoreMenuEntry(R.string.title_reports) {
                                navController.navigate(ReportsRoute)
                            },
                            MoreMenuEntry(R.string.title_partners) {
                                navController.navigate(PartnersRoute)
                            },
                            MoreMenuEntry(R.string.title_statement) {
                                navController.navigate(StatementRoute())
                            },
                            MoreMenuEntry(R.string.title_accounts) {
                                navController.navigate(AccountsRoute)
                            },
                            MoreMenuEntry(R.string.title_methods) {
                                navController.navigate(MethodsRoute)
                            },
                            MoreMenuEntry(R.string.title_categories) {
                                navController.navigate(CategoriesRoute)
                            },
                            MoreMenuEntry(R.string.title_asset_sales) {
                                navController.navigate(AssetSalesRoute)
                            },
                            MoreMenuEntry(R.string.title_settings) {
                                navController.navigate(SettingsRoute)
                            },
                        ),
                        contentPadding = padding,
                    )
                }
            }

            composable<PartnersRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_partners),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                    onAdd = { sheet = SheetRequest.NewPartner },
                ) { padding ->
                    PartnersScreen(
                        state = state,
                        contentPadding = padding,
                        onToggleActive = { viewModel.setPartnerActive(it.id, !it.active) },
                        onEdit = { sheet = SheetRequest.EditPartner(it.id) },
                        onDelete = viewModel::deletePartner,
                    )
                }
            }

            composable<StatementRoute> { entry ->
                val route = entry.toRoute<StatementRoute>()
                var selected by remember { mutableStateOf(route.counterparty) }
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_statement),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    StatementScreen(
                        state = state,
                        selected = selected,
                        contentPadding = padding,
                        onSelect = { selected = it },
                    )
                }
            }

            composable<MethodsRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_methods),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                    onAdd = { sheet = SheetRequest.NewPaymentMethod },
                ) { padding ->
                    PaymentMethodsScreen(
                        state = state,
                        contentPadding = padding,
                        onEdit = { id, _, _ -> sheet = SheetRequest.EditPaymentMethod(id) },
                        onDelete = viewModel::deletePaymentMethod,
                    )
                }
            }

            composable<AccountsRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_accounts),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                    onAdd = { sheet = SheetRequest.NewVirtualAccount },
                ) { padding ->
                    VirtualAccountsScreen(
                        state = state,
                        contentPadding = padding,
                        onOpen = { navController.navigate(AccountDetailRoute(it)) },
                        onEdit = { sheet = SheetRequest.EditVirtualAccount(it.id) },
                        onDelete = viewModel::deleteVirtualAccount,
                    )
                }
            }

            composable<CategoriesRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_categories),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                    onAdd = { sheet = SheetRequest.NewCategory },
                ) { padding ->
                    CategoriesScreen(
                        state = state,
                        contentPadding = padding,
                        onEdit = { sheet = SheetRequest.EditCategory(it.id) },
                        onArchive = viewModel::archiveCategory,
                        onUnarchive = viewModel::unarchiveCategory,
                    )
                }
            }

            composable<AssetSalesRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_asset_sales),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    AssetSalesScreen(
                        state = state,
                        contentPadding = padding,
                        onDelete = viewModel::deleteAssetSale,
                    )
                }
            }

            composable<SettingsRoute> {
                LedgerScreenScaffold(
                    title = stringResource(R.string.title_settings),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    SettingsScreen(
                        state = state,
                        contentPadding = padding,
                        onCurrencyChange = viewModel::setCurrency,
                        onExport = {
                            exportLauncher.launch("hotspot-ledger-backup-${todayIso()}.json")
                        },
                        onImport = { importLauncher.launch(arrayOf("application/json")) },
                    )
                }
            }

            composable<ResellerDetailRoute> { entry ->
                val route = entry.toRoute<ResellerDetailRoute>()
                val name = state.resellers.firstOrNull { it.id == route.resellerId }?.name.orEmpty()
                LedgerScreenScaffold(
                    title = name,
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    ResellerDetailScreen(
                        state = state,
                        resellerId = route.resellerId,
                        contentPadding = padding,
                        onAddOverride = {
                            sheet = SheetRequest.NewResellerOverride(route.resellerId)
                        },
                        onDeleteOverride = { packageId ->
                            viewModel.deleteResellerOverride(route.resellerId, packageId)
                        },
                    )
                }
            }

            composable<AccountDetailRoute> { entry ->
                val route = entry.toRoute<AccountDetailRoute>()
                val account = state.accounts.firstOrNull { it.id == route.accountId }
                LedgerScreenScaffold(
                    title = account?.name.orEmpty(),
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    if (account != null) {
                        AccountDetailScreen(
                            account = account,
                            currency = state.currency,
                            contentPadding = padding,
                            onAllocate = {
                                sheet = SheetRequest.MoveAccount(route.accountId, "allocate")
                            },
                            onReturn = {
                                sheet = SheetRequest.MoveAccount(route.accountId, "return")
                            },
                            onTransfer = {
                                sheet = SheetRequest.MoveAccount(route.accountId, "transfer")
                            },
                        )
                    }
                }
            }

            composable<DebtDetailRoute> { entry ->
                val route = entry.toRoute<DebtDetailRoute>()
                LedgerScreenScaffold(
                    title = route.counterparty,
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.navigateUp() },
                ) { padding ->
                    DebtDetailScreen(
                        state = state,
                        counterparty = route.counterparty,
                        direction = route.direction,
                        contentPadding = padding,
                        onSettle = {
                            sheet = SheetRequest.NewDebt(
                                DebtForm(
                                    direction = route.direction,
                                    action = "settle",
                                    counterparty = route.counterparty,
                                ),
                            )
                        },
                        onEditDebt = { sheet = SheetRequest.EditDebt(it) },
                        onDeleteDebt = viewModel::deleteDebt,
                    )
                }
            }
        }
    }

    sheet?.let { request ->
        SheetRouter(
            request = request,
            state = state,
            viewModel = viewModel,
            onDismiss = { sheet = null },
        )
    }
}

/**
 * Routes a register row to the sheet that owns its source table.
 *
 * The three sources that return null here are the three `TxSource.isEditable` reports as
 * uneditable, and the register only offers the action for rows where it is true — so this
 * returning null is a belt-and-braces case rather than one a user can reach.
 */
private fun com.hotspotledger.app.data.RegisterRow.toEditRequest(): SheetRequest? =
    when (source) {
        TxSource.EXPENSE -> SheetRequest.EditExpense(sourceId)
        TxSource.PURCHASE -> SheetRequest.EditPurchase(sourceId)
        TxSource.DEBT -> SheetRequest.EditDebt(sourceId)
        // Card transactions have no update path in the repository (create and delete only),
        // and bank rows are imported rather than authored here.
        TxSource.CARD, TxSource.BANK, TxSource.ASSET_SALE -> null
    }

/**
 * Deleting from the unified register has to go back through the per-source delete, because
 * each of those captures its own undo snapshot — a card transaction restores its linked
 * debt, a purchase its asset and its debt.
 */
private fun LedgerViewModel.deleteRegisterRow(row: com.hotspotledger.app.data.RegisterRow) {
    when (row.source) {
        TxSource.CARD -> deleteCardTx(row.sourceId)
        TxSource.EXPENSE -> deleteExpense(row.sourceId)
        TxSource.PURCHASE -> deletePurchase(row.sourceId)
        TxSource.ASSET_SALE -> deleteAssetSale(row.sourceId)
        TxSource.DEBT -> deleteDebt(row.sourceId)
        TxSource.BANK -> deleteBankTx(row.sourceId)
    }
}

private val androidx.navigation.NavDestination.hierarchy: Sequence<androidx.navigation.NavDestination>
    get() = generateSequence(this) { it.parent }
