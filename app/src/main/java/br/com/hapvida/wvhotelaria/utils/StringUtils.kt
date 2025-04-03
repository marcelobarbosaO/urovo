package br.com.hapvida.wvhotelaria.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StringUtils {

    fun replaceUrlWithPlus(url: String?): String? {
        return url?.replace(Regex("http://(.)*?/"), "")
            ?.replace(Regex("[.:/,%?&=]"), "+")
            ?.replace(Regex("[+]+"), "+")
    }

    fun isIP(text: String?): Boolean {
        val regex =
            "^((25[0-5])|(2[0-4]\\d)|(1\\d\\d)|([1-9]\\d)|\\d)(\\.((25[0-5])|(2[0-4]\\d)|(1\\d\\d)|([1-9]\\d)|\\d)){3}$"
        return !text.isNullOrEmpty() && text.matches(Regex(regex))
    }

    fun isDomain(text: String?): Boolean {
        val regex =
            "^([a-zA-Z0-9.\\-]+(:[a-zA-Z0-9.&%\\$\\-]+)*@)*((25[0-5]|2[0-4][0-9]|[0-1]?[0-9]{1,2})\\.){3}(25[0-5]|2[0-4][0-9]|[0-1]?[0-9]{1,2})|localhost|([a-zA-Z0-9\\-]+\\.)*[a-zA-Z]{2,}$"
        return !text.isNullOrEmpty() && text.matches(Regex(regex))
    }

    fun isEmpty(cs: CharSequence?): Boolean = cs.isNullOrEmpty()

    fun isNotEmpty(cs: CharSequence?): Boolean = !cs.isNullOrEmpty()

    fun trim(str: String?): String? = str?.trim()

    fun toInt(str: String?, defValue: Int = 0): Int {
        return str?.toIntOrNull() ?: defValue
    }

    fun toInt(obj: Any?): Int {
        return obj?.toString()?.toIntOrNull() ?: 0
    }

    fun toLong(obj: String?): Long {
        return obj?.toLongOrNull() ?: 0L
    }

    fun toDouble(obj: String?): Double {
        return obj?.toDoubleOrNull() ?: 0.0
    }

    fun toBool(b: String?): Boolean {
        return b?.toBooleanStrictOrNull() ?: false
    }

    fun isInt(valStr: String?): Boolean {
        return valStr?.toIntOrNull() != null
    }

    fun getTimeString(): String {
        val formatter = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault())
        return formatter.format(Date(System.currentTimeMillis()))
    }

    fun getTimeFormat(time: Long): String {
        val formatter = SimpleDateFormat("yyyy MM dd HH:mm:ss", Locale.getDefault())
        return formatter.format(Date(time))
    }

    fun isHexNumber(str: String): Boolean {
        return str.all { it in "0123456789ABCDEFabcdef" }
    }

    fun hexStringToChars(s: String): CharArray {
        return s.chunked(2)
            .map { it.toInt(16).toChar() }
            .toCharArray()
    }
}
