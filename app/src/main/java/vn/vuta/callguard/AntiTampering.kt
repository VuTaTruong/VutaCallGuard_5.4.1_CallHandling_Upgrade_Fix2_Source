package vn.vuta.callguard

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object AntiTampering {
    data class Check(val name: String, val ok: Boolean, val detail: String)

    fun snapshot(context: Context): List<Check> {
        val checks = mutableListOf<Check>()
        val roles = context.getSystemService(RoleManager::class.java)
        val callRole = Build.VERSION.SDK_INT >= 29 && roles?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        val smsRole = Build.VERSION.SDK_INT >= 29 && roles?.isRoleHeld(RoleManager.ROLE_SMS) == true
        val localized = VutaLocale.wrap(context)
        checks += Check(localized.getString(R.string.audit_call_screening), callRole,
            localized.getString(if (callRole) R.string.audit_role_granted else R.string.audit_call_role_missing))
        checks += Check(localized.getString(R.string.audit_sms_role), smsRole,
            localized.getString(if (smsRole) R.string.audit_role_granted else R.string.audit_sms_role_missing))
        val contacts = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        checks += Check(localized.getString(R.string.audit_contacts), contacts,
            localized.getString(if (contacts) R.string.audit_permission_granted else R.string.audit_contacts_missing))
        val notifications = if (Build.VERSION.SDK_INT >= 33) ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED else {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.areNotificationsEnabled()
        }
        checks += Check(localized.getString(R.string.audit_notifications), notifications,
            localized.getString(if (notifications) R.string.audit_notifications_allowed else R.string.audit_notifications_disabled))
        val enabled = context.getSharedPreferences(SpamPolicy.PREFS, Context.MODE_PRIVATE).getBoolean(SpamPolicy.ENABLED, true)
        checks += Check(localized.getString(R.string.audit_auto_protection), enabled,
            localized.getString(if (enabled) R.string.audit_enabled else R.string.audit_user_disabled))
        val pin = PinSecurity.configured(context)
        checks += Check(localized.getString(R.string.audit_admin_lock), pin,
            localized.getString(if (pin) R.string.audit_pin_enabled else R.string.audit_pin_missing))
        return checks
    }
}
