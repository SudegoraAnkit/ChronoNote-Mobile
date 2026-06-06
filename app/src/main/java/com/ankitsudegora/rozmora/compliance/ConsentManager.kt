package com.ankitsudegora.rozmora.compliance

import android.content.Context
import android.content.SharedPreferences

class ConsentManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("rozmora_compliance_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_CONSENT_GRANTED = "consent_granted"
    }

    fun isConsentGranted(): Boolean {
        return prefs.getBoolean(KEY_CONSENT_GRANTED, false)
    }

    fun setConsentGranted(granted: Boolean) {
        prefs.edit().putBoolean(KEY_CONSENT_GRANTED, granted).apply()
    }

    fun clearAllConsent() {
        prefs.edit().clear().apply()
    }
}
