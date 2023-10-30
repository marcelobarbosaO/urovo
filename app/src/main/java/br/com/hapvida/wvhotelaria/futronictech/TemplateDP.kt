package br.com.hapvida.wvhotelaria.futronictech

class TemplateDP : ITemplate {

    override val template: ByteArray

    override val nistQuality: Int

    override val id: String

    constructor(template: ByteArray, quality: Int) {
        this.template = template
        this.nistQuality = quality
        this.id = null.toString()
    }

    constructor(template: ByteArray, quality: Int, id: String) {
        this.template = template
        this.nistQuality = quality
        this.id = id
    }


}