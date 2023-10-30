package br.com.hapvida.wvhotelaria.futronictech

import java.math.BigDecimal
import java.util.ArrayList
import java.io.*


class WSClientBioOffLine {

    //Log.i(TAG, "##########  content " + content.toString());
    //byte[] dpTemplate = Base64.decodeBase64()
//    val templates:List<ITemplate>
//    get() {
//    val list = ArrayList<ITemplate>()
//    try
//    {
//        //val content = StringBuilder()
//        val url = URL(uriDownloadTemplates)
//        val gson = Gson()
//        val urlConnection = url.openConnection() as HttpURLConnection
//        urlConnection.doOutput = true
//        urlConnection.useCaches = false
//        urlConnection.requestMethod = "POST"
//        urlConnection.connectTimeout = 120000
//        urlConnection.readTimeout = 120000
//        urlConnection.setRequestProperty("Content-Type", "application/json")
//        val wr = DataOutputStream(urlConnection.outputStream)
//        try {
//            val arrayCdPessoa: Array<Int> = arrayOf(64241424, 88449696, 34008861, 34018360, 34047891, 18910084)
//            val jsonCdPessoa = gson.toJson(arrayCdPessoa)
//            val jsonObj = JSONObject()
//            jsonObj.put("usuarios", jsonCdPessoa)
//            Log.i(TAG, "Json " + jsonObj.toString().replace(":\"[",":[").replace("]\"","]"))
//            wr.writeBytes(jsonObj.toString().replace(":\"[",":[").replace("]\"","]"))
//
//        } catch (ex: JSONException) {
//            ex.printStackTrace()
//        }
//        wr.flush()
//        val bufferedReader = BufferedReader(InputStreamReader(urlConnection.inputStream))
//        val line: String = bufferedReader.readLine()
//        Log.i(TAG,line)
//
//        bufferedReader.close()
//        val rtp = gson.fromJson(line, ResultTemplatesPessoas::class.java)
//        val jsonString= gson.toJson(rtp)
//        //saveJson(jsonString)
//
//        val totalBadQuality = 0
//        for (p in rtp.usuariosTemplates)
//        {
//            val dpTemplate = android.util.Base64.decode(p.templateDP, android.util.Base64.DEFAULT)
//            val quality = p.qualityDP!!
//            val id = "${p.cdPessoa!!} - ${p.cdCarc}"
//            val template = TemplateDP(dpTemplate, quality, id)
//            list.add(template)
//        }
//            Log.i(TAG, "Total nao incluido: $totalBadQuality")
//    }
//    catch (ex:Exception) {
//        ex.printStackTrace()
//        Log.i(TAG, "Error: " + ex.printStackTrace().toString())
//    }
//        return list
//    }

//    private fun saveJson(jsonString: String) {
//        val fileName = "biometria_template.json"
//        val file = File(Environment.getExternalStorageDirectory(), fileName)
//        try {
//            val fos = FileOutputStream(file)
//            fos.write(jsonString.toByteArray())
//            fos.close()
//        }catch (e: IOException) {
//            e.printStackTrace()
//        }
//    }

    private val uriDownloadTemplates:String
    get() = uriApp + "dptemplates"

    private val uriUploadResults:String
    get() = uriApp + "upload/verificacao"

    private val uriApp:String
    get() = "http://$ip:$porta$pathApp"

//    fun uploadResultVerifify(veri:VerificacaoDPJSon) {
//        val content = StringBuilder()
//    try
//    {
//    val url = URL(uriUploadResults)
//    val urlConnection = url.openConnection() as HttpURLConnection
//        urlConnection.doOutput = true
//        urlConnection.useCaches = false
//        urlConnection.requestMethod = "POST"
//        urlConnection.connectTimeout = 120000
//        urlConnection.readTimeout = 120000
//    urlConnection.setRequestProperty("Content-Type", "application/json")
//    val wr = DataOutputStream(urlConnection.outputStream)
//    wr.writeBytes(Gson().toJson(veri))
//    wr.flush()
//
//    val bufferedReader = BufferedReader(InputStreamReader(urlConnection.inputStream))
//    val line:String = bufferedReader.readLine()
//    while (true)
//    {
//    content.append(line + "\n")
//    }
//    bufferedReader.close()
//    Log.i(TAG, "Resutl upload = $content")
//    }
//    catch (ex:Exception) {
//    ex.printStackTrace()
//    }
//
//    }

    internal inner class PessoaTemplateDP {
         var templateDP:String? = null
         var cdPessoa: BigDecimal? = null
         var qualityDP:Int? = null// 0-5
         var error:String? = null
         var cdCarc:Int? = null
         var cdBio: BigDecimal? = null
    }

    internal inner class ResultTemplatesPessoas: Serializable {
        var usuariosTemplates:List<PessoaTemplateDP> = ArrayList()
    }

    companion object {
        private val TAG = "WSClientBioOffLine"
        private val ip = "10.1.16.109"
        private val porta = "8080"
        private val pathApp = "/wsbiodp/rs/biodp/"
    }

}