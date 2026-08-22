package com.hotspotledger.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Inbox
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.hotspotledger.app.R
import com.hotspotledger.app.data.BreakdownStep
import com.hotspotledger.app.data.CardTxRow
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.ResellerOverrideEntity
import com.hotspotledger.app.data.currentMonthPrefix
import com.hotspotledger.app.data.report.ReportPeriod
import com.hotspotledger.app.data.report.aggregateWaterfall
import com.hotspotledger.app.data.report.breakdownSteps
import com.hotspotledger.app.data.report.computeCardTx
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.DateText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.IconChip
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.LedgerDivider
import com.hotspotledger.app.ui.components.LedgerTextButton
import com.hotspotledger.app.ui.components.MonoText
import com.hotspotledger.app.ui.components.rememberScrollChromeState
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.i18n.cardTxIcon
import com.hotspotledger.app.ui.theme.LedgerElevation
import com.hotspotledger.app.ui.theme.LedgerMotion
import com.hotspotledger.app.ui.theme.LedgerPalette
import com.hotspotledger.app.ui.theme.LocalLedgerAccents
import com.hotspotledger.app.ui.theme.LocalMoneyColors
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.MoneyToneDefaults
import com.hotspotledger.app.ui.theme.PillShape
import com.hotspotledger.app.ui.theme.moneyColors
import com.hotspotledger.app.ui.theme.toTone
import java.time.LocalDate

/**
 * The periods the dashboard can be scoped to.
 *
 * `LedgerMath` was written from the start to take a [ReportPeriod], and the KDoc there says
 * so explicitly — but nothing ever called it with anything except `AllTime` and the current
 * month, and there was no reports screen. This selector is what finally reaches that engine.
 */
enum class HomePeriod(val labelRes: Int) {
    ThisMonth(R.string.period_this_month),
    LastMonth(R.string.period_last_month),
    ThisYear(R.string.period_this_year),
    AllTime(R.string.period_all_time),
    ;

    fun toReportPeriod(): ReportPeriod = when (this) {
        ThisMonth -> ReportPeriod.month(currentMonthPrefix())
        LastMonth -> ReportPeriod.month(previousMonth())
        ThisYear -> ReportPeriod.year(LocalDate.now().year.toString())
        AllTime -> ReportPeriod.AllTime
    }

    private fun previousMonth(): String {
        val now = LocalDate.now().withDayOfMonth(1).minusMonths(1)
        return "%04d-%02d".format(now.year, now.monthValue)
    }
}

/**
 * The home screen: a full-bleed ink hero over a lifted paper sheet.
 *
 * The hero is fixed and the sheet scrolls beneath it, so the balance — the one figure the
 * whole product exists to produce — never leaves the screen. It carries the wordmark and
 * its own actions, which is why this screen asks its scaffold for no app bar: a Material
 * title bar above the hero would repeat both.
 *
 * The ink panel is a dark ground in either theme, so everything on it reads from the dark
 * money set rather than the ambient one. That is the only place in the app where a tone is
 * chosen by surface rather than by theme.
 */
@Composable
fun HomeScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onOpenActivity: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    var period by rememberSaveable { mutableStateOf(HomePeriod.AllTime) }
    val sheetState = rememberLazyListState()
    val chrome = rememberScrollChromeState()

    // Scrolling the sheet back to its top always restores the hero, whatever direction the
    // last few pixels went in — otherwise the screen could sit at the top, minimised, with
    // nothing left to scroll up against to bring the balance back.
    LaunchedEffect(sheetState, chrome) {
        snapshotFlow { !sheetState.canScrollBackward }.collect { atTop -> if (atTop) chrome.expand() }
    }

    // Re-derived only when the ledger or the chosen period changes, not on every recomposition.
    val scoped = remember(state, period) { state.scopedTo(period) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .nestedScroll(chrome.nestedScrollConnection)
            // The ink continues behind the sheet's rounded top corners; that curve of ink is
            // what makes the sheet read as lifted rather than merely adjacent.
            .background(LedgerPalette.Ink900),
    ) {
        // The hero is fixed, as designed — the balance is the one figure that never scrolls
        // away. But "fixed" cannot mean "unbounded": at a 2x font scale the hero's own type
        // would grow past the screen and leave the sheet nothing, so it is capped and its
        // contents scroll within the cap. At ordinary font scales the cap never binds.
        val heroMaxHeight = maxHeight * 0.55f

        Column(Modifier.fillMaxSize()) {
            InkHero(
                state = state,
                scoped = scoped,
                period = period,
                onSelectPeriod = { period = it },
                onSearch = onOpenActivity,
                onOpenSettings = onOpenSettings,
                topInset = contentPadding.calculateTopPadding(),
                collapsed = !chrome.expanded,
                modifier = Modifier.heightIn(max = heroMaxHeight),
            )

            PaperSheet(
                state = state,
                scoped = scoped,
                onOpenActivity = onOpenActivity,
                onOpenReports = onOpenReports,
                onOpenDebts = onOpenDebts,
                bottomInset = contentPadding.calculateBottomPadding() + spacing.xxl,
                listState = sheetState,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ---- the ink hero ----------------------------------------------------------

/** The balance at full size — the display slot — and minimised. */
private const val ExpandedBalanceSp = 48f
private const val CollapsedBalanceSp = 26f

/** Arabic and lining figures both want headroom; 1.25 clears the shekel glyph at 26sp. */
private const val BalanceLineHeightRatio = 1.25f

/**
 * A block of the hero that folds away when the screen is scrolled.
 *
 * Expand and collapse is the 220ms step of the motion scale, on the one easing curve the
 * system allows — decelerate in, no overshoot. Height and opacity move together so the
 * block does not appear to slide out from behind the balance.
 *
 * Compose scales these durations by the system's animator setting, so a device with
 * animations turned off gets the collapse instantly, which is what the design system asks
 * for under reduced motion.
 */
@Composable
private fun ColumnScope.HeroCollapsible(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = LedgerMotion.base()) +
            fadeIn(animationSpec = LedgerMotion.base()),
        exit = shrinkVertically(animationSpec = LedgerMotion.base()) +
            fadeOut(animationSpec = LedgerMotion.base()),
    ) {
        content()
    }
}

/** The system's one non-Lucide glyph: a metadata separator, as in «باقة 5 جيجا · أبو خالد». */
private const val INTERPUNCT = "·"

/** Rules and labels on the ink panel are white at low alpha — the ink-hero transparency. */
private val InkPanelRule = Color.White.copy(alpha = 0.11f)
private val InkLabel = LedgerPalette.Paper050.copy(alpha = 0.60f)
private val InkGhost = LedgerPalette.Paper050.copy(alpha = 0.78f)

@Composable
private fun InkHero(
    state: LedgerState,
    scoped: ScopedTotals,
    period: HomePeriod,
    onSelectPeriod: (HomePeriod) -> Unit,
    onSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    topInset: Dp,
    collapsed: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current

    // Minimised, the hero keeps the wordmark, the eyebrow and the balance and drops the
    // rest. The balance shrinks rather than disappearing: it is the figure the whole screen
    // exists to show, so it survives the collapse in a smaller form.
    val balanceSize by animateFloatAsState(
        targetValue = if (collapsed) CollapsedBalanceSp else ExpandedBalanceSp,
        animationSpec = tween(LedgerMotion.DurationBase, easing = LedgerMotion.Standard),
        label = "heroBalanceSize",
    )
    // An ink panel is a dark ground whichever theme the device is in, so its money tones
    // come from the dark set. Reading the ambient set here would put a 4.5:1-on-paper green
    // on near-black and lose it.
    val money = remember { moneyColors(dark = true) }

    CompositionLocalProvider(LocalContentColor provides LedgerPalette.Paper050) {
        Column(
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset)
                .padding(start = spacing.lg, end = spacing.lg, bottom = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // There is no logo: the design system has no mark and says not to invent
                // one, so the brand is the product name set in Tajawal ExtraBold.
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = LedgerPalette.Paper050,
                )
                Row {
                    IconButton(onClick = onSearch) {
                        Icon(
                            Lucide.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = InkGhost,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Lucide.Settings,
                            contentDescription = stringResource(R.string.title_settings),
                            tint = InkGhost,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            HeroCollapsible(visible = !collapsed) {
                PeriodSelector(
                    selected = period,
                    onSelect = onSelectPeriod,
                    modifier = Modifier.padding(top = spacing.md),
                )
            }

            Text(
                text = stringResource(R.string.label_overall_balance),
                style = MaterialTheme.typography.labelMedium,
                color = InkLabel,
                modifier = Modifier.padding(top = spacing.xl),
            )

            AmountText(
                amount = state.overallBalance,
                currency = state.currency,
                // The balance is the panel's own colour, not a directional one: a positive
                // balance is not "revenue", it is simply where the business stands.
                tone = MoneyTone.Inherit,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = balanceSize.sp,
                    lineHeight = (balanceSize * BalanceLineHeightRatio).sp,
                ),
                modifier = Modifier.padding(top = spacing.xs),
            )

            HeroCollapsible(visible = !collapsed) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = spacing.xs),
                    ) {
                        val profitTone =
                            if (scoped.networkProfit < 0) money.cost.content else money.revenue.content
                        Icon(
                            imageVector = if (scoped.networkProfit < 0) {
                                Lucide.TrendingDown
                            } else {
                                Lucide.TrendingUp
                            },
                            contentDescription = null,
                            tint = profitTone,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_network_profit),
                            style = MaterialTheme.typography.bodySmall,
                            color = profitTone,
                        )
                        Text(
                            text = INTERPUNCT,
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerPalette.Paper050.copy(alpha = 0.28f),
                        )
                        AmountText(
                            amount = scoped.networkProfit,
                            currency = state.currency,
                            style = MaterialTheme.typography.bodySmall,
                            color = profitTone,
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(top = spacing.xl),
                        thickness = LedgerElevation.Hairline,
                        color = InkPanelRule,
                    )

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(top = spacing.md),
                    ) {
                        HeroFigure(
                            label = stringResource(R.string.label_total_revenue),
                            amount = scoped.totalRevenue,
                            currency = state.currency,
                            color = LedgerPalette.Paper050,
                            modifier = Modifier.weight(1f),
                        )
                        VerticalDivider(
                            thickness = LedgerElevation.Hairline,
                            color = InkPanelRule,
                        )
                        HeroFigure(
                            label = stringResource(R.string.label_provider_cost),
                            amount = scoped.totalProviderCost,
                            currency = state.currency,
                            color = money.cost.content,
                            modifier = Modifier.weight(1f),
                        )
                        VerticalDivider(
                            thickness = LedgerElevation.Hairline,
                            color = InkPanelRule,
                        )
                        HeroFigure(
                            // The asset total is inherently all-time, so it is not period-scoped.
                            label = stringResource(R.string.label_assets_value),
                            amount = state.assetsTotal,
                            currency = state.currency,
                            color = LedgerPalette.Paper050,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroFigure(
    label: String,
    amount: Double,
    currency: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    Column(
        modifier.padding(horizontal = spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkLabel,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        AmountText(
            amount = amount,
            currency = currency,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

/**
 * The period scope, as one pill that opens a menu.
 *
 * A row of four chips was the previous arrangement; on the ink panel it competed with the
 * balance for the eye, which is the one thing nothing on this screen is allowed to do.
 */
@Composable
private fun PeriodSelector(
    selected: HomePeriod,
    onSelect: (HomePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    var open by remember { mutableStateOf(false) }

    Box(modifier) {
        Row(
            Modifier
                .clip(PillShape)
                .border(
                    width = LedgerElevation.Hairline,
                    color = Color.White.copy(alpha = 0.14f),
                    shape = PillShape,
                )
                .clickable { open = true }
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(selected.labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = InkGhost,
            )
            Icon(
                Lucide.ChevronDown,
                contentDescription = null,
                tint = InkGhost,
                modifier = Modifier.size(14.dp),
            )
        }

        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            HomePeriod.entries.forEach { p ->
                DropdownMenuItem(
                    text = { Text(stringResource(p.labelRes)) },
                    onClick = {
                        onSelect(p)
                        open = false
                    },
                )
            }
        }
    }
}

// ---- the paper sheet -------------------------------------------------------

@Composable
private fun PaperSheet(
    state: LedgerState,
    scoped: ScopedTotals,
    onOpenActivity: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenDebts: () -> Unit,
    bottomInset: Dp,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = spacing.lg, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "seam") {
            // Decorative: the seam where the sheet meets the ink, not a drag handle.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .padding(bottom = spacing.xs)
                        .size(width = 34.dp, height = 4.dp)
                        .background(MaterialTheme.colorScheme.outline, PillShape),
                )
            }
        }

        item(key = "stock") {
            StockQuad(
                state = state,
                scoped = scoped,
                onOpenDebts = onOpenDebts,
                modifier = Modifier.padding(horizontal = spacing.gutter),
            )
        }

        item(key = "breakdown") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = stringResource(R.string.label_breakdown),
                    linkLabel = stringResource(R.string.title_reports),
                    onLink = onOpenReports,
                    modifier = Modifier.padding(horizontal = spacing.gutter),
                )
                WaterfallCard(
                    steps = scoped.breakdown,
                    receivedQty = scoped.totalReceivedQty,
                    distributedQty = scoped.totalDistQty,
                    currency = state.currency,
                    modifier = Modifier.padding(horizontal = spacing.gutter),
                )
            }
        }

        item(key = "recent") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = stringResource(R.string.label_recent_activity),
                    linkLabel = stringResource(R.string.action_view_all),
                    onLink = onOpenActivity,
                    modifier = Modifier.padding(horizontal = spacing.gutter),
                )
                ActivityCard(
                    rows = state.recentTx,
                    currency = state.currency,
                    modifier = Modifier.padding(horizontal = spacing.gutter),
                )
            }
        }
    }
}

/** A section's title, marked by a short brand dash, with an optional link opposite it. */
@Composable
private fun SectionHeader(
    title: String,
    linkLabel: String,
    onLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 12.dp, height = 2.dp)
                    .background(LocalLedgerAccents.current.brandAccent, PillShape),
            )
            SectionLabel(title)
        }
        LedgerTextButton(onClick = onLink) {
            Text(text = linkLabel, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Stock and debts as one 2×2 card, divided by hairlines rather than by gaps. */
@Composable
private fun StockQuad(
    state: LedgerState,
    scoped: ScopedTotals,
    onOpenDebts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LedgerCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            QuadCell(
                icon = Lucide.Inbox,
                tone = MoneyTone.Info,
                label = stringResource(R.string.label_received),
                modifier = Modifier.weight(1f),
            ) {
                QuadValue(
                    pluralStringResource(
                        R.plurals.unit_cards,
                        scoped.totalReceivedQty,
                        scoped.totalReceivedQty,
                    ),
                )
            }
            VerticalDivider(
                thickness = LedgerElevation.Hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            QuadCell(
                icon = Lucide.Send,
                tone = MoneyTone.Revenue,
                label = stringResource(R.string.label_distributed),
                modifier = Modifier.weight(1f),
            ) {
                QuadValue(
                    pluralStringResource(
                        R.plurals.unit_cards,
                        scoped.totalDistQty,
                        scoped.totalDistQty,
                    ),
                )
            }
        }

        LedgerDivider()

        Row(Modifier.height(IntrinsicSize.Min)) {
            QuadCell(
                icon = Lucide.ArrowDownLeft,
                tone = MoneyTone.Revenue,
                label = stringResource(R.string.label_owed_to_us),
                onClick = onOpenDebts,
                modifier = Modifier.weight(1f),
            ) {
                AmountText(
                    state.totalOwedToUs,
                    state.currency,
                    tone = MoneyTone.Neutral,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            VerticalDivider(
                thickness = LedgerElevation.Hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            QuadCell(
                icon = Lucide.ArrowUpRight,
                tone = MoneyTone.Cost,
                label = stringResource(R.string.label_owed_by_us),
                onClick = onOpenDebts,
                modifier = Modifier.weight(1f),
            ) {
                AmountText(
                    state.totalOwedByUs,
                    state.currency,
                    tone = MoneyTone.Neutral,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun QuadCell(
    icon: ImageVector,
    tone: MoneyTone,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    value: @Composable () -> Unit,
) {
    val spacing = LocalSpacing.current
    val toneColors = MoneyToneDefaults.colors(tone)
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(icon = icon, tint = toneColors.content, size = 30.dp)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            value()
        }
    }
}

@Composable
private fun QuadValue(text: String) {
    MonoText(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * The profit waterfall.
 *
 * Subtotals are banded rather than merely bolded: the band runs the full width of the card,
 * so a figure that closes a stage is visibly a landing rather than one more row. The final
 * band takes the revenue container, because the last line is the number the whole screen is
 * built to produce.
 */
@Composable
private fun WaterfallCard(
    steps: List<BreakdownStep>,
    receivedQty: Int,
    distributedQty: Int,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val money = LocalMoneyColors.current
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val lastBoldIndex = steps.indexOfLast { it.bold }

    LedgerCard(
        modifier = modifier.animateContentSize(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(vertical = spacing.lg),
    ) {
        steps.forEachIndexed { index, step ->
            val isFinal = index == lastBoldIndex
            if (step.bold) {
                // A subtotal is a landing, so it gets a band that runs the full width of the
                // card rather than just a heavier weight. The closing band takes the revenue
                // container and drops its rules — the tint is separation enough.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.xs)
                        .background(
                            if (isFinal) {
                                money.revenue.container
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        )
                        .then(
                            if (isFinal) Modifier else Modifier.blockRule(hairline),
                        )
                        .padding(horizontal = spacing.lg, vertical = spacing.sm),
                ) {
                    WaterfallRow(
                        label = step.label,
                        amount = step.amount,
                        currency = currency,
                        labelColor = if (isFinal) {
                            money.revenue.onContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        labelStyle = MaterialTheme.typography.titleSmall,
                        amountTone = if (isFinal) MoneyTone.Inherit else MoneyTone.Neutral,
                        amountColor = if (isFinal) money.revenue.onContainer else null,
                        amountStyle = MaterialTheme.typography.titleMedium,
                        amountWeight = FontWeight.ExtraBold,
                    )
                }
            } else {
                Box(Modifier.padding(horizontal = spacing.lg, vertical = spacing.xs)) {
                    WaterfallRow(
                        label = step.label,
                        amount = step.amount,
                        currency = currency,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        labelStyle = MaterialTheme.typography.bodyMedium,
                        amountTone = step.color.toTone(),
                        amountColor = null,
                        amountStyle = MaterialTheme.typography.bodyMedium,
                        amountWeight = FontWeight.Medium,
                    )
                }
            }
        }

        if (receivedQty > 0) {
            DistributionProgress(
                receivedQty = receivedQty,
                distributedQty = distributedQty,
                modifier = Modifier.padding(
                    start = spacing.lg,
                    end = spacing.lg,
                    top = spacing.md,
                ),
            )
        }
    }
}

@Composable
private fun WaterfallRow(
    label: String,
    amount: Double,
    currency: String,
    labelColor: Color,
    labelStyle: TextStyle,
    amountTone: MoneyTone,
    amountColor: Color?,
    amountStyle: TextStyle,
    amountWeight: FontWeight,
) {
    val spacing = LocalSpacing.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = labelStyle,
            color = labelColor,
            modifier = Modifier.weight(1f),
        )
        AmountText(
            amount = amount,
            currency = currency,
            tone = amountTone,
            style = amountStyle,
            fontWeight = amountWeight,
            color = amountColor,
        )
    }
}

/**
 * A rule along the block edges only — top and bottom, never the sides.
 *
 * `Modifier.border` would box all four, and a band that runs the full width of its card
 * would then show a stray vertical tick against each inner edge.
 */
private fun Modifier.blockRule(color: Color): Modifier = drawBehind {
    val stroke = LedgerElevation.Hairline.toPx()
    drawRect(color = color, topLeft = Offset.Zero, size = Size(size.width, stroke))
    drawRect(
        color = color,
        topLeft = Offset(0f, size.height - stroke),
        size = Size(size.width, stroke),
    )
}

/** How much of the stock received has actually reached a reseller. */
@Composable
private fun DistributionProgress(
    receivedQty: Int,
    distributedQty: Int,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val ratio = (distributedQty.toFloat() / receivedQty.toFloat()).coerceIn(0f, 1f)

    Column(modifier.fillMaxWidth()) {
        LedgerDivider(Modifier.padding(bottom = spacing.md))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = stringResource(R.string.label_distributed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MonoText(
                text = "$distributedQty / $receivedQty",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.sm)
                .height(6.dp)
                .clip(PillShape),
            color = LocalLedgerAccents.current.brandAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

/** The latest movements, as one card of hairline-separated rows. */
@Composable
private fun ActivityCard(
    rows: List<CardTxRow>,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current

    LedgerCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(0.dp),
    ) {
        if (rows.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.empty_activity_title),
                body = stringResource(R.string.empty_activity_body),
            )
            return@LedgerCard
        }

        rows.forEachIndexed { index, tx ->
            if (index > 0) LedgerDivider()
            val tone = tx.color.toTone()
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconChip(
                    icon = cardTxIcon(tx.type),
                    tint = MoneyToneDefaults.content(tone, tx.amount),
                    size = 30.dp,
                )
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = tx.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (tx.counterpart.isBlank()) {
                            tx.packageName
                        } else {
                            stringResource(
                                R.string.dot_separator,
                                tx.packageName,
                                tx.counterpart,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    AmountText(
                        amount = tx.amount,
                        currency = currency,
                        tone = tone,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    DateText(tx.date, color = LocalLedgerAccents.current.textFaint)
                }
            }
        }
    }
}

/**
 * A period-scoped recomputation of the waterfall.
 *
 * All the inputs are already on [LedgerState] — including the reseller overrides that make
 * revenue impossible to re-aggregate in SQL — so this reaches `LedgerMath` directly and
 * needs no change to the data layer. Balances that are inherently all-time (the overall
 * balance, asset value, debts) stay unscoped.
 */
data class ScopedTotals(
    val totalRevenue: Double,
    val totalProviderCost: Double,
    val baseProfit: Double,
    val networkProfit: Double,
    val totalReceivedQty: Int,
    val totalDistQty: Int,
    val breakdown: List<BreakdownStep>,
)

/**
 * `LedgerState` projects the overrides as a map for lookup; `computeCardTx` wants the flat
 * entity list it was built from. Rebuilding it here keeps the data layer untouched.
 */
fun LedgerState.overrideEntities(): List<ResellerOverrideEntity> =
    resellerOverrides.flatMap { (resellerId, rows) ->
        rows.map { ResellerOverrideEntity(resellerId, it.packageId, it.pct) }
    }

fun LedgerState.scopedTo(period: HomePeriod): ScopedTotals {
    val reportPeriod = period.toReportPeriod()
    val computation = computeCardTx(
        cardTx = rawCardTx,
        packages = packages,
        resellers = resellers,
        overrides = overrideEntities(),
        period = reportPeriod,
    )
    val waterfall = aggregateWaterfall(
        card = computation.aggregate,
        partners = partners,
        partnerNetworks = rawPartnerNetworks,
        networks = networks,
        expenses = rawExpenses,
        purchases = rawPurchases,
        assetSales = rawAssetSales,
        period = reportPeriod,
    )
    return ScopedTotals(
        totalRevenue = waterfall.totalRevenue,
        totalProviderCost = waterfall.totalProviderCost,
        baseProfit = waterfall.baseProfit,
        networkProfit = waterfall.networkProfit,
        totalReceivedQty = computation.aggregate.totalReceivedQty,
        totalDistQty = computation.aggregate.totalDistQty,
        breakdown = breakdownSteps(waterfall),
    )
}
