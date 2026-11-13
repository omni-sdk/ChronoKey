package com.chronokey.data.local

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * 应用数据库（schema v5）。
 *
 * 迁移策略：
 * - 禁止 fallbackToDestructiveMigration，禁止升级删库
 * - 打开前创建快照，失败时回滚快照并抛出 [MigrationFailedException]
 * - 迁移由 [Migrations.ALL] 顺序执行，幂等
 */
@Database(
    entities = [TotpItem::class, PasskeyItem::class, SshFidoItem::class, HwKeyItem::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun totpDao(): TotpDao
    abstract fun passkeyDao(): PasskeyDao
    abstract fun sshFidoDao(): SshFidoDao
    abstract fun hwKeyDao(): HwKeyDao

    companion object {
        private const val TAG = "AppDatabase"
        private const val DB_NAME = "chronokey.db"
        const val TARGET_VERSION = 5

        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: open(context).also { INSTANCE = it }
            }

        private fun open(context: Context): AppDatabase {
            val app = context.applicationContext
            val snapshot = DbSnapshot.backupIfNeeded(app, TARGET_VERSION)
            try {
                return Room.databaseBuilder(app, AppDatabase::class.java, DB_NAME)
                    .addMigrations(*Migrations.ALL)
                    .build()
            } catch (e: Exception) {
                Log.e(TAG, "open/migrate failed, rolling back", e)
                DbSnapshot.restore(app, snapshot)
                throw MigrationFailedException("数据库迁移失败，已回滚到迁移前快照，原有数据未被删除。", e)
            }
        }
    }
}

class MigrationFailedException(message: String, cause: Throwable? = null) :
    RuntimeException(message, cause)