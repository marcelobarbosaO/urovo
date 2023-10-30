package br.com.hapvida.wvhotelaria.utils

enum class BancoEnv {
    HOSPDESE,
    HOSPHOMO,
    HOSPPROD
}

enum class DataSourceEnv {
    HAP,
    SCHOSP
}

enum class VerificacaoBioFace(val value: Int) {
    POSITIVA(2), // Verificação positiva
    NEGATIVA(3), // Verificação negativa
    PESSOA_NAO_ENCONTRADA(8),
    ROSTO_NAO_ENCONTRADO(10),
    CADASTRO_BIO_NAO_ENCONTRADO(9),
    FOTO_FALSA_DETECTADA(812)
}

enum class ConsultaBioFace(val value: Int) {
    POSITIVA(5), // Pessoa cadastrada􏰍􏰁
    NEGATIVA(4) // Pessoa não Cadastrada
}
