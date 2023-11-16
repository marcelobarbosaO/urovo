package br.com.hapvida.wvhotelaria.utils

import android.annotation.SuppressLint
import java.text.SimpleDateFormat
import java.util.*

class DateTimeUtil {
    companion object {
        @SuppressLint("SimpleDateFormat")
        private val sdf = SimpleDateFormat("dd/MM/yyyy")
        @SuppressLint("SimpleDateFormat")
        private val stf = SimpleDateFormat("HH:mm")
        @SuppressLint("SimpleDateFormat")
        private val sdtf = SimpleDateFormat("dd/MM/yyyy HH:mm")

        fun simpleDateFormat(date: String): String {
            return sdf.format(Date.parse(date))
        }

        fun simpleTimeFormat(time: String): String {
            return stf.format(Date.parse(time))
        }

        fun simpleDateTimeFormat(dateTime: String): String {
            return sdtf.format(Date.parse(dateTime))
        }

        fun getCurrentDate(): String {
            return sdf.format(Date())
        }

        fun getCurrentTime(): String {
            return stf.format(Date())
        }

        fun getCurrentDateTime(): String {
            return sdtf.format(Date())
        }

        fun getSimpleDate(date: String): String {
            return if (date.isNotEmpty()) date.substring(0, 10) else ""
        }

        fun getFullDate(date: String): String {
            return if (date.isNotEmpty()) date.substring(0, 16) else ""
        }
    }
}