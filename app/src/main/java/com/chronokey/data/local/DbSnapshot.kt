package com.chronokey.data.local

import android.content.Context
import android.util.Log
import java.io.File

/**
 * DbSnapshot —— 数据库迁移前快照与回滚。
 *
 * 流程：
 * 1. 打开 Room 前调用 [backupIfNeeded]，若当前库文件版本低于目标版本，复制为快照
 * 2. 迁移失败时调用 [restore]，用快照覆盖当前库文件
 * 3. 迁移成功后保留最近 3 份快照，供人工恢复
 *
 * 约束：只复制文件，不修改、不删除原库，除 [restore] 的显式回滚外。
 */
object DbSnapshot {

    private const val TAG = "DbSnapshot"
    private const val DB_NAME = "chronokey.db"
    private const val MAX_BACKUPS = 3

    private fun dir(context: Context): File =
        File(context.filesDir, "migration_backup").apply { if (!exists()) mkdirs() }

    private fun dbFile(context: Context): File =
        context.getDatabasePath(DB_NAME)

    /**
     * 若库文件存在且版本低于 [targetVersion]，创建快照。
     * @return 快照文件，无需备份时返回 null
     */
    fun backupIfNeeded(context: Context, targetVersion: Int): File? {
        return try {
            val db = dbFile(context)
            if (!db.exists()) return null
            val current = readUserVersion(db)
            if (current <= 0 || current >= targetVersion) return null
            val target = File(dir(context), "chronokey-v$current-${System.currentTimeMillis()}.db")
            db.copyTo(target, overwrite = true)
            trim(context)
            Log.i(TAG, "snapshot created: ${target.name} (v$current -> v$targetVersion)")
            target
        } catch (e: Exception) {
            Log.e(TAG, "snapshot failed", e)
            null
        }
    }

    /** 用快照覆盖当前库文件，用于迁移失败回滚。 */
    fun restore(context: Context, snapshot: File?): Boolean {
        if (snapshot == null || !snapshot.exists()) return false
        return try {
            val db = dbFile(context)
            snapshot.copyTo(db, overwrite = true)
            // 清理可能的 wal / shm 残留，避免读到旧日志
            File(db.path + "-wal").takeIf { it.exists() }?.delete()
            File(db.path + "-shm").takeIf { it.exists() }?.delete()
            Log.i(TAG, "restored from ${snapshot.name}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "restore failed", e)
            false
        }
    }

    private fun readUserVersion(db: File): Int {
        return try {
            android.database.sqlite.SQLiteDatabase.openDatabase(
                db.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            ).use { it.version }
        } catch (e: Exception) {
            Log.e(TAG, "read user_version failed", e)
            -1
        }
    }

    private fun trim(context: Context) {
        val files = dir(context).listFiles { f -> f.isFile && f.name.endsWith(".db") }
            ?.sortedByDescending { it.lastModified() } ?: return
        files.drop(MAX_BACKUPS).forEach { runCatching { it.delete() } }
    }
}