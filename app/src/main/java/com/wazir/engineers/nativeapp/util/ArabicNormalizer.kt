package com.wazir.engineers.nativeapp.util

import com.wazir.engineers.nativeapp.model.DeviceRecord
import com.wazir.engineers.nativeapp.model.ShopSettings
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ArabicNormalizer {
    private val random = SecureRandom()

    private val digitMap = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9'
    )

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(digitMap[ch] ?: ch)
        }
        return sb.toString()
    }

    fun normalizeArabicText(input: String): String {
        val eng = toEnglishDigits(input)
        return eng
            .replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
            .replace(Regex("[أإآ]"), "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase(Locale.ROOT)
    }

    fun normalizePhone(input: String): String {
        val digits = toEnglishDigits(input).replace(Regex("\\D"), "")
        if (digits.startsWith("00967") && digits.length >= 12) {
            return digits.substring(5)
        }
        if (digits.startsWith("967") && digits.length >= 11) {
            return digits.substring(3)
        }
        return digits
    }

    fun maskPhone(phone: String): String {
        val clean = normalizePhone(phone)
        if (clean.length <= 4) return clean
        val start = clean.take(2)
        val end = clean.takeLast(2)
        val stars = "*".repeat(maxOf(3, clean.length - 4))
        return "$start$stars$end"
    }

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun getNameSearchTokens(nameNormalized: String): List<String> {
        val words = nameNormalized.split(" ").filter { it.length >= 2 }
        val tokens = linkedSetOf<String>()
        for (w in words) {
            tokens.add("n:${w.take(2)}")
        }
        if (nameNormalized.length >= 2) {
            tokens.add("n:${nameNormalized.take(2)}")
        }
        return tokens.toList()
    }

    fun getPhonePrefixToken(phoneNormalized: String): String? {
        if (phoneNormalized.length < 7) return null
        return "p:${phoneNormalized.take(7)}"
    }

    fun safeEmailKey(email: String): String {
        return email.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")
    }

    fun generateId(prefix: String): String {
        val bytes = ByteArray(6)
        random.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "${prefix}_${System.currentTimeMillis()}_$hex"
    }

    fun nowIsoUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun nowLabelArabic(): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd · hh:mm a", Locale("ar", "YE"))
        return sdf.format(Date())
    }

    fun buildCustomerNotificationMessage(
        device: DeviceRecord,
        settings: ShopSettings,
        type: String
    ): String {
        val costText = "${device.costSAR.toInt()} ر.س / ${device.costUSD.toInt()}$ / ${device.costYER.toInt()} ر.ي"
        val template = when (type) {
            "ready" -> settings.smsTemplateReady
            "addendum" -> settings.smsTemplateAddendum
            else -> settings.smsTemplateStatus
        }
        return template
            .replace("{name}", device.customerName)
            .replace("{device}", device.deviceType)
            .replace("{status}", device.status.label)
            .replace("{cost}", costText)
            .replace("{addendum}", device.addendumDescription.ifBlank { "ملحق استثنائي أثناء الفحص" })
            .replace("{hours}", settings.workingHours)
            .replace("{link}", "رقم المتابعة: ${device.phoneNormalized}")
    }

    fun buildWhatsAppUri(phone: String, message: String): String {
        val clean = normalizePhone(phone)
        val intl = if (clean.startsWith("967")) clean else "967$clean"
        val encoded = java.net.URLEncoder.encode(message, "UTF-8")
        return "https://wa.me/$intl?text=$encoded"
    }
}
