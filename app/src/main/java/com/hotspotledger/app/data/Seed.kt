package com.hotspotledger.app.data

import kotlinx.coroutines.flow.first

/**
 * Same starter dataset as the design prototype's in-memory mock data
 * (support.js `state.data`), inserted once on first launch so the app
 * isn't empty out of the box.
 */
suspend fun seedIfEmpty(db: AppDatabase) {
    if (db.packageDao().observeAll().first().isNotEmpty()) return

    val packages = listOf(
        PackageEntity("p1", "بطاقة يومية", 5.0, 60.0),
        PackageEntity("p2", "بطاقة أسبوعية", 20.0, 55.0),
        PackageEntity("p3", "بطاقة شهرية", 60.0, 50.0),
    )
    packages.forEach { db.packageDao().insert(it) }

    val resellers = listOf(
        ResellerEntity("r1", "أبو خالد", "+970 599 111 222", 15.0),
        ResellerEntity("r2", "أم يوسف", "+970 599 333 444", 12.0),
        ResellerEntity("r3", "محل النور", "", 10.0),
    )
    resellers.forEach { db.resellerDao().insert(it) }
    db.resellerDao().insertOverride(ResellerOverrideEntity("r2", "p3", 18.0))

    val partners = listOf(
        PartnerEntity("pa1", "سامر", 30.0),
        PartnerEntity("pa2", "ياسمين", 20.0),
    )
    partners.forEach { db.partnerDao().insert(it) }

    val methods = listOf(
        PaymentMethodEntity("m1", "كاش", "cash"),
        PaymentMethodEntity("m2", "بنك فلسطين", "electronic"),
        PaymentMethodEntity("m3", "PalPay", "electronic"),
        PaymentMethodEntity("m4", "JawwalPay", "electronic"),
    )
    methods.forEach { db.paymentMethodDao().insert(it) }

    val accounts = listOf(
        VirtualAccountEntity("v1", "رأس المال", "احتياطي التشغيل الأساسي", 2500.0),
        VirtualAccountEntity("v2", "صندوق التوسع", "توسعة تغطية الشبكة", 1200.0),
        VirtualAccountEntity("v3", "احتياطي الطوارئ", "", 400.0),
    )
    accounts.forEach { db.virtualAccountDao().insert(it) }

    val cardTx = listOf(
        CardTransactionEntity("t1", "2026-08-01", "receive", "p1", 200, null, ""),
        CardTransactionEntity("t2", "2026-08-02", "receive", "p2", 100, null, ""),
        CardTransactionEntity("t3", "2026-08-03", "resell", "p1", 80, "r1", ""),
        CardTransactionEntity("t4", "2026-08-04", "direct", "p1", 30, null, ""),
        CardTransactionEntity("t5", "2026-08-05", "resell", "p2", 40, "r2", ""),
        CardTransactionEntity("t6", "2026-08-06", "receive", "p3", 50, null, ""),
        CardTransactionEntity("t7", "2026-08-08", "resell", "p3", 20, "r2", "دفعة أولى"),
        CardTransactionEntity("t8", "2026-08-09", "direct", "p3", 10, null, ""),
        CardTransactionEntity("t9", "2026-08-10", "resell", "p1", 50, "r3", ""),
        CardTransactionEntity("t10", "2026-08-11", "direct", "p2", 15, null, ""),
        CardTransactionEntity("t11", "2026-07-15", "receive", "p1", 150, null, ""),
        CardTransactionEntity("t12", "2026-07-20", "resell", "p1", 100, "r1", ""),
    )
    cardTx.forEach { db.cardTransactionDao().insert(it) }

    val expenses = listOf(
        ExpenseEntity("e1", "2026-08-02", "network", "وقود المولد الكهربائي", 150.0, "محطة الوقود", "m1"),
        ExpenseEntity("e2", "2026-08-05", "network", "صيانة راوتر رئيسي", 80.0, "فني الشبكات", "m2"),
        ExpenseEntity("e3", "2026-08-07", "personal", "سحب شخصي", 300.0, "", "m1"),
        ExpenseEntity("e4", "2026-08-09", "network", "اشتراك انترنت احتياطي", 60.0, "شركة الاتصالات", "m3"),
        ExpenseEntity("e5", "2026-08-12", "personal", "مصروف عائلي", 200.0, "", "m1"),
    )
    expenses.forEach { db.expenseDao().insert(it) }

    val purchases = listOf(
        PurchaseEntity("u1", "2026-08-03", "شركة الاتصالات الحديثة", "كابل شبكة 100م", 120.0, "m2"),
        PurchaseEntity("u2", "2026-08-06", "محل الأدوات الكهربائية", "موصلات وقواطع", 45.0, "m1"),
        PurchaseEntity("u3", "2026-08-10", "شركة الاتصالات الحديثة", "هوائي إضافي", 210.0, "m2"),
    )
    purchases.forEach { db.purchaseDao().insert(it) }

    val assets = listOf(
        AssetEntity("as1", "راوتر ميكروتك hEX", "أجهزة شبكة", "2026-06-01", 2, 180.0),
        AssetEntity("as2", "هوائي أوبنيرد", "أجهزة شبكة", "2026-06-15", 3, 220.0),
        AssetEntity("as3", "بطارية UPS", "طاقة", "2026-07-01", 1, 350.0),
        AssetEntity("as4", "لوحة طاقة شمسية", "طاقة", "2026-07-20", 2, 600.0),
    )
    assets.forEach { db.assetDao().insert(it) }

    val debts = listOf(
        DebtEntity("d1", "2026-07-25", "to_us", "increase", "إياد أبو سمرة", 100.0, null, "بطاقات بالدين"),
        DebtEntity("d2", "2026-08-05", "to_us", "settle", "إياد أبو سمرة", 40.0, "m1", ""),
        DebtEntity("d3", "2026-07-28", "by_us", "increase", "محل الفرح للأدوات", 250.0, null, "شراء أجهزة بالدين"),
        DebtEntity("d4", "2026-08-10", "by_us", "settle", "محل الفرح للأدوات", 100.0, "m2", ""),
        DebtEntity("d5", "2026-08-12", "to_us", "increase", "أم يوسف", 60.0, null, "دفعة متأخرة"),
    )
    debts.forEach { db.debtDao().insert(it) }

    val bankTx = listOf(
        BankTransactionEntity("b1", "2026-08-01", "حوالة واردة - PALPAY", 500.0, "in", false, ""),
        BankTransactionEntity("b2", "2026-08-02", "دفعة كهرباء", 150.0, "out", true, "محطة الوقود"),
        BankTransactionEntity("b3", "2026-08-03", "تحويل من أبو خالد", 340.0, "in", false, "أبو خالد"),
        BankTransactionEntity("b4", "2026-08-04", "سحب صراف", 300.0, "out", false, ""),
        BankTransactionEntity("b5", "2026-08-06", "دفعة صيانة", 80.0, "out", true, "فني الشبكات"),
    )
    bankTx.forEach { db.bankTransactionDao().insert(it) }

    db.settingsDao().upsert(SettingsEntity(0, "₪"))
}
