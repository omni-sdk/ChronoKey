package com.chronokey.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库迁移集合。
 *
 * 硬性规则（来自需求文档第四节）：
 * - 顺序执行，幂等设计，多次执行不破坏数据
 * - 禁止 DROP TABLE / TRUNCATE / 删除库文件
 * - 旧字段自动映射，缺失字段填充默认值
 */
object Migrations {

    /**
     * v1 -> v2：
     * - totp_items 增加 enabled、type、tags、lastUsedAt 四个字段，全部带默认值
     * - 新建 passkey_items 表（仅元信息）
     * - 不修改 secret 密文，Keystore 别名不变，旧密文可继续解密
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE totp_items ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE totp_items ADD COLUMN type TEXT NOT NULL DEFAULT 'TOTP'"
            )
            db.execSQL(
                "ALTER TABLE totp_items ADD COLUMN tags TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE totp_items ADD COLUMN lastUsedAt INTEGER NOT NULL DEFAULT 0"
            )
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

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}