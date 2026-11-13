package com.chronokey.passkey

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CreateCredentialResponse
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialException
import com.chronokey.util.LocalLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Passkey 协调器（P1：发起 + 回执；P2：元信息入库）。
 *
 * 设计说明：
 * - 使用 Android 官方 CredentialManager 发起注册/认证，系统 UI 负责
 *   BLE 混合传输（caBLE）、生物识别、私钥生成与托管
 * - 本类不自行实现 CTAP2/caBLE 传输层，也不接触私钥
 * - 系统返回的 credentialId 与 RP 元信息交给上层入库展示
 */
class PasskeyCoordinator(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val manager by lazy { CredentialManager.create(context) }

    data class Registered(
        val rpId: String,
        val rpName: String,
        val account: String,
        val credentialId: String
    )

    /**
     * 发起注册。requestJson 需为 WebAuthn PublicKeyCredentialCreationOptions 的 JSON。
     */
    fun register(
        activity: Activity,
        requestJson: String,
        onResult: (Registered) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!PasskeySupport.isAvailable()) {
            onError(PasskeySupport.unavailableReason() ?: "通行密钥不可用")
            return
        }
        scope.launch {
            try {
                val response: CreateCredentialResponse = manager.createCredential(
                    context = activity,
                    request = CreatePublicKeyCredentialRequest(requestJson)
                )
                val json = (response as? androidx.credentials.CreatePublicKeyCredentialResponse)
                    ?.registrationResponseJson
                    ?: run {
                        onError("系统返回为空")
                        return@launch
                    }
                val meta = PasskeyResponseParser.parseRegistration(json)
                if (meta == null) {
                    onError("无法解析注册结果")
                    return@launch
                }
                LocalLogger.log(context, "PASSKEY_REGISTER", "rp=${meta.rpId}")
                onResult(meta)
            } catch (e: CreateCredentialException) {
                Log.e(TAG, "createCredential failed", e)
                LocalLogger.log(context, "PASSKEY_REGISTER_FAIL", e.type)
                onError(friendlyMessage(e.type))
            } catch (e: Exception) {
                Log.e(TAG, "register unexpected", e)
                LocalLogger.log(context, "PASSKEY_REGISTER_FAIL", e.javaClass.simpleName)
                onError("注册失败：${e.message ?: "未知错误"}")
            }
        }
    }

    /** 发起认证（登录断言）。 */
    fun authenticate(
        activity: Activity,
        requestJson: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!PasskeySupport.isAvailable()) {
            onError(PasskeySupport.unavailableReason() ?: "通行密钥不可用")
            return
        }
        scope.launch {
            try {
                val response = manager.getCredential(
                    context = activity,
                    request = GetCredentialRequest(
                        listOf(GetPublicKeyCredentialOption(requestJson))
                    )
                )
                val pk = response.credential as? PublicKeyCredential
                val json = pk?.authenticationResponseJson ?: run {
                    onError("系统返回为空")
                    return@launch
                }
                LocalLogger.log(context, "PASSKEY_AUTH", "ok")
                onResult(json)
            } catch (e: GetCredentialException) {
                Log.e(TAG, "getCredential failed", e)
                LocalLogger.log(context, "PASSKEY_AUTH_FAIL", e.type)
                onError(friendlyMessage(e.type))
            } catch (e: Exception) {
                Log.e(TAG, "auth unexpected", e)
                LocalLogger.log(context, "PASSKEY_AUTH_FAIL", e.javaClass.simpleName)
                onError("认证失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private fun friendlyMessage(type: String?): String = when {
        type == null -> "操作失败"
        type.contains("NoCredential", true) -> "没有可用的通行密钥"
        type.contains("Cancellation", true) -> "已取消"
        type.contains("Interrupted", true) -> "操作被中断"
        type.contains("Provider", true) -> "系统凭据服务暂不可用，请确认已开启屏幕锁"
        else -> "操作失败（$type）"
    }

    private companion object {
        const val TAG = "PasskeyCoordinator"
    }
}