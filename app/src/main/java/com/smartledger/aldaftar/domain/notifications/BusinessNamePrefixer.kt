package com.smartledger.aldaftar.domain.notifications

/**
 * محرك تطبيق بادئة اسم النشاط التجاري على رسائل المعاملات والكشوفات.
 * القواعد الصارمة:
<<<<<<< HEAD
 * - إذا كان اسم النشاط مدخلاً وغير فارغ: يضاف الاسم في بداية الرسالة بخط سميك بارز (*اسم المحل:*) للرسائل المنسقة،
 *   وبدون علامات التنسيق (اسم المحل:) للرسائل النصية العادية SMS.
=======
 * - إذا كان اسم النشاط مدخلاً وغير فارغ: يضاف الاسم في بداية الرسالة بخط سميك بارز (*اسم المحل:*)
 *   بدون أي رمز متجر إضافي.
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
 * - إذا لم يكن مدخلاً أو كان فارغاً: يبقى النص الأساسي حرفياً كما هو دون أي تغيير.
 */
object BusinessNamePrefixer {

    fun prefix(message: String, businessName: String?, isRichText: Boolean = true): String {
        val cleanName = businessName?.trim()
        return if (!cleanName.isNullOrBlank()) {
            if (isRichText) {
                "*$cleanName:*\n$message"
            } else {
<<<<<<< HEAD
                "$cleanName:\n$message"
=======
                "*$cleanName:*\n$message"
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
            }
        } else {
            message
        }
    }
}
