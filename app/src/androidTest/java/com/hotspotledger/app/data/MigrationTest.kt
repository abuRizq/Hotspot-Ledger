package com.hotspotledger.app.data

import android.database.Cursor
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TEST_DB = "migration-test"

/**
 * The proof behind this project's one hard constraint: no user loses a row.
 *
 * These migrate a v4 database — the version every shipped install is on — straight through to
 * the current version, which is the jump a real device makes on update. Going end to end rather
 * than one version at a time also keeps the schema files this needs down to two: `4.json` for
 * the starting point and the current version's for validation.
 *
 * ## Required before this can run
 *
 * `app/schemas/com.hotspotledger.app.data.AppDatabase/4.json` must exist and be committed. It
 * was never exported, because `exportSchema` was off until now, and it cannot be regenerated
 * from the current source. Recover it from git history once:
 *
 * ```
 * git stash                       # back to the v4 entity definitions
 * ./gradlew :app:kspDebugKotlin    # writes app/schemas/.../4.json
 * git stash pop
 * ```
 *
 * The current version's JSON is produced by any ordinary build.
 *
 * `runMigrationsAndValidate(..., validateDroppedTables = true)` makes Room compare the migrated
 * schema against that JSON, so a mistyped index name fails here rather than on a user's phone.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    /** Seeds a v4 database with one representative row per table, cross-table links included. */
    private fun seedV4() {
        helper.createDatabase(TEST_DB, 4).use { db ->
            db.execSQL(
                "INSERT INTO card_transactions (id, date, type, packageId, qty, resellerId, note, methodId, linkedDebtId) " +
                    "VALUES ('t1', '2026-08-12', 'resell', 'p1', 10, 'r1', 'ملاحظة', NULL, 'd1')",
            )
            db.execSQL(
                "INSERT INTO expenses (id, date, category, \"desc\", amount, counterparty, methodId) " +
                    "VALUES ('e1', '2026-08-11', 'network', 'كهرباء', 340.0, 'شركة الكهرباء', 'm1')",
            )
            db.execSQL(
                "INSERT INTO expenses (id, date, category, \"desc\", amount, counterparty, methodId) " +
                    "VALUES ('e2', '2026-08-11', 'personal', 'قهوة', 12.0, '', NULL)",
            )
            // A value the app is not supposed to produce, to prove nothing is silently dropped.
            db.execSQL(
                "INSERT INTO expenses (id, date, category, \"desc\", amount, counterparty, methodId) " +
                    "VALUES ('e3', '2026-08-11', 'other', 'غير مصنف', 5.0, '', NULL)",
            )
            db.execSQL(
                "INSERT INTO purchases (id, date, vendor, \"desc\", amount, methodId, linkedDebtId) " +
                    "VALUES ('u1', '2026-08-10', 'مورد', 'راوتر', 500.0, NULL, 'd2')",
            )
            db.execSQL(
                "INSERT INTO asset_sales (id, assetId, date, qty, salePrice, buyer, methodId, linkedDebtId) " +
                    "VALUES ('sa1', 'as1', '2026-08-09', 2, 300.0, 'مشتري', 'm1', NULL)",
            )
            db.execSQL(
                "INSERT INTO debts (id, date, direction, action, counterparty, amount, methodId, note) " +
                    "VALUES ('d1', '2026-08-12', 'to_us', 'increase', 'أبو خالد', 1200.0, NULL, 'cardtx:t1')",
            )
            db.execSQL(
                "INSERT INTO bank_transactions (id, date, \"desc\", amount, direction, dup, counterparty) " +
                    "VALUES ('b1', '2026-08-08', 'تحويل', 900.0, 'in', 0, 'أم يوسف')",
            )
            db.execSQL(
                "INSERT INTO assets (id, name, category, date, qty, price, purchaseId, vendor) " +
                    "VALUES ('as1', 'راوتر', 'معدات', '2026-08-10', 5, 100.0, 'u1', 'مورد')",
            )
        }
    }

    private fun migrateToCurrent(): SupportSQLiteDatabase =
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS)

    @Test
    fun everyRowSurvivesTheUpgrade() {
        seedV4()
        val db = migrateToCurrent()

        mapOf(
            "card_transactions" to 1, "expenses" to 3, "purchases" to 1,
            "asset_sales" to 1, "debts" to 1, "bank_transactions" to 1, "assets" to 1,
        ).forEach { (table, expected) ->
            assertEquals("$table lost rows during the upgrade", expected, db.count(table))
        }

        // Values are intact, Arabic included.
        db.query("SELECT * FROM expenses WHERE id = 'e1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("كهرباء", c.str("desc"))
            assertEquals(340.0, c.getDouble(c.getColumnIndexOrThrow("amount")), 0.001)
            assertEquals("شركة الكهرباء", c.str("counterparty"))
        }

        // The cross-table link survives, so the debt is not left orphaned.
        assertEquals("d1", db.one("SELECT linkedDebtId FROM card_transactions WHERE id = 't1'"))
    }

    @Test
    fun orderingColumnsAreBackfilledFromEachRowsOwnDate() {
        seedV4()
        val db = migrateToCurrent()

        // Asserting against the production helper is the point: MIGRATION_4_5's SQL and
        // isoDateToEpochMillis must agree, or restored backups sort against migrated rows.
        db.query("SELECT createdAt, updatedAt FROM card_transactions WHERE id = 't1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(isoDateToEpochMillis("2026-08-12"), c.getLong(0))
            assertEquals("updatedAt should mirror createdAt for never-edited rows", c.getLong(0), c.getLong(1))
        }
        assertEquals("0", db.one("SELECT COUNT(*) FROM debts WHERE createdAt = 0"))
    }

    @Test
    fun indicesExistUnderTheExactNamesRoomGenerates() {
        seedV4()
        val db = migrateToCurrent()

        listOf(
            "index_card_transactions_date",
            "index_expenses_date",
            "index_expenses_counterparty",
            "index_expenses_categoryId",
            "index_purchases_date",
            "index_purchases_vendor",
            "index_purchases_categoryId",
            "index_asset_sales_date",
            "index_asset_sales_assetId",
            "index_assets_categoryId",
            "index_debts_date",
            "index_debts_counterparty",
            "index_bank_transactions_date",
            "index_bank_transactions_counterparty",
            "index_categories_kind",
        ).forEach { name ->
            assertNotNull(
                "missing index $name",
                db.one("SELECT name FROM sqlite_master WHERE type = 'index' AND name = '$name'"),
            )
        }
    }

    @Test
    fun categoriesAreBackfilledWithoutChangingTheWaterfallInput() {
        seedV4()
        val db = migrateToCurrent()

        // The legacy column still drives networkExpenseTotal and every partner payout. If it
        // drifts here, the migration has silently changed what the owner's partners are paid.
        assertEquals("network", db.one("SELECT category FROM expenses WHERE id = 'e1'"))
        assertEquals("personal", db.one("SELECT category FROM expenses WHERE id = 'e2'"))
        assertEquals("other", db.one("SELECT category FROM expenses WHERE id = 'e3'"))

        // The new column is populated alongside it.
        assertEquals(CATEGORY_NETWORK, db.one("SELECT categoryId FROM expenses WHERE id = 'e1'"))
        assertEquals(CATEGORY_PERSONAL, db.one("SELECT categoryId FROM expenses WHERE id = 'e2'"))
        assertNotNull(
            "an unexpected category value should still get a row of its own",
            db.one("SELECT categoryId FROM expenses WHERE id = 'e3'"),
        )

        // Buckets are what keep the waterfall computing from the same input as before.
        assertEquals("network", db.one("SELECT bucket FROM categories WHERE id = '$CATEGORY_NETWORK'"))
        assertEquals("personal", db.one("SELECT bucket FROM categories WHERE id = '$CATEGORY_PERSONAL'"))
        assertEquals(
            "other",
            db.one("SELECT bucket FROM categories WHERE id = (SELECT categoryId FROM expenses WHERE id = 'e3')"),
        )

        // Free-text asset categories became real rows, and the purchase inherited its asset's.
        assertEquals("معدات", db.one("SELECT name FROM categories WHERE kind = 'asset'"))
        assertEquals(
            db.one("SELECT categoryId FROM assets WHERE id = 'as1'"),
            db.one("SELECT categoryId FROM purchases WHERE id = 'u1'"),
        )
    }

    /** A malformed date must not abort the migration — COALESCE should land it on 0. */
    @Test
    fun anUnparseableDateDoesNotAbortTheUpgrade() {
        helper.createDatabase(TEST_DB, 4).use { db ->
            db.execSQL(
                "INSERT INTO debts (id, date, direction, action, counterparty, amount, methodId, note) " +
                    "VALUES ('d9', 'not-a-date', 'by_us', 'increase', 'x', 1.0, NULL, '')",
            )
        }

        val db = migrateToCurrent()

        assertEquals(1, db.count("debts"))
        assertEquals("0", db.one("SELECT createdAt FROM debts WHERE id = 'd9'"))
    }
}

private fun SupportSQLiteDatabase.count(table: String): Int =
    query("SELECT COUNT(*) FROM $table").use {
        it.moveToFirst()
        it.getInt(0)
    }

/** First column of the first row, as a string — enough for the single-value assertions above. */
private fun SupportSQLiteDatabase.one(sql: String): String? =
    query(sql).use { if (it.moveToFirst()) it.getString(0) else null }

private fun Cursor.str(column: String): String = getString(getColumnIndexOrThrow(column))
