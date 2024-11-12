package br.com.hapvida.wvhotelaria.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BiometriaFacial(
    var cdPessoa : String,
    var imagens : ArrayList<String>,
    var app : String,
    var rotacionar: String,
    var ignorarMascara: String,
    var imgQualityPersist: Number,
    val angulo: Number
): Parcelable
