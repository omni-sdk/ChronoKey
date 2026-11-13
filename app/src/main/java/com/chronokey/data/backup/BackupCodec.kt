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

        root.put("totp", JSONArray().apply {
            pkg.totp.forEach { t ->
                put(JSONObject().apply {
                    put("issuer", t.issuer)
                    put("account", t.account)
                    put("secretCipher", t.secretCipher)
                    put("period", t.period)
                    put("digits", t.digits)
                    put("algorithm", t.algorithm)
                    put("createdAt", t.createdAt)
                    put("sortOrder", t.sortOrder)
                    put("enabled", t.enabled)
                    put("type", t.type)
                    put("tags", t.tags)
                    put("lastUsedAt", t.lastUsedAt)
                    put("counter", t.counter)
                })
            }
        })

        root.put("passkey", JSONArray().apply {
            pkg.passkey.forEach { p ->
                put(JSONObject().apply {
                    put("rpId", p.rpId)
                    put("rpName", p.rpName)
                    put("account", p.account)
                    put("credentialId", p.credentialId)
                    put("createdAt", p.createdAt)
                    put("lastUsedAt", p.lastUsedAt)
                    put("tags", p.tags)
                    put("source", p.source)
                    put("rawPayload", p.rawPayload)
                })
            }
        })

        root.put("sshFido", JSONArray().apply {
            pkg.sshFido.forEach { s ->
                put(JSONObject().apply {
                    put("label", s.label)
                    put("publicKey", s.publicKey)
                    put("application", s.application)
                    put("pinPolicy", s.pinPolicy)
                    put("touchPolicy", s.touchPolicy)
                    put("deviceId", s.deviceId)
                    put("tags", s.tags)
                    put("note", s.note)
                    put("createdAt", s.createdAt)
                    put("lastUsedAt", s.lastUsedAt)
                })
            }
        })

        root.put("hwKey", JSONArray().apply {
            pkg.hwKey.forEach { k ->
                put(JSONObject().apply {
                    put("model", k.model)
                    put("serial", k.serial)
                    put("boundSite", k.boundSite)
                    put("location", k.location)
                    put("recoveryCodes", k.recoveryCodes)
                    put("rotateAt", k.rotateAt)
                    put("note", k.note)
                    put("tags", k.tags)
                    put("lost", k.lost)
                    put("createdAt", k.createdAt)
                    put("updatedAt", k.updatedAt)
                })
            }
        })
        return root.toString()
    }

    fun decode(text: String): BackupPackage {
        val root = JSONObject(text)

        val totp = root.optJSONArray("totp")?.mapObjects { o ->
            BackupTotp(
                issuer = o.optString("issuer"),
                account = o.optString("account"),
                secretCipher = o.optString("secretCipher"),
                period = o.optInt("period", 30),
                digits = o.optInt("digits", 6),
                algorithm = o.optString("algorithm", "SHA1"),
                createdAt = o.optLong("createdAt"),
                sortOrder = o.optInt("sortOrder", 0),
                enabled = o.optBoolean("enabled", true),
                type = o.optString("type", "TOTP"),
                tags = o.optString("tags", ""),
                lastUsedAt = o.optLong("lastUsedAt", 0L),
                counter = o.optLong("counter", 0L)
            )
        } ?: emptyList()

        val passkey = root.optJSONArray("passkey")?.mapObjects { o ->
            BackupPasskey(
                rpId = o.optString("rpId"),
                rpName = o.optString("rpName"),
                account = o.optString("account"),
                credentialId = o.optString("credentialId"),
                createdAt = o.optLong("createdAt"),
                lastUsedAt = o.optLong("lastUsedAt", 0L),
                tags = o.optString("tags", ""),
                source = o.optString("source", "SYSTEM"),
                rawPayload = o.optString("rawPayload", "")
            )
        } ?: emptyList()

        val ssh = root.optJSONArray("sshFido")?.mapObjects { o ->
            BackupSshFido(
                label = o.optString("label"),
                publicKey = o.optString("publicKey"),
                application = o.optString("application", "ssh:"),
                pinPolicy = o.optString("pinPolicy", "once"),
                touchPolicy = o.optString("touchPolicy", "always"),
                deviceId = o.optString("deviceId", ""),
                tags = o.optString("tags", ""),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt"),
                lastUsedAt = o.optLong("lastUsedAt", 0L)
            )
        } ?: emptyList()

        val hw = root.optJSONArray("hwKey")?.mapObjects { o ->
            BackupHwKey(
                model = o.optString("model"),
                serial = o.optString("serial", ""),
                boundSite = o.optString("boundSite", ""),
                location = o.optString("location", ""),
                recoveryCodes = o.optString("recoveryCodes", ""),
                rotateAt = o.optLong("rotateAt", 0L),
                note = o.optString("note", ""),
                tags = o.optString("tags", ""),
                lost = o.optBoolean("lost", false),
                createdAt = o.optLong("createdAt"),
                updatedAt = o.optLong("updatedAt")
            )
        } ?: emptyList()

        return BackupPackage(
            version = root.optInt("version", 1),
            exportedAt = root.optLong("exportedAt"),
            totp = totp,
            passkey = passkey,
            sshFido = ssh,
            hwKey = hw
        )
    }

    private fun <T> JSONArray.mapObjects(block: (JSONObject) -> T): List<T> {
        val out = ArrayList<T>(length())
        for (i in 0 until length()) out.add(block(getJSONObject(i)))
        return out
    }
}