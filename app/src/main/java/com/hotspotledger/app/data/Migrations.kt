package com.hotspotledger.app.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** The six tables that carry dated money movements and feed the register. */
private val TRANSACTION_TABLES = listOf(
    "card_transactions",
    "expenses",
    "purchases",
    "asset_sales",
    "debts",
    "bank_transactions",
)

/**
 * Secondary indices, as `table to column`.
 *
 * The generated names below **must** match Room's own convention, `index_<table>_<column>`.
 * Room compares the post-migration schema against the identity hash it generated from the
 * entities; a mismatched index name fails that check and throws
 * `IllegalStateException: Migration didn't properly handle …` on launch — for every user, on
 * a database that is otherwise perfectly intact.
 */
private val INDICES = listOf(
    "card_transactions" to "date",
    "expenses" to "date",
    "expenses" to "counterparty",
    "purchases" to "date",
    "purchases" to "vendor",
    "asset_sales" to "date",
    "asset_sales" to "assetId",
    "debts" to "date",
    "debts" to "counterparty",
    "bank_transactions" to "date",
    "bank_transactions" to "counterparty",
)

/**
 * v4 → v5: ordering metadata and secondary indices. Purely additive — no row is rewritten and
 * no existing column is touched, so this cannot alter a single reported figure.
 *
 * `createdAt` is backfilled from each row's own `date` rather than left at 0, which gives
 * pre-existing rows an ordering that is at least correct to the day. Rows sharing a day still
 * tie, and the register breaks that remaining tie on `id` to stay deterministic.
 */
internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        TRANSACTION_TABLES.forEach { table ->
            db.execSQL("ALTER TABLE $table ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE $table ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")

            // COALESCE guards the NOT NULL constraint: strftime returns NULL on a date string
            // it cannot parse, and one malformed row would otherwise abort the whole migration.
            db.execSQL(
                """
                UPDATE $table
                   SET createdAt = COALESCE(CAST(strftime('%s', date) AS INTEGER) * 1000, 0)
                 WHERE createdAt = 0
                """.trimIndent(),
            )
            // A row that has never been edited was last changed when it was created.
            db.execSQL("UPDATE $table SET updatedAt = createdAt WHERE updatedAt = 0")
        }

        INDICES.forEach { (table, column) ->
            db.execSQL("CREATE INDEX IF NOT EXISTS index_${table}_$column ON $table($column)")
        }
    }
}

/**
 * v5 -> v6: user-editable categories, using the expand/contract pattern.
 *
 * **Expand.** `categories` is created and a nullable `categoryId` is added to `expenses`,
 * `purchases` and `assets`. Nothing existing is modified in place.
 *
 * **Backfill.** The two hard-coded expense strings become real rows; free-text asset
 * categories become one row per distinct value, keyed by the hex of the name so the id is
 * derived deterministically without a correlated subquery. Purchases inherit the category of
 * the asset they created, which is where that relationship already implicitly lived.
 *
 * **Contract.** Deliberately absent. `expenses.category` and `assets.category` keep being
 * written and are still what the profit waterfall reads; see [CategoryEntity]. Per the
 * migration policy on [AppDatabase] they are retired by disuse, not by being dropped.
 */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Column types must match what Room derives from CategoryEntity -- Boolean is INTEGER,
        // Int is INTEGER -- or the post-migration validation rejects the table.
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `categories` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `kind` TEXT NOT NULL,
                `bucket` TEXT NOT NULL,
                `parentId` TEXT,
                `sortOrder` INTEGER NOT NULL,
                `archived` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_categories_kind ON categories(kind)")

        listOf("expenses", "purchases", "assets").forEach { table ->
            db.execSQL("ALTER TABLE $table ADD COLUMN categoryId TEXT")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_${table}_categoryId ON $table(categoryId)")
        }

        // --- the two categories the app has always had, now as real rows ---
        seedDefaultCategories(db)
        db.execSQL("UPDATE expenses SET categoryId = '$CATEGORY_NETWORK' WHERE category = 'network'")
        db.execSQL("UPDATE expenses SET categoryId = '$CATEGORY_PERSONAL' WHERE category = 'personal'")

        // Any expense value outside those two still gets a home rather than a null category.
        db.execSQL(
            """
            INSERT OR IGNORE INTO categories (id, name, kind, bucket, parentId, sortOrder, archived)
            SELECT 'cat_ex_' || hex(category), category, 'expense', category, NULL, 2, 0
              FROM (SELECT DISTINCT category FROM expenses WHERE categoryId IS NULL AND category <> '')
            """.trimIndent(),
        )
        db.execSQL(
            "UPDATE expenses SET categoryId = 'cat_ex_' || hex(category) " +
                "WHERE categoryId IS NULL AND category <> ''",
        )

        // --- free-text asset categories become rows, one per distinct value ---
        db.execSQL(
            """
            INSERT OR IGNORE INTO categories (id, name, kind, bucket, parentId, sortOrder, archived)
            SELECT 'cat_as_' || hex(category), category, 'asset', '', NULL, 0, 0
              FROM (SELECT DISTINCT category FROM assets WHERE category IS NOT NULL AND category <> '')
            """.trimIndent(),
        )
        db.execSQL(
            "UPDATE assets SET categoryId = 'cat_as_' || hex(category) " +
                "WHERE category IS NOT NULL AND category <> ''",
        )

        // --- a purchase's category is the one on the asset it created ---
        db.execSQL(
            """
            UPDATE purchases
               SET categoryId = (SELECT a.categoryId FROM assets a WHERE a.purchaseId = purchases.id LIMIT 1)
             WHERE categoryId IS NULL
            """.trimIndent(),
        )
    }
}


/**
 * The two expense categories the app has always had, as real rows.
 *
 * Called from two places that never both run for the same database: [MIGRATION_5_6] upgrades an
 * existing install, while [AppDatabase]'s `onCreate` callback covers a fresh one — a new
 * database is created directly at the current version, so no migration fires for it. Keeping
 * both paths on this one function is what stops them drifting apart.
 */
internal fun seedDefaultCategories(db: SupportSQLiteDatabase) {
    db.execSQL(
        "INSERT OR IGNORE INTO categories (id, name, kind, bucket, parentId, sortOrder, archived) " +
            "VALUES ('$CATEGORY_NETWORK', 'مصاريف الشبكة', 'expense', 'network', NULL, 0, 0)",
    )
    db.execSQL(
        "INSERT OR IGNORE INTO categories (id, name, kind, bucket, parentId, sortOrder, archived) " +
            "VALUES ('$CATEGORY_PERSONAL', 'مصاريف شخصية', 'expense', 'personal', NULL, 1, 0)",
    )
}

/**
 * Every migration this database knows how to perform, in order.
 *
 * Read the migration policy on [AppDatabase] before adding to this list. In short: additive
 * only, and each new version needs its schema JSON committed under `app/schemas/` in the same
 * change — Room validates the result of a migration against that file and refuses to open a
 * database whose shape does not match.
 *
 * Declared last on purpose: Kotlin initialises top-level properties in the order they appear
 * in the file, so an array declared above the migrations it names would be built out of nulls.
 */
internal val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_4_5,
    MIGRATION_5_6,
)
