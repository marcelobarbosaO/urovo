package br.com.hapvida.wvhotelaria.utils

import android.os.Build
import br.com.hapvida.wvhotelaria.BuildConfig

class Settings private constructor() {

    companion object {
        val datasourcer = BuildConfig.DATASOURCER
    }

    object ENV {
        val BANCO = datasourcer
        val VERSION_RELEASE = Build.VERSION.RELEASE
        const val OCP_APIM_SUBSCRIPTION_KEY = "Ocp-Apim-Subscription-Key"

        fun getUrlBaseWebView(): String {
            return when (BANCO) {
                // BancoEnv.HOSPDESE.toString() -> { "file:///android_asset/index.html" } // playground
                BancoEnv.HOSPDESE.toString() -> { "https://ged-dsv.hapvida.com.br:8888/apex/hospital/f?p=220" }
                BancoEnv.HOSPHOMO.toString() -> { "https://ged-homolog.hapvida.com.br:8888/apex/hospital/f?p=220" }
                BancoEnv.HOSPPROD.toString() -> { "https://ged.hapvida.com.br:8888/apex/hospital/f?p=220" }
                else -> { "https://ged.hapvida.com.br:8888/apex/hospital2/f?p=220" } // PSC
            }
        }

        fun getValueOcpApimSubscriptionKey(): String {
            return when (BANCO) {
                BancoEnv.HOSPDESE.toString() -> { "a85979200eec4705b46b3afe281e6715" }
                BancoEnv.HOSPHOMO.toString() -> { "cc0ae9e589e34023bd93688ad00b3438" }
                BancoEnv.HOSPPROD.toString() -> { "95abf58c94cd4f1a98eff2732db12392" }
                else -> { "95abf58c94cd4f1a98eff2732db12392" } // PSC
            }
        }

        fun getUrlBaseHapCom(): String {
            return when (BANCO) {
                BancoEnv.HOSPDESE.toString() -> { "http://app-desenv.hapvida.com.br" }
                BancoEnv.HOSPHOMO.toString() -> { "http://app-homolog.hapvida.com.br" }
                BancoEnv.HOSPPROD.toString() -> { "http://app.hapvida.com.br" }
                else -> { "http://app.hapvida.com.br" } // PSC
            }
        }

        fun getUrlBaseHapNet(): String {
            return when (BANCO) {
                BancoEnv.HOSPDESE.toString() -> { "http://app-desenv.hapvida.net.br" }
                BancoEnv.HOSPHOMO.toString() -> { "http://app-homolog.hapvida.net.br" }
                BancoEnv.HOSPPROD.toString() -> { "http://app.hapvida.com.br" }
                else -> { "http://app.hapvida.com.br" } // PSC
            }
        }

        fun getUrlBaseWSBioFace(): String {
            return when (BANCO) {
                BancoEnv.HOSPDESE.toString() -> { "https://api-dev.hapvida.com.br" }
                BancoEnv.HOSPHOMO.toString() -> { "https://api-hml.hapvida.com.br" }
                BancoEnv.HOSPPROD.toString() -> { "https://api.hapvida.com.br" }
                else -> { "https://api.hapvida.com.br" } // PSC
            }
        }
    }

    private object PROXYSCRIPT {
        const val WSHOMECARE = "/wshomecare"
    }

    object URL_BASE {
        val HAPCOM = ENV.getUrlBaseHapCom()
        val HAPNET = ENV.getUrlBaseHapNet()
        val WSBIOFACE = ENV.getUrlBaseWSBioFace()
    }

    object URL_BASE_FULL {
        val WSHOMECARE = URL_BASE.HAPNET + PROXYSCRIPT.WSHOMECARE
    }

    object URL_SERVICE {
        // const val BIO_FACE_CONSULTAR =  "${URL_BASE_FULL.WSHOMECARE}/biometrias/facial/existe" // POST
        // const val BIO_FACE_VALIDAR = "${URL_BASE_FULL.WSHOMECARE}/biometrias/facial" // POST
        val BIO_WSBIOFACE_VERIFICACAO = "${URL_BASE.HAPCOM}/wsbioface/webresources/bioface/verificacao" // POST
        // const val CREATE_BY_HISTORY = "${URL_BASE.HAPCOM}/wsbiodp/rs/biodp/createbyhistory"
        val WSBIOFACE_VALIDAR = "${URL_BASE.WSBIOFACE}/bioface/liveness/verificacao"
    }

    object PATH_SERVICE {
        const val WSHOMECARE_VALIDAR_BIOMETRIA = "/wshomecare/biometrias/validarBiometria"
    }
}