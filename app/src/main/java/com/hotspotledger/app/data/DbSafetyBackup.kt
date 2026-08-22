package com.hotspotledger.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "DbSafetyBackup"
private const val BACKUP_DIR = "db-backups"
private const val KEEP_BACKUPS = 3
private const val UNKNOWN_VERSION = -1

/**
 * The main file plus its write-ahead log and shared-memory sidecars. Copying the `.db`
 * on its own is not a backup: under WAL journalling the most recent committed
 * transactions may live entirely in `-wal` and would be lost.
 */
private val DB_SUFFIXES = listOf("", "-wal", "-shm")

/**
 * Copies the database aside before Room is allowed to open — and therefore migrate — it.
 *
 * The on-disk schema version is read straight from the SQLite header rather than tracked in
 * preferences, so this holds no state of its own that could drift out of step with reality:
 * it is a pure function of what is actually on disk, and it is idempotent.
 *
 * A copy is taken whenever the file's version differs from [DB_VERSION] in *either*
 * direction, and also when the version cannot be read at all — an unreadable database is
 * precisely when a copy is worth the most.
 *
 * Failures are logged and swallowed. A backup that cannot be written must not stop the app
 * from launching, and the migration it guards is itself transactional.
 */
internal fun backUpBeforeUpgrade(context: Context) {
    try {
        val dbFile = context.getDatabasePath(DB_NAME)
        if (!dbFile.exists()) return // fresh install — nothing to protect yet

        val onDisk = readSchemaVersion(dbFile)
        if (onDisk == DB_VERSION) return // Room has no migration to run, so nothing can be lost

        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val label = if (onDisk == UNKNOWN_VERSION) "unknown" else onDisk.toString()
        val dest = File(context.filesDir, "$BACKUP_DIR/v$label-$stamp").apply { mkdirs() }

        DB_SUFFIXES.forEach { suffix ->
            val src = File(dbFile.path + suffix)
            if (src.exists()) src.copyTo(File(dest, dbFile.name + suffix), overwrite = true)
        }
        Log.i(TAG, "backed up db v$label -> ${dest.name} before upgrade to v$DB_VERSION")

        prune(File(context.filesDir, BACKUP_DIR))
    } catch (t: Throwable) {
        Log.w(TAG, "pre-migration backup failed — continuing to open the database", t)
    }
}

/** Reads `user_version` — the value Room stores its schema version in — without going through Room. */
private fun readSchemaVersion(dbFile: File): Int = try {
    SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { it.version }
} catch (t: Throwable) {
    Log.w(TAG, "could not read schema version from ${dbFile.name}", t)
    UNKNOWN_VERSION
}

/** Keeps the [KEEP_BACKUPS] most recent snapshots so the guard cannot fill the device. */
private fun prune(root: File) {
    val snapshots = root.listFiles()?.filter { it.isDirectory }.orEmpty()
    if (snapshots.size <= KEEP_BACKUPS) return
    snapshots.sortedByDescending { it.lastModified() }
        .drop(KEEP_BACKUPS)
        .forEach { it.deleteRecursively() }
}
