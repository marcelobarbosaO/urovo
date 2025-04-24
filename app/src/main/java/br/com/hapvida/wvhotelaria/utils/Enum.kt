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
    POSITIVA(2), // Verificação Positiva
    NEGATIVA(3), // Verificação Negativa
    PESSOA_NAO_ENCONTRADA(8),
    ROSTO_NAO_ENCONTRADO(10),
    CADASTRO_BIO_NAO_ENCONTRADO(9),
    FOTO_FALSA_DETECTADA(812)
}

enum class ConsultaBioFace(val value: Int) {
    POSITIVA(5), // Pessoa Cadastrada
    NEGATIVA(4) // Pessoa Não Cadastrada
}

enum class DeviceType {
    DEVICE_UROVO,
    DEVICE_SAMSUNG,
    UNKNOWN
}