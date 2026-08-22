package com.hotspotledger.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.adaptive.navigationsuite.ExperimentalMaterial3AdaptiveNavigationSuiteApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.hotspotledger.app.R
import com.hotspotledger.app.ui.components.LedgerDivider
import com.hotspotledger.app.ui.components.rememberScrollChromeState
import com.hotspotledger.app.ui.theme.LedgerElevation
import com.hotspotledger.app.ui.theme.LocalLedgerAccents

/**
 * The app's chrome.
 *
 * [NavigationSuiteScaffold] picks the right navigation container for the window: a bottom
 * bar on a phone, a rail in landscape or on a tablet. The old UI hand-built a `Row` of
 * four boxes and had no adaptive behaviour at all.
 *
 * The bar gets out of the way while you read. Scrolling down slides it off; scrolling back
 * up brings it in again. The scaffold animates that transition itself, so the only thing
 * wired here is the decision, taken from a hysteresis filter over the scroll so the bar
 * does not flap on a fling — see [ScrollChromeState].
 *
 * The connection sits on a wrapper around `content`, which means it hears every scrollable
 * on every destination rather than each screen having to opt in.
 */
@OptIn(ExperimentalMaterial3AdaptiveNavigationSuiteApi::class)
@Composable
fun LedgerNavigationSuite(
    currentDestination: TopLevelDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    content: @Composable () -> Unit,
) {
    val chrome = rememberScrollChromeState()
    val navState = rememberNavigationSuiteScaffoldState()

    // The bar follows the scroll, but arriving somewhere new always shows it: otherwise a
    // drill-in from a scrolled list would land on a screen with no way back to the tabs.
    LaunchedEffect(currentDestination) { chrome.expand() }

    LaunchedEffect(chrome, navState) {
        // collectLatest, so reversing direction mid-slide turns the bar around immediately
        // instead of queueing behind the animation already running.
        snapshotFlow { chrome.expanded }.collectLatest { expanded ->
            if (expanded) navState.show() else navState.hide()
        }
    }

    // Active is ink, inactive is faint — no pill, no colour fill. Material's stock
    // navigation item paints a `secondaryContainer` capsule behind the selected icon and
    // tints it `primary`; both are ruled out here, so the indicator is cleared and the
    // selected state is carried by weight of colour alone.
    val navigationItemColors = NavigationSuiteDefaults.itemColors(
        navigationBarItemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSurface,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            indicatorColor = Color.Transparent,
            unselectedIconColor = LocalLedgerAccents.current.textFaint,
            unselectedTextColor = LocalLedgerAccents.current.textFaint,
        ),
    )

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                item(
                    selected = destination == currentDestination,
                    onClick = { onNavigate(destination) },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            // The label below is the accessible name; repeating it here
                            // would make TalkBack announce every tab twice.
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                    colors = navigationItemColors,
                )
            }
        },
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            // The bar is a white plane against the paper page, separated by the surface
            // change rather than by a tint or a shadow.
            navigationBarContainerColor = MaterialTheme.colorScheme.surface,
            navigationBarContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        state = navState,
        content = {
            Box(Modifier.nestedScroll(chrome.nestedScrollConnection)) { content() }
        },
    )
}

/**
 * A screen's frame: title bar, optional back arrow, optional add button, snackbar host.
 *
 * @param title when null no app bar is drawn at all, because the screen draws its own
 *   header — the home screen's full-bleed ink hero carries the wordmark and its own
 *   actions, and a Material app bar stacked above it would repeat both.
 * @param onBack when non-null a back arrow is shown. It is wired to the real back stack,
 *   unlike the old top bar whose single `onBack` lambda unconditionally reset one specific
 *   enum field regardless of which screen was open.
 * @param actions trailing icon buttons in the app bar — the search and filter toggles on
 *   the activity register. Ignored when [title] is null, since there is no bar to put them
 *   in and a screen drawing its own header draws its own actions with it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreenScaffold(
    title: String?,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(),
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            // Flat: no shadow, no tint, and the same colour scrolled as at rest — the
            // hairline underneath does all of the separating. The bar is pinned rather
            // than enter-always because the design system fixes it in place and scrolls
            // the content between it and the tab bar.
            if (title != null) {
                Column {
                    TopAppBar(
                        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                        navigationIcon = {
                            if (onBack != null) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        // Lucide vectors do not auto-mirror, and the layout
                                        // is RTL, so "back" points right. The old code used
                                        // one glyph for both back and drill-in, which point
                                        // opposite ways.
                                        imageVector = Lucide.ArrowRight,
                                        contentDescription = stringResource(R.string.cd_navigate_back),
                                    )
                                }
                            }
                        },
                        actions = actions,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        scrollBehavior = scrollBehavior,
                    )
                    LedgerDivider()
                }
            }
        },
        floatingActionButton = {
            if (onAdd != null) {
                FloatingActionButton(
                    onClick = onAdd,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = LedgerElevation.Card,
                        pressedElevation = LedgerElevation.Card,
                        focusedElevation = LedgerElevation.Card,
                        hoveredElevation = LedgerElevation.Raised,
                    ),
                ) {
                    Icon(Lucide.Plus, contentDescription = stringResource(R.string.cd_add))
                }
            }
        },
        // The design system pins the add button to the *inline start* — the right, under the
        // thumb in an RTL layout. Material defaults it to the inline end, which in RTL puts
        // it on the left, diagonally opposite where the mocks place it.
        floatingActionButtonPosition = FabPosition.Start,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        content = content,
    )
}
