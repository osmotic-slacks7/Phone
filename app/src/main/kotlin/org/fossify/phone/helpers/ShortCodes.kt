package org.fossify.phone.helpers

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import org.fossify.phone.extensions.config
import org.fossify.phone.models.ShortCode

const val SHORT_CODE_MAX_LENGTH = 4

/**
 * Emergency and service numbers a short code must never replace. Australia first (000, 112, 106),
 * plus the common overseas ones so a code can't hijack them when travelling.
 */
private val PROTECTED_CODES = setOf("000", "112", "106", "911", "999", "110", "119")

fun isValidShortCode(code: String) = code.length in 1..SHORT_CODE_MAX_LENGTH && code.all { it.isDigit() }

fun Context.isProtectedShortCode(code: String): Boolean {
    if (code in PROTECTED_CODES) {
        return true
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            val telephonyManager = getSystemService(TelephonyManager::class.java)
            if (telephonyManager?.isEmergencyNumber(code) == true) {
                return true
            }
        } catch (ignored: Exception) {
        }
    }
    return false
}

/** Returns the short code matching exactly what was typed, never one that shadows an emergency number. */
fun Context.findShortCode(typed: String): ShortCode? {
    if (!isValidShortCode(typed) || isProtectedShortCode(typed)) {
        return null
    }
    return config.getShortCodes().firstOrNull { it.code == typed && it.number.isNotBlank() }
}

private fun numberKey(number: String) = number.filter { it.isDigit() }.takeLast(9)

/** True when two phone numbers look like the same line, ignoring spaces and +61 / 0 prefixes. */
fun isSameNumber(first: String, second: String): Boolean {
    val a = numberKey(first)
    return a.isNotEmpty() && a == numberKey(second)
}

/** The saved short code that rings one of [numbers], if any. */
fun List<ShortCode>.findForNumbers(numbers: List<String>): ShortCode? =
    firstOrNull { code -> numbers.any { isSameNumber(it, code.number) } }
