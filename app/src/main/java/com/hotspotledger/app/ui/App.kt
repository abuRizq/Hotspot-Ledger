package com.hotspotledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import com.hotspotledger.app.ui.components.LedgerTopBar
import com.hotspotledger.app.ui.components.SegmentRow
import com.hotspotledger.app.ui.components.BottomTabBar
import com.hotspotledger.app.ui.icons.LedgerIconPaths
import com.hotspotledger.app.ui.icons.LineIcon
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.nav.CardsSeg
import com.hotspotledger.app.ui.nav.DetailType
import com.hotspotledger.app.ui.nav.MoneySeg
import com.hotspotledger.app.ui.nav.MoreScreen
import com.hotspotledger.app.ui.nav.Tab
import com.hotspotledger.app.ui.screens.AccountDetailContent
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
import com.hotspotledger.app.ui.sheet.AddSheetContent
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
                        CardsSeg.PACKAGES -> CardsPackagesScreen(s)
                        CardsSeg.RESELLERS -> CardsResellersScreen(s, vm)
                    }
                    Tab.MONEY -> when (vm.moneySeg) {
                        MoneySeg.EXPENSES -> MoneyExpensesScreen(s)
                        MoneySeg.PURCHASES -> MoneyPurchasesScreen(s)
                        MoneySeg.ASSETS -> MoneyAssetsScreen(s)
                        MoneySeg.DEBTS -> MoneyDebtsScreen(s, vm)
                        MoneySeg.METHODS -> MoneyMethodsScreen(s)
                        MoneySeg.ACCOUNTS -> MoneyAccountsScreen(s, vm)
                    }
                    Tab.MORE -> when (vm.moreScreen) {
                        MoreScreen.MENU -> MoreMenuScreen(vm)
                        MoreScreen.PARTNERS -> MorePartnersScreen(s)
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
                    LedgerTopBar(title = detailTitle, showBack = true, showAdd = false, onBack = { vm.closeDetail() }, onAdd = {})
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (detail.type) {
                            DetailType.RESELLER -> ResellerDetailContent(s, detail.id)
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
                Box(
                    Modifier
                        .background(c.fg1, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(toast, style = LedgerType.sm, color = c.bgSecondary)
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
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                ) {
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sheetTitle(sheet), style = LedgerType.lg, color = c.fg1)
                        Box(
                            Modifier
                                .size(28.dp)
                                .clickable { vm.closeSheet() },
                            contentAlignment = Alignment.Center,
                        ) {
                            LineIcon(LedgerIconPaths.close, c.fg2, size = 20.dp, strokeWidth = 2f)
                        }
                    }
                    AddSheetContent(s, vm, sheet)
                }
            }
        }
    }
}
