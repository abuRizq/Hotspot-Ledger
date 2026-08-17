package com.hotspotledger.app.ui.nav

enum class Tab { HOME, CARDS, MONEY, MORE }
enum class CardsSeg { TX, PACKAGES, RESELLERS }
enum class MoneySeg { EXPENSES, PURCHASES, ASSETS, DEBTS, METHODS, ACCOUNTS }
enum class MoreScreen { MENU, PARTNERS, STATEMENT, BANK_IMPORT, SETTINGS }
enum class DebtsSeg { TO_US, BY_US }
enum class TxFilter { ALL, MONTH }

enum class SheetKind { CARD_TX, PACKAGE, RESELLER, PARTNER, EXPENSE, PURCHASE, ASSET, DEBT, PM, VA, VA_MOVE }

enum class DetailType { RESELLER, ACCOUNT }
data class DetailRef(val type: DetailType, val id: String)
