package com.example.utils

/**
 * بحث عربي عملي: بيخلي البحث يلاقي الكلمة سواء اتكتبت بهمزة أو من غيرها،
 * بـ ة أو ه، بـ ى أو ي، بأرقام عربية أو إنجليزية، بمسافات زيادة أو حركات.
 */
object ArabicText {

    private val DIACRITICS =
        Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06DC\\u06DF-\\u06E8\\u06EA-\\u06ED]")
    private val SPACES = Regex("[\\s\\u00A0]+")

    /** توحيد شكل النص قبل المقارنة. */
    fun normalize(input: String?): String {
        if (input.isNullOrBlank()) return ""
        var s = DIACRITICS.replace(input, "")
        s = s.replace("\u0640", "")       // ـ التطويل
        s = s.replace("\u0623", "\u0627") // أ
        s = s.replace("\u0625", "\u0627") // إ
        s = s.replace("\u0622", "\u0627") // آ
        s = s.replace("\u0671", "\u0627") // ٱ
        s = s.replace("\u0649", "\u064A") // ى -> ي
        s = s.replace("\u0626", "\u064A") // ئ -> ي
        s = s.replace("\u0624", "\u0648") // ؤ -> و
        s = s.replace("\u0629", "\u0647") // ة -> ه
        val digits = StringBuilder(s.length)
        for (ch in s) {
            val mapped = when (ch) {
                in '\u0660'..'\u0669' -> '0' + (ch - '\u0660') // ٠١٢٣
                in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0') // ۰۱۲۳
                else -> ch
            }
            digits.append(mapped)
        }
        s = digits.toString().lowercase()
        s = SPACES.replace(s, " ")
        return s.trim()
    }

    /**
     * هل الاستعلام يطابق أي من الحقول؟ بيقبل ترتيب كلمات مختلف،
     * ومسافات زيادة، واختلاف الهمزة والتاء المربوطة والياء.
     */
    fun matches(query: String?, vararg fields: String?): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        val haystack = fields.joinToString(" ") { normalize(it) }
        if (haystack.isEmpty()) return false
        if (haystack.contains(q)) return true
        val tokens = q.split(' ').filter { it.isNotEmpty() }
        return tokens.isNotEmpty() && tokens.all { haystack.contains(it) }
    }
}
