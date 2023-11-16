package br.com.hapvida.wvhotelaria.model.response

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BiometriaFacialResponse(

//    @SerializedName("cod")
    var cod : Int,

//    @SerializedName("result")
    var result : String,

//    @SerializedName("mensagem")
    var mensagem : String,

//    @SerializedName("imagens")
    var imagens : String

): Parcelable
