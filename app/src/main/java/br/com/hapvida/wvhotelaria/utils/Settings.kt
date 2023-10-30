package br.com.hapvida.wvhotelaria.utils

import android.os.Build

class Settings private constructor() {

    companion object {
        const val URL_BASE_WEBVIEW = "file:///android_asset/index.html"
//        const val URL_BASE_WEBVIEW = "https://ged-dsv.hapvida.com.br:8888/apex/hospital/f?p=220" // DESENV
//        const val URL_BASE_WEBVIEW = "https://ged-homolog.hapvida.com.br:8888/apex/hospital/f?p=220" // HOMOLOG
//        const val URL_BASE_WEBVIEW = "https://ged.hapvida.com.br:8888/apex/hospital/f?p=220" // PROD
//        const val URL_BASE_WEBVIEW = "https://ged.hapvida.com.br:8888/apex/hospital2/f?p=220" // PSC
    }

    object ENV {
         val BANCO = BancoEnv.HOSPDESE.toString()
//         val BANCO = BancoEnv.HOSPHOMO.toString()
//        val BANCO = BancoEnv.HOSPPROD.toString()

        val VERSION_RELEASE = Build.VERSION.RELEASE

        const val OCP_APIM_SUBSCRIPTION_KEY = "Ocp-Apim-Subscription-Key"

        fun getValueOcpApimSubscriptionKey(): String {
            return when (BANCO) {
                BancoEnv.HOSPDESE.toString() -> { "a85979200eec4705b46b3afe281e6715" }
                BancoEnv.HOSPHOMO.toString() -> { "cc0ae9e589e34023bd93688ad00b3438" }
                else -> { "95abf58c94cd4f1a98eff2732db12392" }
            }
        }
    }

    private object PROXYSCRIPT {
        const val WSHOMECARE = "/wshomecare"
    }

    object URL_BASE {
        // LOCAL
//        const val URL_BASE = "http://0.0.0.0:8000"
//        const val URL_BASE = "http://10.1.8.57:8080/wshomecare"

        // DESENV
        const val HAPCOM = "http://app-desenv.hapvida.com.br"
        const val HAPNET = "http://app-desenv.hapvida.net.br"
        const val WSBIOFACE = "https://api-dev.hapvidalabs.net"


        // HOMOLOG
//        const val HAPCOM = "http://app-homolog.hapvida.com.br"
//        const val HAPNET = "http://app-homolog.hapvida.net.br"
//        const val WSBIOFACE = "https://api-hml.hapvidalabs.net"

        // PROD
//        const val HAPCOM = "http://app.hapvida.com.br"
//        const val HAPNET = HAPCOM
//        const val WSBIOFACE = "https://api.hapvida.com.br"
    }

    object URL_BASE_FULL {
        const val WSHOMECARE = URL_BASE.HAPNET + PROXYSCRIPT.WSHOMECARE
    }

    object URL_SERVICE {
        // const val BIO_FACE_CONSULTAR =  "${URL_BASE_FULL.WSHOMECARE}/biometrias/facial/existe" // POST
        // const val BIO_FACE_VALIDAR = "${URL_BASE_FULL.WSHOMECARE}/biometrias/facial" // POST
        const val BIO_WSBIOFACE_VERIFICACAO = "${URL_BASE.HAPCOM}/wsbioface/webresources/bioface/verificacao" // POST
        // const val CREATE_BY_HISTORY = "${URL_BASE.HAPCOM}/wsbiodp/rs/biodp/createbyhistory"
        const val WSBIOFACE_VALIDAR = "${URL_BASE.WSBIOFACE}/bioface/liveness/verificacao"
    }

    object PATH_SERVICE {
        const val WSHOMECARE_VALIDAR_BIOMETRIA = "/wshomecare/biometrias/validarBiometria"
    }
}