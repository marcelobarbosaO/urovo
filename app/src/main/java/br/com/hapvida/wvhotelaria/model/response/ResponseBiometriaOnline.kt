package br.com.hapvida.wvhotelaria.model.response

import br.com.hapvida.wvhotelaria.model.ResultadoBiometriaOnline
import com.google.gson.annotations.SerializedName

data class ResponseBiometriaOnline(

    @SerializedName("result")
    var result: ResultadoBiometriaOnline? = null
)