package com.sunrise.school

/** إعدادات مشروع Firebase الخاص بالمدرسة.
 * املأ القيم بعد إنشاء مشروع Firebase وربط تطبيق Android به.
 * لا تضع كلمات مرور المستخدمين هنا.
 */
object AppConfig {
    const val SCHOOL_NAME = "مدارس صن رايز الخاصة"
    const val FIREBASE_API_KEY = "PUT_FIREBASE_API_KEY_HERE"
    const val FIREBASE_APP_ID = "PUT_FIREBASE_APP_ID_HERE"
    const val FIREBASE_PROJECT_ID = "PUT_FIREBASE_PROJECT_ID_HERE"
    const val FIREBASE_SENDER_ID = "PUT_FIREBASE_SENDER_ID_HERE"

    fun isConfigured(): Boolean = listOf(
        FIREBASE_API_KEY, FIREBASE_APP_ID, FIREBASE_PROJECT_ID, FIREBASE_SENDER_ID
    ).all { it.isNotBlank() && !it.startsWith("PUT_") }
}
