package com.chronokey.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库迁移集合。
 *
 * 硬性规则：
 * - 顺序执行，幂等设计，多次执行不破坏数据
 * - 禁止 DROP TABLE / TRUNCATE / 删除库文件
 * - 旧字段自动映射，缺失字段填充默认值
 */
object Migrations {

    /** v1 -> v2：TOTP 新增启停/类型/标签/最后使用；新建 passkey_items。 */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE totp_items ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE totp_items ADD COLUMN type TEXT NOT NULL DEFAULT 'TOTP'")
            db.execSQL("ALTER TABLE totp_items ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE totp_items ADD COLUMN lastUsedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS passkey_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    rpId TEXT NOT NULL,
                    rpName TEXT NOT NULL,
                    account TEXT NOT NULL,
                    credentialId TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    lastUsedAt INTEGER NOT NULL,
                    tags TEXT NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    /** v2 -> v3：passkey_items 增加 source，区分系统凭据与扫码登记。 */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE passkey_items ADD COLUMN source TEXT NOT NULL DEFAULT '${PasskeyItem.SOURCE_SYSTEM}'"
            )
        }
    }

    /** v3 -> v4：passkey_items 增加 rawPayload，保存二维码原始文本。 */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE passkey_items ADD COLUMN rawPayload TEXT NOT NULL DEFAULT ''"
            )
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
}