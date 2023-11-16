package br.com.hapvida.wvhotelaria.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ResultadoBiometriaOnline(
    // @SerializedName("cStat")
    var cStat: String? = null,

    // @SerializedName("xMotivo")
    var xMotivo: String? = null
): Parcelable