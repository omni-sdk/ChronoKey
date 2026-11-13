package com.chronokey.passkey

import org.json.JSONObject

/**
 * 解析系统返回的注册响应 JSON，提取用于展示和入库的元信息。
 */
object PasskeyResponseParser {

    fun parseRegistration(json: String): PasskeyCoordinator.Registered? = runCatching {
        val root = JSONObject(json)
        val response = root.optJSONObject("response")
        val clientDataJson = response?.optString("clientDataJSON").orEmpty()
        val clientData = decodeClientData(clientDataJson)
        val rpId = clientData?.optString("origin")
            ?.removePrefix("https://")
            ?.removePrefix("http://")
            ?.substringBefore("/")
            ?.ifBlank { null }
            ?: root.optString("rpId").ifBlank { null }
            ?: return null
        val credentialId = root.optString("id").ifBlank {
            root.optString("rawId")
        }.ifBlank { return null }
        val account = root.optString("userHandle").ifBlank { "未知账号" }
        PasskeyCoordinator.Registered(
            rpId = rpId,
            rpName = rpId,
            account = account,
            credentialId = credentialId
        )
    }.getOrNull()

    private fun decodeClientData(base64Url: String): JSONObject? = runCatching {
        if (base64Url.isBlank()) return null
        val bytes = android.util.Base64.decode(
            base64Url,
            android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
        )
        JSONObject(String(bytes, Charsets.UTF_8))
    }.getOrNull()
}