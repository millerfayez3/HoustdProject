package com.houstd.app.util

import android.content.Context
import android.content.SharedPreferences

object PrefsManager {
    private const val PREFS_NAME = "houstd_prefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_USER_PHONE = "user_phone"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_PROFILE_IMAGE = "profile_image"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
    private const val KEY_THEME_MODE = "theme_mode"

    private const val KEY_USER_SIGNATURE = "user_signature"
    private const val KEY_USER_ID_FRONT = "user_id_front"
    private const val KEY_USER_ID_BACK = "user_id_back"

    private const val KEY_AUTH_TOKEN = "auth_token"
    private const val KEY_USER_GENDER = "user_gender"
    private const val KEY_LAST_NOTIFIED_ID = "last_notified_id"
    private const val KEY_LAST_UNREAD_CHAT_COUNT = "last_unread_chat_count"

    fun setAuthToken(context: Context, token: String?) =
        getPrefs(context).edit().apply {
            if (token.isNullOrBlank()) remove(KEY_AUTH_TOKEN) else putString(KEY_AUTH_TOKEN, token)
        }.apply()

    fun getAuthToken(context: Context): String? =
        getPrefs(context).getString(KEY_AUTH_TOKEN, null)?.takeIf { it.isNotBlank() }

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setLoggedIn(context: Context, value: Boolean) =
        getPrefs(context).edit().putBoolean(KEY_IS_LOGGED_IN, value).apply()

    fun isLoggedIn(context: Context): Boolean =
        getPrefs(context).getBoolean(KEY_IS_LOGGED_IN, false)

    fun setUserRole(context: Context, role: String) =
        getPrefs(context).edit().putString(KEY_USER_ROLE, role).apply()

    fun getUserRole(context: Context): String =
        getPrefs(context).getString(KEY_USER_ROLE, "student") ?: "student"

    fun setUserName(context: Context, name: String) =
        getPrefs(context).edit().putString(KEY_USER_NAME, name).apply()

    fun getUserName(context: Context): String =
        getPrefs(context).getString(KEY_USER_NAME, "") ?: ""

    fun setUserEmail(context: Context, email: String) =
        getPrefs(context).edit().putString(KEY_USER_EMAIL, email).apply()

    fun getUserEmail(context: Context): String =
        getPrefs(context).getString(KEY_USER_EMAIL, "") ?: ""

    fun setUserPhone(context: Context, phone: String) =
        getPrefs(context).edit().putString(KEY_USER_PHONE, phone).apply()

    fun getUserPhone(context: Context): String =
        getPrefs(context).getString(KEY_USER_PHONE, "") ?: ""

    fun setUserId(context: Context, id: Int) =
        getPrefs(context).edit().putInt(KEY_USER_ID, id).apply()

    fun getUserId(context: Context): Int =
        getPrefs(context).getInt(KEY_USER_ID, 1)

    fun setOnboardingDone(context: Context, value: Boolean) =
        getPrefs(context).edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    fun isOnboardingDone(context: Context): Boolean =
        getPrefs(context).getBoolean(KEY_ONBOARDING_DONE, false)

    fun setLastNotifiedId(context: Context, id: Int) =
        getPrefs(context).edit().putInt(KEY_LAST_NOTIFIED_ID, id).apply()

    fun getLastNotifiedId(context: Context): Int =
        getPrefs(context).getInt(KEY_LAST_NOTIFIED_ID, 0)

    fun setLastUnreadChatCount(context: Context, count: Int) =
        getPrefs(context).edit().putInt(KEY_LAST_UNREAD_CHAT_COUNT, count).apply()

    fun getLastUnreadChatCount(context: Context): Int =
        getPrefs(context).getInt(KEY_LAST_UNREAD_CHAT_COUNT, 0)

    fun setUserGender(context: Context, gender: String) =
        getPrefs(context).edit().putString(KEY_USER_GENDER, gender).apply()

    fun getUserGender(context: Context): String =
        getPrefs(context).getString(KEY_USER_GENDER, "male") ?: "male"


    fun setLanguage(context: Context, lang: String) =
        getPrefs(context).edit().putString(KEY_LANGUAGE, lang).apply()

    fun getLanguage(context: Context): String =
        getPrefs(context).getString(KEY_LANGUAGE, "en") ?: "en"

    fun setProfileImage(context: Context, uri: String) =
        getPrefs(context).edit().putString(KEY_PROFILE_IMAGE, uri).apply()

    fun getProfileImage(context: Context): String =
        getPrefs(context).getString(KEY_PROFILE_IMAGE, "") ?: ""

    fun setBiometricEnabled(context: Context, enabled: Boolean) =
        getPrefs(context).edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()

    fun isBiometricEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setThemeMode(context: Context, mode: Int) =
        getPrefs(context).edit().putInt(KEY_THEME_MODE, mode).apply()

    fun getThemeMode(context: Context): Int =
        getPrefs(context).getInt(KEY_THEME_MODE, 0) // Default: 0 (System)

    fun setUserSignature(context: Context, signature: String) =
        getPrefs(context).edit().putString(KEY_USER_SIGNATURE, signature).apply()

    fun getUserSignature(context: Context): String =
        getPrefs(context).getString(KEY_USER_SIGNATURE, "") ?: ""

    fun setUserIdFront(context: Context, uri: String) =
        getPrefs(context).edit().putString(KEY_USER_ID_FRONT, uri).apply()

    fun getUserIdFront(context: Context): String =
        getPrefs(context).getString(KEY_USER_ID_FRONT, "") ?: ""

    fun setUserIdBack(context: Context, uri: String) =
        getPrefs(context).edit().putString(KEY_USER_ID_BACK, uri).apply()

    fun getUserIdBack(context: Context): String =
        getPrefs(context).getString(KEY_USER_ID_BACK, "") ?: ""

    fun logout(context: Context) {
        getPrefs(context).edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, false)
            remove(KEY_USER_ROLE)
            remove(KEY_USER_NAME)
            remove(KEY_USER_EMAIL)
            remove(KEY_USER_PHONE)
            remove(KEY_PROFILE_IMAGE)
            remove(KEY_AUTH_TOKEN)
            remove(KEY_USER_ID)
            remove(KEY_USER_SIGNATURE)
            remove(KEY_USER_ID_FRONT)
            remove(KEY_USER_ID_BACK)
        }.apply()
    }
}
