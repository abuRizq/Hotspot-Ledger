package com.hotspotledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hotspotledger.app.ui.components.LedgerTopBar
import com.hotspotledger.app.ui.components.SegmentRow
import com.hotspotledger.app.ui.components.BottomTabBar
import com.hotspotledger.app.ui.components.bottomHairline
import com.hotspotledger.app.ui.components.topHairline
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.CardsSeg
import com.hotspotledger.app.ui.nav.DetailType
import com.hotspotledger.app.ui.nav.MoneySeg
import com.hotspotledger.app.ui.nav.MoreScreen
import com.hotspotledger.app.ui.nav.Tab
import com.hotspotledger.app.ui.screens.AccountDetailContent
import com.hotspotledger.app.ui.screens.CardsNetworksScreen
import com.hotspotledger.app.ui.screens.CardsPackagesScreen
import com.hotspotledger.app.ui.screens.CardsResellersScreen
import com.hotspotledger.app.ui.screens.CardsTxScreen
import com.hotspotledger.app.ui.screens.HomeScreen
import com.hotspotledger.app.ui.screens.MoneyAccountsScreen
import com.hotspotledger.app.ui.screens.MoneyAssetsScreen
import com.hotspotledger.app.ui.screens.MoneyDebtsScreen
import com.hotspotledger.app.ui.screens.MoneyExpensesScreen
import com.hotspotledger.app.ui.screens.MoneyMethodsScreen
import com.hotspotledger.app.ui.screens.MoneyPurchasesScreen
import com.hotspotledger.app.ui.screens.MoreBankImportScreen
import com.hotspotledger.app.ui.screens.MoreMenuScreen
import com.hotspotledger.app.ui.screens.MorePartnersScreen
import com.hotspotledger.app.ui.screens.MoreSettingsScreen
import com.hotspotledger.app.ui.screens.MoreStatementScreen
import com.hotspotledger.app.ui.screens.ResellerDetailContent
import com.hotspotledger.app.ui.sheet.AddSheetFields
import com.hotspotledger.app.ui.sheet.SheetSaveButton
import com.hotspotledger.app.ui.sheet.sheetTitle
import com.hotspotledger.app.ui.theme.LedgerType
import com.hotspotledger.app.ui.theme.LocalLedgerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: AppViewModel) {
    val c = LocalLedgerColors.current
    val state by vm.ledgerState.collectAsState()

    Box(Modifier.fillMaxSize().background(c.bgSecondary)) {
        val s = state
        if (s == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }
            return@Box
        }

        val headerTitle = when (vm.tab) {
            Tab.HOME -> "دفتر الشبكة"
            Tab.CARDS -> when (vm.cardsSeg) {
                CardsSeg.TX -> "حركات البطاقات"
                CardsSeg.PACKAGES -> "الباقات"
                CardsSeg.RESELLERS -> "الموزعون"
                CardsSeg.NETWORKS -> "الشبكات"
            }
            Tab.MONEY -> when (vm.moneySeg) {
                MoneySeg.EXPENSES -> "المصاريف"
                MoneySeg.PURCHASES -> "المشتريات"
                MoneySeg.ASSETS -> "الأصول"
                MoneySeg.DEBTS -> "الديون"
                MoneySeg.METHODS -> "طرق الدفع"
                MoneySeg.ACCOUNTS -> "الحسابات الافتراضية"
            }
            Tab.MORE -> when (vm.moreScreen) {
                MoreScreen.MENU -> "المزيد"
                MoreScreen.PARTNERS -> "الشركاء"
                MoreScreen.STATEMENT -> "كشف حساب الأطراف"
                MoreScreen.BANK_IMPORT -> "استيراد كشف بنكي"
                MoreScreen.SETTINGS -> "الإعدادات"
            }
        }
        val headerShowBack = vm.tab == Tab.MORE && vm.moreScreen != MoreScreen.MENU
        val headerShowAdd = vm.tab == Tab.CARDS || vm.tab == Tab.MONEY ||
            (vm.tab == Tab.MORE && vm.moreScreen == MoreScreen.PARTNERS)

        Column(Modifier.fillMaxSize()) {
            LedgerTopBar(
                title = headerTitle,
                showBack = headerShowBack,
                showAdd = headerShowAdd,
                onBack = { vm.moreScreen = MoreScreen.MENU },
                onAdd = { vm.openSheetForCurrent(s.packages.firstOrNull()?.id) },
            )

            when (vm.tab) {
                Tab.CARDS -> SegmentRow(
                    listOf(
                        "الحركات" to (vm.cardsSeg == CardsSeg.TX),
                        "الباقات" to (vm.cardsSeg == CardsSeg.PACKAGES),
                        "الموزعون" to (vm.cardsSeg == CardsSeg.RESELLERS),
                        "الشبكات" to (vm.cardsSeg == CardsSeg.NETWORKS),
                    ),
                ) { i -> vm.cardsSeg = CardsSeg.entries[i] }
                Tab.MONEY -> SegmentRow(
                    listOf(
                        "مصاريف" to (vm.moneySeg == MoneySeg.EXPENSES),
                        "مشتريات" to (vm.moneySeg == MoneySeg.PURCHASES),
                        "أصول" to (vm.moneySeg == MoneySeg.ASSETS),
                        "ديون" to (vm.moneySeg == MoneySeg.DEBTS),
                        "طرق الدفع" to (vm.moneySeg == MoneySeg.METHODS),
                        "حسابات افتراضية" to (vm.moneySeg == MoneySeg.ACCOUNTS),
                    ),
                ) { i -> vm.moneySeg = MoneySeg.entries[i] }
                else -> {}
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (vm.tab) {
                    Tab.HOME -> HomeScreen(s, vm)
                    Tab.CARDS -> when (vm.cardsSeg) {
                        CardsSeg.TX -> CardsTxScreen(s, vm)
                        CardsSeg.PACKAGES -> CardsPackagesScreen(s, vm)
                        CardsSeg.RESELLERS -> CardsResellersScreen(s, vm)
                        CardsSeg.NETWORKS -> CardsNetworksScreen(s, vm)
                    }
                    Tab.MONEY -> when (vm.moneySeg) {
                        MoneySeg.EXPENSES -> MoneyExpensesScreen(s, vm)
                        MoneySeg.PURCHASES -> MoneyPurchasesScreen(s, vm)
                        MoneySeg.ASSETS -> MoneyAssetsScreen(s, vm)
                        MoneySeg.DEBTS -> MoneyDebtsScreen(s, vm)
                        MoneySeg.METHODS -> MoneyMethodsScreen(s, vm)
                        MoneySeg.ACCOUNTS -> MoneyAccountsScreen(s, vm)
                    }
                    Tab.MORE -> when (vm.moreScreen) {
                        MoreScreen.MENU -> MoreMenuScreen(vm)
                        MoreScreen.PARTNERS -> MorePartnersScreen(s, vm)
                        MoreScreen.STATEMENT -> MoreStatementScreen(s, vm)
                        MoreScreen.BANK_IMPORT -> MoreBankImportScreen(s, vm)
                        MoreScreen.SETTINGS -> MoreSettingsScreen(s, vm)
                    }
                }
            }

            BottomTabBar(selectedIndex = Tab.entries.indexOf(vm.tab)) { i -> vm.goTab(Tab.entries[i]) }
        }

        val detail = vm.detail
        if (detail != null) {
            Box(Modifier.fillMaxSize().background(c.bgSecondary)) {
                Column(Modifier.fillMaxSize()) {
                    val detailTitle = when (detail.type) {
                        DetailType.RESELLER -> s.resellers.firstOrNull { it.id == detail.id }?.name ?: ""
                        DetailType.ACCOUNT -> s.accounts.firstOrNull { it.id == detail.id }?.name ?: ""
                    }
                    LedgerTopBar(
                        title = detailTitle,
                        showBack = true,
                        showAdd = detail.type == DetailType.RESELLER,
                        onBack = { vm.closeDetail() },
                        onAdd = { vm.openAddResellerOverride() },
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (detail.type) {
                            DetailType.RESELLER -> ResellerDetailContent(s, detail.id, vm)
                            DetailType.ACCOUNT -> {
                                val account = s.accounts.firstOrNull { it.id == detail.id }
                                if (account != null) {
                                    AccountDetailContent(
                                        account = account,
                                        currency = s.currency,
                                        onAllocate = { vm.openVaMove("allocate") },
                                        onReturn = { vm.openVaMove("return") },
                                        onTransfer = { vm.openVaMove("transfer") },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val toast = vm.toast
        if (toast != null) {
            Box(Modifier.fillMaxSize().padding(bottom = 76.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
                androidx.compose.foundation.layout.Row(
                    Modifier
                        .background(c.fg1, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(toast.message, style = LedgerType.sm, color = c.bgSecondary)
                    if (toast.hasUndo) {
                        Text(
                            "تراجع",
                            style = LedgerType.sm,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                            modifier = Modifier.clickable { vm.performUndo() },
                        )
                    }
                }
            }
        }

        val sheet = vm.sheet
        if (sheet != null) {
            ModalBottomSheet(
                onDismissRequest = { vm.closeSheet() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = c.surface,
            ) {
                val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.92f
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .imePadding(),
                ) {
                    androidx.compose.foundation.layout.Row(
                        Modifier
                            .fillMaxWidth()
                            .bottomHairline(c.borderHairline)
                            .padding(horizontal = 18.dp)
                            .padding(top = 18.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            sheetTitle(sheet, vm.editingId != null || vm.editingOverridePackageId != null),
                            style = LedgerType.lg,
                            color = c.fg1,
                        )
                        Box(
                            Modifier
                                .size(28.dp)
                                .clickable { vm.closeSheet() },
                            contentAlignment = Alignment.Center,
                        ) {
                            LineIcon(LedgerIconPaths.close, c.fg2, size = 20.dp, strokeWidth = 2f)
                        }
                    }

                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .background(c.bgSecondary)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    ) {
                        AddSheetFields(s, vm, sheet)
                    }

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .topHairline(c.borderHairline)
                            .padding(horizontal = 18.dp)
                            .padding(top = 12.dp, bottom = 18.dp),
                    ) {
                        SheetSaveButton(onClick = { vm.submitSheet(s.packages.firstOrNull()?.id) })
                    }
                }
            }
        }
    }
}
