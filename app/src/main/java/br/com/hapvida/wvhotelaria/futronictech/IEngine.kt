package br.com.hapvida.wvhotelaria.futronictech

import java.util.*

interface IEngine {

    fun createTemplateFromRawImage(raw: ByteArray, width: Int, height: Int, res: Int): ITemplate
    fun setListForIdentify(list: List<ITemplate>)
    fun identify(template: ITemplate): String
    fun uploadVerificacao(id: String, img: RawImage, datahora: Calendar)

}
