package com.chronokey.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.chronokey.util.LocalLogger

/**
 * 应用锁：基于 BiometricPrompt，支持指纹/人脸/设备凭据。
 *
 * 约束：
 * - 设备无生物识别时回退设备凭据（PIN/图案/密码）
 * - 锁状态仅内存保存，进程重启即重新锁定
 * - 切后台超过 30 秒自动锁定
 */
object LockManager {

    private const val LOCK_TIMEOUT_MS = 30_000L
    private var lastBackgroundAt = 0L
    private var unlocked = false

    fun canAuthenticate(context: Context): Boolean {
        val bm = BiometricManager.from(context)
        return bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isUnlocked(): Boolean = unlocked

    fun markUnlocked() {
        unlocked = true
    }

    fun onBackground() {
        lastBackgroundAt = System.currentTimeMillis()
    }

    fun shouldLockOnForeground(): Boolean {
        if (!unlocked) return true
        return System.currentTimeMillis() - lastBackgroundAt > LOCK_TIMEOUT_MS
    }

    fun lock() {
        unlocked = false
    }

    fun authenticate(activity: FragmentActivity, onSuccess: () -> Unit, onFail: (String) -> Unit) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                    LocalLogger.log(activity, "UNLOCK", "success")
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    LocalLogger.log(activity, "UNLOCK", "error $errorCode")
                    onFail(errString.toString())
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("解锁 ChronoKey")
            .setSubtitle("验证身份以查看凭据")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }
}