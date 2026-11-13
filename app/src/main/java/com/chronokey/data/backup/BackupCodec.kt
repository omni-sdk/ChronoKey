package com.chronokey.data.backup

import org.json.JSONArray
import org.json.JSONObject

/**
 * 备份包 JSON 编解码。只做结构转换，不做加解密。
 */
object BackupCodec {

    fun encode(pkg: BackupPackage): String {
        val root = JSONObject()
        root.put("version", pkg.version)
        root.put("exportedAt", pkg.exportedAt)

        val totpArr = JSONArray()
        pkg.totp.forEach { t ->
            totpArr.put(JSONObject().apply {
                put("issuer", t.issuer)
                put("account", t.account)
                put("secretCipher", t.secretCipher)
                put("period", t.period)
                put("digits", t.digits)
                put("algorithm", t.algorithm)
                put("createdAt", t.createdAt)
                put("sortOrder", t.sortOrder)
                put("enabled", t.enabled)
                put("tags", t.tags)
                put("lastUsedAt", t.lastUsedAt)
            })
        }
        root.put("totp", totpArr)

        val passArr = JSONArray()
        pkg.passkey.forEach { p ->
            passArr.put(JSONObject().apply {
                put("rpId", p.rpId)
                put("rpName", p.rpName)
                put("account", p.account)
                put("credentialId", p.credentialId)
                put("createdAt", p.createdAt)
                put("lastUsedAt", p.lastUsedAt)
                put("tags", p.tags)
            })
        }
        root.put("passkey", passArr)
        return root.toString()
    }

    fun decode(text: String): BackupPackage {
        val root = JSONObject(text)
        val totp = mutableListOf<BackupTotp>()
        root.optJSONArray("totp")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                totp += BackupTotp(
                    issuer = o.optString("issuer"),
                    account = o.optString("account"),
                    secretCipher = o.optString("secretCipher"),
                    period = o.optInt("period", 30),
                    digits = o.optInt("digits", 6),
                    algorithm = o.optString("algorithm", "SHA1"),
                    createdAt = o.optLong("createdAt"),
                    sortOrder = o.optInt("sortOrder", 0),
                    enabled = o.optBoolean("enabled", true),
                    tags = o.optString("tags", ""),
                    lastUsedAt = o.optLong("lastUsedAt", 0L)
                )
            }
        }
        val passkey = mutableListOf<BackupPasskey>()
        root.optJSONArray("passkey")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                passkey += BackupPasskey(
                    rpId = o.optString("rpId"),
                    rpName = o.optString("rpName"),
                    account = o.optString("account"),
                    credentialId = o.optString("credentialId"),
                    createdAt = o.optLong("createdAt"),
                    lastUsedAt = o.optLong("lastUsedAt", 0L),
                    tags = o.optString("tags", "")
                )
            }
        }
        return BackupPackage(
            version = root.optInt("version", 1),
            exportedAt = root.optLong("exportedAt"),
            totp = totp,
            passkey = passkey
        )
    }
}