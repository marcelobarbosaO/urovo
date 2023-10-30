package br.com.hapvida.wvhotelaria.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class CadastroOnlineBiometria(

    // @SerializedName("cdPessoa")
    var cdPessoa: String? = null,

    // @SerializedName("imagem")
    var imagem: String? = null,

    // @SerializedName("dedo")
    var dedo: String? = null
): Parcelable