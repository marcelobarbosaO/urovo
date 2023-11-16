package br.com.hapvida.wvhotelaria.utils

import android.content.Context
import android.os.Build
import android.provider.Settings

class AutoTime(context: Context) {

    private var context: Context? = context

    fun isActiveAutoTime(): Int {
        var type = 0
        type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            Settings.Global.getInt(context!!.contentResolver, Settings.Global.AUTO_TIME, 0)
        } else {
            Settings.System.getInt(context!!.contentResolver, Settings.System.AUTO_TIME, 0)
        }
        return type
    }
}
