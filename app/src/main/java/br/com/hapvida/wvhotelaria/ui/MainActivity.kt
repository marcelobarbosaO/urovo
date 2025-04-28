package br.com.hapvida.wvhotelaria.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.webkit.*
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import br.com.hapvida.wvhotelaria.R
import br.com.hapvida.wvhotelaria.utils.AutoTime
import br.com.hapvida.wvhotelaria.utils.Constants
import br.com.hapvida.wvhotelaria.utils.Constants.Companion.CACHE_LIMPO_SUCESSO
import br.com.hapvida.wvhotelaria.utils.Constants.Companion.FALHA_LIMPAR_CACHE
import br.com.hapvida.wvhotelaria.utils.DeviceIdentifier
import br.com.hapvida.wvhotelaria.utils.DeviceType
import br.com.hapvida.wvhotelaria.utils.NetworkUtils
import br.com.hapvida.wvhotelaria.utils.Permissions
import br.com.hapvida.wvhotelaria.utils.Settings
import br.com.hapvida.wvhotelaria.utils.UpdateManager
import com.google.zxing.integration.android.IntentIntegrator
import org.json.JSONException
import org.json.JSONObject
import java.io.File

class MainActivity : AppCompatActivity() {

    companion object {
        internal val TAG = MainActivity::class.java.simpleName
    }

    private lateinit var updateManager: UpdateManager
    private lateinit var deviceIdentifier: DeviceIdentifier


    private var connect: Boolean = false
    private var urlBase: String? = null
    private var webView: WebView? = null // The visible WebView instance
    private var permissions: Permissions? = null
    private var mResultDigitalBioXMotivo: String = ""
    private var mResultDigitalBioCStat: String = ""
    private var mResultDigitalBioPerfil: String = ""

    private var mResultFacialBioCodigo: String = ""
    private var mResultFacialBioMensagem: String = ""

    @RequiresApi(Build.VERSION_CODES.M)
    @SuppressLint("SetJavaScriptEnabled", "ObsoleteSdkInt", "SdCardPath")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        permissions = Permissions(this@MainActivity)
        permissions!!.getPermissions()
        // permissions!!.getPermissionGPS()

        verifyAvailableNetwork()
        verifyAutoTime()

        updateManager = UpdateManager(this@MainActivity)
        deviceIdentifier = DeviceIdentifier(this@MainActivity)

        webView = findViewById(R.id.webView)
        webView?.settings?.javaScriptEnabled = true
        webView?.webChromeClient = WebChromeClient()

        webView?.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                AlertDialog.Builder(view!!.context)
                    .setTitle(Constants.ATENCAO)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok
                    ) { dialog, which -> result!!.confirm() }
                    .setCancelable(false)
                    .create()
                    .show()

                return true
                // return super.onJsAlert(view, url, message, result)
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                AlertDialog.Builder(view!!.context)
                    .setTitle(Constants.CONFIRMAR)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok
                    ) { dialog, which -> result!!.confirm() }
                    .setNegativeButton(android.R.string.cancel
                    ) { dialog, which -> result!!.cancel() }
                    .create()
                    .show()

                return true
                // return super.onJsConfirm(view, url, message, result)
            }

            override fun onJsPrompt(
                view: WebView?,
                url: String?,
                message: String?,
                defaultValue: String?,
                result: JsPromptResult?,
            ): Boolean {
                val factory: LayoutInflater = LayoutInflater.from(view!!.context)
                val v: View = factory.inflate(R.layout.javascript_prompt_dialog, null)
                (v.findViewById(R.id.prompt_message_text) as TextView).setText(message)
                (v.findViewById(R.id.prompt_input_field) as EditText).setText(defaultValue)

                AlertDialog.Builder(view.context)
                    .setTitle(Constants.ATENCAO)
                    .setView(v)
                    .setPositiveButton(android.R.string.ok
                    ) { dialog, whichButton ->
                        val value: String = (v.findViewById(R.id.prompt_input_field) as EditText).text.toString()
                        result!!.confirm(value)
                    }
                    .setNegativeButton(android.R.string.cancel
                    ) { dialog, whichButton -> result!!.cancel() }
                    .setOnCancelListener { result!!.cancel() }
                    .show()

                return true
                // return super.onJsPrompt(view, url, message, defaultValue, result)
            }
        }

        // Add the custom WebViewClient class
        // webView?.webViewClient = CustomWebViewClient()

        // Add the javascript interface
        webView?.addJavascriptInterface(JavaScriptInterface(), "interface")

        // Load the example html file to the WebView
        urlBase = Settings.ENV.getUrlBaseWebView()
        webView?.loadUrl(urlBase!!)

        // Habilita a aceleração de hardware para a WebView
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            // Somente disponível a partir do Android 4.4 (KitKat)
            webView?.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        } else {
            webView?.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        }

        // habilita o cache para a WebView
        // webView?.settings?.setAppCacheEnabled(true)
        // webView?.settings?.cacheMode = WebSettings.LOAD_NO_CACHE

        // habilita a compactação de dados para a WebView
        webView?.settings?.setEnableSmoothTransition(true)
        webView?.settings?.setRenderPriority(WebSettings.RenderPriority.HIGH)

        // desabilita a renderização de elementos não visíveis na WebView
        webView?.settings?.offscreenPreRaster = false

        // desabilita o uso de recursos de hardware para a decodificação de imagens na WebView
        // webView?.settings?.loadsImagesAutomatically = true
        // webView?.settings?.blockNetworkImage = false
        // webView?.settings?.blockNetworkLoads = false

        // desabilita a execução de scripts na WebView
        // webView?.settings?.javaScriptEnabled = false

        webView?.settings!!.domStorageEnabled = true;
        webView?.settings!!.databaseEnabled = true;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
            webView?.settings!!.databasePath = "/data/data/" +
                    webView?.context!!.packageName + "/databases/";
        }

        webView?.webViewClient = object : WebViewClient() {
            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                view.loadUrl(url)
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView!!.canGoBack()) {
            webView!!.goBack()
            return true
        }
        // If it wasn't the Back key or there's no webpage history, bubble up to the default
        // system behavior (probably exit the activity)
        return super.onKeyDown(keyCode, event)
    }

    /**
     * Onclick callback method for Button.
     */
    private fun resultDigitalBiometrics(cStat: String, xMotivo: String, perfil: String) {
        val json = JSONObject()
        try {
            json.put("cStat", cStat)
            json.put("xMotivo", xMotivo)
            json.put("perfil", perfil)
            val command: String = "javascript:resultDigitalBiometrics(\'$json\');"
            webView!!.loadUrl(command)

        } catch (e: JSONException) {
            Log.e(TAG, e.toString())
        }
    }

    private fun resultFacialBiometrics(codigo: Int, mensagem: String) {
        val json = JSONObject()
        try {
            json.put("codigo", codigo)
            json.put("mensagem", mensagem)
            val command: String = "javascript:resultFacialBiometrics(\'$json\');"
            webView!!.loadUrl(command)

        } catch (e: JSONException) {
            Log.e(TAG, e.toString())
        }
    }

    private fun resultBarcodeScanner(result: String) {
        webView!!.loadUrl("javascript:resultBarcodeScanner(\'$result\');")
    }

    private fun positiveCallbackAlert(callback: String) {
        runOnUiThread {
            webView!!.loadUrl("javascript:$callback;")
        }
    }

    private fun negativeCallbackAlert(callback: String) {
        runOnUiThread {
            webView!!.loadUrl("javascript:$callback;")
        }
    }

    private fun customAlertCallback(callback: String) {
        runOnUiThread {
            webView!!.loadUrl("javascript:$callback;")
        }
    }

    private fun resultCheckAppVersion() {
        runOnUiThread {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            webView!!.loadUrl("javascript:resultCheckAppVersion(\'${pInfo.versionName}\');")
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun checkNewVersionApk(): Long {
        val pInfo = packageManager.getPackageInfo(packageName, 0)
        return pInfo.longVersionCode
    }

    /**
     * JavaScriptInterface is the interface class for the application code calls. All public methods
     * annotated with [JavascriptInterface ][android.webkit.JavascriptInterface] in this class
     * can be called from JavaScript.
     */
    inner class JavaScriptInterface {
        @JavascriptInterface
        fun initDigitalBiometrics(jsonData: String) {
            try {
                val data = JSONObject(jsonData)
                val device: DeviceType = deviceIdentifier.getDeviceType()
                Log.d(TAG, device.toString())

                if (!deviceIdentifier.isDeviceBrandUrovo()) {
                    startDigitalBiometrics(
                        data.getLong("cdPessoaHap"),
                        data.getString("nome").uppercase(),
                        data.getInt("dedo"),
                        data.getString("perfil").uppercase()
                    )
                } else {
                    startDigitalBiometricsDT50(
                        data.getLong("cdPessoaHap"),
                        data.getString("nome").uppercase(),
                        data.getInt("dedo"),
                        data.getString("perfil").uppercase()
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, e.toString())
            }
        }

        /*
        @JavascriptInterface
        fun initDigitalBiometricsDT50(jsonData: String) {
            try {
                val data = JSONObject(jsonData)
                startDigitalBiometricsDT50(
                    data.getLong("cdPessoaHap"),
                    data.getString("nome").uppercase(),
                    data.getInt("dedo"),
                    data.getString("perfil").uppercase()
                )
            } catch (e: Exception) {
                Log.e(TAG, e.toString())
            }
        }
        */

        @JavascriptInterface
        fun initDigitalBiometricsC66(jsonData: String) {
            try {
                val data = JSONObject(jsonData)
                startDigitalBiometricsC66(
                    data.getLong("cdPessoaHap"),
                    data.getString("nome").uppercase(),
                    data.getInt("dedo"),
                    data.getString("perfil").uppercase()
                )
            } catch (e: Exception) {
                Log.e(TAG, e.toString())
            }
        }

        @JavascriptInterface
        fun initBarcodeScanner() { startBarcodeScanner() }

        @JavascriptInterface
        fun initFacialBiometrics(jsonData: String) {
            val data = JSONObject(jsonData)
            var rotacionar = Constants.ROTACIONAR
            var ignorarMascara = Constants.IGNORAR_MASCARA
            var imgQualityPersist = Constants.IMG_QUALITY_PERSIST
            var angulo = Constants.ANGULO

            if (data.has("rotacionar")) {  rotacionar = data.getString("rotacionar") }
            if (data.has("ignorarMascara")) {  ignorarMascara = data.getString("ignorarMascara") }
            if (data.has("imgQualityPersist")) {  imgQualityPersist = data.getInt("imgQualityPersist") }
            if (data.has("angulo")) {  angulo = data.getInt("angulo") }

            startFacialBiometrics(
                data.getLong("cdPessoaHap"),
                data.getString("isLiveness"),
                data.getString("nomeApp"),
                rotacionar,
                ignorarMascara,
                imgQualityPersist,
                angulo,
            )
        }

        @JavascriptInterface
        fun alert(title: String, msg: String) { showSimpleAlert(title, msg) }

        @JavascriptInterface
        fun toast(msg: String) { showToast(msg) }

        @JavascriptInterface
        fun alertWithAction(title: String?, msg: String?, positiveCallback: String?, negativeCallback: String?) {
            showAlertWithAction(title, msg, positiveCallback, negativeCallback)
        }

        @JavascriptInterface
        fun customAlertWithAction(title: String?, msg: String?, callbackAction: String?) {
            showCustomAlertWithAction(title, msg, callbackAction)
        }

        @JavascriptInterface
        fun checkAppVersion() {
            resultCheckAppVersion()
        }

        @RequiresApi(Build.VERSION_CODES.P)
        @JavascriptInterface
        fun initCheckNewVersionApk(jsonData: String) {
            try {
                val versionApk = checkNewVersionApk()
                val data = JSONObject(jsonData)
                val versionProp = data.getLong("version")
                val downloadUrl = data.getString("url")

                verifyAvailableNetwork()
                if (versionProp != versionApk) {
                    updateManager.deleteApkFilesInDownloadFolder()
                    if (updateManager.getDownloadId().toInt() == -1) {
                        updateManager.downloadAndInstallUpdate(downloadUrl)
                    }

                    val builder = AlertDialog.Builder(this@MainActivity)
                    builder.setTitle(Constants.NOVA_VERSAO_APP)
                    builder.setMessage(Constants.AGUARDE_DOWNLOAD_ATUALIZACAO_APP)
                    builder.setPositiveButton(Constants.VERIFICAR) { _, _ ->
                         initCheckNewVersionApk(jsonData)
                    }
                    builder.setCancelable(false)
                    val dialog: AlertDialog = builder.create()
                    dialog.show()
                }
            } catch (e: Exception) {
                Log.e(TAG, e.toString())
            }
        }

        @JavascriptInterface
        fun deleteRecursiveCache() {
            val cacheDir = File(applicationContext.cacheDir.absolutePath)
            val cacheDeleted = deleteRecursive(cacheDir)

            if (cacheDeleted) {
                Toast.makeText(applicationContext, CACHE_LIMPO_SUCESSO, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(applicationContext, FALHA_LIMPAR_CACHE, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val startResultDigitalBiometrics = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = result.data
            // Handle the Intent
            if (intent != null) {
                mResultDigitalBioCStat = intent.getStringExtra("resultDigitalBioCStat").toString()
                mResultDigitalBioXMotivo = intent.getStringExtra("resultDigitalBioXMotivo").toString()
                mResultDigitalBioPerfil = intent.getStringExtra("resultDigitalBioPerfil").toString()
                resultDigitalBiometrics(
                    mResultDigitalBioCStat,
                    mResultDigitalBioXMotivo,
                    mResultDigitalBioPerfil
                )
            }
        }
    }

    private fun startDigitalBiometrics(
        cdPessoaHap: Long,
        nome: String,
        dedo: Int,
        perfil: String,
    ) {
        startResultDigitalBiometrics.launch(Intent(this@MainActivity,
            BiometriaActivity::class.java).apply {
            putExtra("codigoPessoaHap", cdPessoaHap)
            putExtra("nome", nome)
            putExtra("dedo", dedo)
            putExtra("perfil", perfil)
        })
    }

    private fun startDigitalBiometricsDT50(
        cdPessoaHap: Long,
        nome: String,
        dedo: Int,
        perfil: String,
    ) {
        startResultDigitalBiometrics.launch(Intent(this@MainActivity,
            BiometriaUrovoActivity::class.java).apply {
            putExtra("codigoPessoaHap", cdPessoaHap)
            putExtra("nome", nome)
            putExtra("dedo", dedo)
            putExtra("perfil", perfil)
        })
    }

    private fun startDigitalBiometricsC66(
        cdPessoaHap: Long,
        nome: String,
        dedo: Int,
        perfil: String,
    ) {
        startResultDigitalBiometrics.launch(Intent(this@MainActivity,
            BiometriaChainwayActivity::class.java).apply {
            putExtra("codigoPessoaHap", cdPessoaHap)
            putExtra("nome", nome)
            putExtra("dedo", dedo)
            putExtra("perfil", perfil)
        })
    }

    private val startResultBarcodeScanner  = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()) {
        val intentResult = IntentIntegrator.parseActivityResult(it.resultCode, it.data)
        if(intentResult.contents != null) {
            resultBarcodeScanner(intentResult.contents)
            showToast(intentResult.contents)
        }
    }

    private fun startBarcodeScanner() {
        val intentIntegrator = IntentIntegrator(this@MainActivity)
        intentIntegrator.setCameraId(0)  // Use a specific camera of the device
        intentIntegrator.setBeepEnabled(true)
        startResultBarcodeScanner.launch(intentIntegrator.createScanIntent())
    }

    private val startResultFacialBiometrics = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = result.data
            if (intent != null) {
                mResultFacialBioCodigo = intent.getIntExtra("resultFacialBioCodigo", 0).toString()
                mResultFacialBioMensagem = intent.getStringExtra("resultFacialBioMensagem").toString()
                resultFacialBiometrics(
                    mResultFacialBioCodigo.toInt(),
                    mResultFacialBioMensagem
                )
            }
        }
    }

    private fun startFacialBiometrics(
        cdPessoaHap: Long,
        isLiveness: String,
        nomeApp: String,
        rotacionar: String?,
        ignorarMascara: String?,
        imgQualityPersist: Int?,
        angulo: Int?
    ) {
        startResultFacialBiometrics.launch(Intent(this@MainActivity,
            BiometriaFacialActivity::class.java).apply {
            putExtra("codigoPessoaHap", cdPessoaHap)
            putExtra("isLivenessService", isLiveness)
            putExtra("nomeAplicacao", nomeApp)
            putExtra("rotacionar", rotacionar)
            putExtra("ignorarMascara", ignorarMascara)
            putExtra("imgQualityPersist", imgQualityPersist)
            putExtra("angulo", angulo)
        })
    }

    private fun showSimpleAlert(title: String?, msg: String) {
        val builder = AlertDialog.Builder(this)
        val novoTitle = if (!title.isNullOrEmpty()) { title } else { Constants.ATENCAO }
        builder.setTitle(novoTitle)
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.OK){ _, _ ->
            // code
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun showAlertWithAction(
        title: String?,
        msg: String?,
        positiveCallback: String?,
        negativeCallback: String?,
    ) {
        val builder = AlertDialog.Builder(this)
        val novoTitle = if (!title.isNullOrEmpty()) { title } else { Constants.ATENCAO }
        builder.setTitle(novoTitle)
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.SIM){ _, _ ->
            if (positiveCallback != null && positiveCallback != "") {
                positiveCallbackAlert(positiveCallback)
            }
        }
        builder.setNegativeButton(Constants.NAO) { _, _ ->
            if (negativeCallback != null && negativeCallback != "") {
                negativeCallbackAlert(negativeCallback)
            }
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun showCustomAlertWithAction(
        title: String?,
        msg: String?,
        callbackAction: String?,
    ) {
        val builder = AlertDialog.Builder(this)
        val novoTitle = if (!title.isNullOrEmpty()) { title } else { Constants.ATENCAO }
        builder.setTitle(novoTitle)
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.OK) { _, _ ->
            if (callbackAction != null && callbackAction != "") {
                customAlertCallback(callbackAction)
            }
        }

        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun deleteRecursive(file: File): Boolean {
        return if (file.isDirectory) {
            file.listFiles()?.forEach {
                deleteRecursive(it)
            }
            file.delete()
        } else {
            file.delete()
        }
    }

    private fun verifyAutoTime() {
        if (AutoTime(this@MainActivity).isActiveAutoTime() != 1) {
            showOkAlert(Constants.MENSAGEM_DATA_HORA_AUTOMATICAS)
        }
    }
    private fun verifyAvailableNetwork() {
        connect = NetworkUtils().verifyAvailableNetwork(this@MainActivity)
        if (!connect) showOkAlert(Constants.PRECISA_INTERNET_PARA_PROSSEGUIR)
    }

    private fun showOkAlert(msg: String) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(Constants.ATENCAO)
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.OK){ _, _ ->
            // code
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun showToast(msg: String) {
        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show();
    }
}
