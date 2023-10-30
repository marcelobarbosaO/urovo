package br.com.hapvida.wvhotelaria.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BiometriaFacialConsulta(

//    @SerializedName("cdPessoa")
    var cdPessoa : String,

//    @SerializedName("carregarImagens")
    var carregarImagens : String,

//    @SerializedName("app")
    var app : String
): Parcelable
