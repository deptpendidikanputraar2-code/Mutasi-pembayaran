package com.example.ui.auth

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.TealSecondary

enum class UserRole(
    val label: String,
    val badgeLabel: String,
    val subtitle: String,
    val defaultOperatorName: String,
    val accentColor: Color,
    val icon: ImageVector
) {
    ADMIN(
        label = "Admin",
        badgeLabel = "ADMIN",
        subtitle = "Akses penuh: Input Offline, Monitoring, Simulator Webhook & API/GAS",
        defaultOperatorName = "Admin Koperasi",
        accentColor = EmeraldPrimary,
        icon = Icons.Filled.AdminPanelSettings
    ),
    PANITIA(
        label = "Panitia",
        badgeLabel = "PANITIA",
        subtitle = "Operasional lapangan: Input Order Offline, Monitoring & Kirim Tagihan WA",
        defaultOperatorName = "Panitia Seragam",
        accentColor = TealSecondary,
        icon = Icons.Filled.Groups
    ),
    WALI_SANTRI(
        label = "Wali Santri",
        badgeLabel = "WALI SANTRI",
        subtitle = "Portal wali: Pantau tagihan santri, status LUNAS & pemesanan mandiri",
        defaultOperatorName = "Wali Santri",
        accentColor = IndigoAccent,
        icon = Icons.Filled.FamilyRestroom
    );

    companion object {
        fun fromStored(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: ADMIN
    }
}

enum class BiometricHardwareStatus {
    READY,
    NONE_ENROLLED,
    UNAVAILABLE
}

object BiometricPreferences {
    private const val PREFS_NAME = "orderpay_biometric_prefs"
    private const val KEY_ROLE = "selected_role"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_lock_enabled"

    fun getSelectedRole(context: Context): UserRole {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return UserRole.fromStored(prefs.getString(KEY_ROLE, UserRole.ADMIN.name))
    }

    fun setSelectedRole(context: Context, role: UserRole) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ROLE, role.name).apply()
    }

    fun isBiometricLockEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
    }

    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

fun checkBiometricHardware(context: Context): BiometricHardwareStatus {
    val manager = BiometricManager.from(context)
    val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
    } else {
        BiometricManager.Authenticators.BIOMETRIC_WEAK
    }

    return when (manager.canAuthenticate(authenticators)) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricHardwareStatus.READY
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricHardwareStatus.NONE_ENROLLED
        else -> BiometricHardwareStatus.UNAVAILABLE
    }
}

fun launchBiometricPrompt(
    activity: FragmentActivity,
    role: UserRole,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            super.onAuthenticationError(errorCode, errString)
            if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                errorCode == BiometricPrompt.ERROR_CANCELED
            ) {
                onCancelled()
            } else {
                onError(errString.toString())
            }
        }

        override fun onAuthenticationFailed() {
            super.onAuthenticationFailed()
            onError("Biometrik tidak cocok. Silakan coba tempelkan jari atau wajah lagi.")
        }
    }

    val prompt = BiometricPrompt(activity, executor, callback)
    val builder = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Login Biometrik — ${role.label}")
        .setSubtitle("Verifikasi identitas Anda untuk masuk ke ruang ${role.label} OrderPay")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        builder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } else {
        builder
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .setNegativeButtonText("Batal")
    }

    try {
        prompt.authenticate(builder.build())
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Gagal membuka dialog biometrik perangkat.")
    }
}

fun openBiometricEnrollSettings(context: Context): Boolean {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
            putExtra(
                Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        }
    } else {
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    }

    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
            true
        } catch (_: Exception) {
            false
        }
    }
}
