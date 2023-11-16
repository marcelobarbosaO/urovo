package br.com.hapvida.wvhotelaria.futronictech

import android.annotation.SuppressLint
import android.util.Log
import com.digitalpersona.uareu.*
import com.digitalpersona.uareu.dpfj.QualityImpl
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class EngineImpl : IEngine {
    private val TAG = "EngineImpl"
    private var list: List<ITemplate>? = null
    private val importer = UareUGlobal.GetImporter()
    private val engine = UareUGlobal.GetEngine()
    private var fmds: Array<Fmd?>? = null
    private val mapIndexFmd = HashMap<Int, ITemplate>()

    override fun createTemplateFromRawImage(
        raw: ByteArray,
        width: Int,
        height: Int,
        res: Int
    ): ITemplate {
        try {
            val fid = importer.ImportRaw(
                raw,
                width,
                height,
                res,
                0,
                1,
                Fid.Format.ISO_19794_4_2005,
                res,
                false
            )
            val fmd = engine.CreateFmd(fid, Fmd.Format.ISO_19794_2_2005)
            val quality = QualityImpl()
            // Log.i("EngineImpl", "raw = " + raw.size)
            // Log.i("EngineImpl", "raw = $raw")
            // Log.i("EngineImpl", "width = $width")
            // Log.i("EngineImpl", "height = $height")
            // Log.i("EngineImpl", "res = $res")
            val nist = quality.NfiqFid(fid, 0, Quality.QualityAlgorithm.QUALITY_NFIQ_NIST)
            return TemplateDP(fmd.data, nist)
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        val iTemplate: ITemplate? = null
        return iTemplate!!
    }

    override fun setListForIdentify(list: List<ITemplate>) {
        this.list = list
        val results = arrayOfNulls<Fmd>(list.size)
        this.fmds = results //as Array<Fmd>
        for (i in list.indices) {
            val dp = list[i].template
            try {
                fmds!![i] =
                    importer.ImportFmd(dp, Fmd.Format.ISO_19794_2_2005, Fmd.Format.ISO_19794_2_2005)
                mapIndexFmd[i] = list[i]
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
        // Log.i(TAG, "fmds.length : " + this.fmds!!.size)
    }

    override fun identify(template: ITemplate): String {
        try {
            val start = System.currentTimeMillis()
            val subject = importer.ImportFmd(
                template.template,
                Fmd.Format.ISO_19794_2_2005,
                Fmd.Format.ISO_19794_2_2005
            )
            // Log.i(TAG, "Threshold = " + Engine.PROBABILITY_ONE / 10000)
            // Log.i(TAG, "fmds = " + fmds?.size.toString())
            // Log.i(TAG, "subject = $subject")
            val results = engine.Identify(
                subject,
                0,
                this.fmds,
                (Engine.PROBABILITY_ONE / 10000),
                1
            ) // as Array<Engine.Candidate>
            // Log.i(TAG, "results.length = " + results.size.toString())
            if (results.isNotEmpty()) {
                val m_score = engine.Compare(fmds!![results[0].fmd_index], 0, subject, 0)
                // Log.i(TAG, "Score = [$m_score]")
                val tmp = mapIndexFmd[results[0].fmd_index]
                // Log.i(TAG, "ID = [" + tmp!!.id + "]")
                val end = System.currentTimeMillis()
                // Log.i(TAG, "Tempo para identificacao = [" + (start - end) + "] millis")
                return tmp!!.id
            } else {
                Log.i(TAG, "results.length = 0")
            }

            val end = System.currentTimeMillis()
            // Log.i(TAG, "Tempo para identificacao = [" + (start - end) + "] millis")
        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        return ""
    }

    @SuppressLint("SimpleDateFormat")
    override fun uploadVerificacao(id: String, img: RawImage, datahora: Calendar) {
        val dataHora = datahora.timeInMillis
        if (id.length < 3) {
            Log.i(TAG, "Sem fazer este upload")
            return
        }
        val dpi = 508 // resolucao
        val bpp = 8 //
        try {
            val compression = UareUGlobal.GetCompression()
            compression.Start()
            compression.SetWsqBitrate(250, 0)
            val wsq = compression.CompressRaw(
                img.data,
                img.width,
                img.height,
                dpi,
                bpp,
                Compression.CompressionAlgorithm.COMPRESSION_WSQ_NIST
            )
            // Log.i(TAG, "WSQ LENGTH = " + wsq.size)
            val veri = VerificacaoDPJSon()
            val idvalues = id.split("-".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
            val cdPessoa = idvalues[0]
            val cdCarc = idvalues[1]

            veri.cdPessoa = BigDecimal(cdPessoa.replace(" ", "")) //.setCdPessoa(BigDecimal(cdPessoa))
            veri.cdCarc = cdCarc.toInt() //setCdCarc(Integer.parseInt(cdCarc))

            val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm:ss")
            val dtHora = fmt.format(dataHora)

            veri.dataHora = dtHora //.setDataHora(dtHora)
            veri.isPositiva = true //setPositiva(true)
            veri.res = 508 //setRes(508) //resolucao da imagem do fs80h
            veri.wsq = android.util.Base64.encodeToString(
                wsq,
                android.util.Base64.DEFAULT
            ) //setWsq(android.util.Base64.encodeToString(wsq, android.util.Base64.DEFAULT))
            //WSClientBioOffLine().uploadResultVerifify(veri)
        } catch (ex: UareUException) {
            ex.printStackTrace()
        }
    }

}