package br.com.hapvida.wvhotelaria.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.AsyncTask
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Environment.getExternalStorageDirectory
import android.os.Handler
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import br.com.hapvida.wvhotelaria.R
import br.com.hapvida.wvhotelaria.utils.Constants
import br.com.hapvida.wvhotelaria.utils.FileUtils
import br.com.hapvida.wvhotelaria.utils.NetworkUtils
import br.com.hapvida.wvhotelaria.utils.SharedPreference
import com.rscja.deviceapi.FingerprintWithFIPS
import java.io.File

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.view.KeyEvent
import br.com.hapvida.wvhotelaria.databinding.ActivityBiometriaChainwayBinding


class BiometriaChainwayActivity : AppCompatActivity() {

    private lateinit var mFingerprint: FingerprintWithFIPS
    var isPower: Boolean = true

    private var connect: Boolean = false
    private var sharedPreference: SharedPreference? = null
    private var url: String = ""

    // Dasdos de referência da Biometria Digital
    private var mCodigoPessoaHap: Long = 0L
    private var mDedo: Int = 0
    private var mPerfilSelecionado: String? = null

    private val PATH = "${getExternalStorageDirectory()}${File.separator}fingerprint_fips${File.separator}"
    private val filePath = "$PATH/finger.bmp"
    //var mContext: MainActivity? = null   //inicializar o contexto
    //var btnGRAB: Button? = null
    //var btnStop: Button? = null
    //var iv: ImageView? = null
    var tvInfo: TextView? = null
    //var tvPro: TextView? = null
    var scroll: ScrollView? = null
    var oldMsg: String = ""
    var handler: Handler = Handler()



    companion object {
        private val TAG = BiometriaChainwayActivity::class.java.simpleName

        @SuppressLint("StaticFieldLeak")
        var mButtonScan: Button? = null
        @SuppressLint("StaticFieldLeak")
        var mButtonCancel: Button? = null
        @SuppressLint("StaticFieldLeak")
        var mMessage: TextView? = null
        @SuppressLint("StaticFieldLeak")
        private var mPerfil: TextView? = null
        @SuppressLint("StaticFieldLeak")
        private var mNomeBio: TextView? = null
        @SuppressLint("StaticFieldLeak")
        private var mScannerInfo: TextView? = null
        @SuppressLint("StaticFieldLeak")
        private var mFingerImage: ImageView? = null
        @SuppressLint("StaticFieldLeak")
        private var mFingerImageValidate: ImageView? = null

        data class Imagem(var image: String)
    }

/*    private val mHandler = @SuppressLint("HandlerLeak")

    object : Handler() {
        @SuppressLint("SetTextI18n")
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MESSAGE_SHOW_MSG -> {
                    val showMsg = msg.obj as String
                    //BiometriaActivity.mMessage!!.text = showMsg
                }

                MESSAGE_SHOW_SCANNER_INFO -> {
                    val showInfo = msg.obj as String
                    //BiometriaActivity.mScannerInfo!!.text = showInfo
                }

                MESSAGE_SHOW_IMAGE -> {
                    //ShowBitmap()
                }

                MESSAGE_ERROR -> {
                    //BiometriaActivity.mButtonScan!!.isEnabled = true
                    //BiometriaActivity.mButtonCancel!!.isEnabled = true
                }

            }
        }
    }*/

    //private lateinit var binding: ActivityBiometriaChainwayBinding

    @SuppressLint("SetTextI18n")
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_biometria_chainway)
        //binding = ActivityBiometriaChainwayBinding.inflate(layoutInflater)
        //setContentView(binding.root)

        sharedPreference = SharedPreference(this@BiometriaChainwayActivity)

        checkReadWritePermission()
        //initViewPageData()

        try {
            mFingerprint = FingerprintWithFIPS.getInstance()
            mFingerprint.setGrabCallBack(GRABCall())
        } catch (ex: Exception) {
            Log.d(TAG, ex.message.toString())
            return
        }

        if (mFingerprint != null) {
			new InitTask().execute();
		}

        mButtonScan = findViewById<View>(R.id.btnScan) as Button
        mButtonCancel = findViewById<View>(R.id.btnCancel) as Button
        mMessage = findViewById<View>(R.id.tvMessage) as TextView
        mPerfil = findViewById<View>(R.id.tvPerfil) as TextView
        mNomeBio = findViewById<View>(R.id.tvNomeBio) as TextView
        mScannerInfo = findViewById<View>(R.id.tvScannerInfo) as TextView
        mFingerImage = findViewById<View>(R.id.imageFinger) as ImageView
        mFingerImageValidate = findViewById<View>(R.id.imgFingerValidate) as ImageView

        mCodigoPessoaHap = intent.getLongExtra("codigoPessoaHap", 0L)
        mNomeBio!!.text = intent.getStringExtra("nome")
        mDedo = intent.getIntExtra("dedo", 0)
        mPerfil!!.text = intent.getStringExtra("perfil")
        mPerfilSelecionado = intent.getStringExtra("perfil")
        verifyFingerBioValidate(mDedo)

        if (mCodigoPessoaHap <= 0 || mNomeBio!!.text == null || mDedo < -1
            || mDedo > 10 || mPerfil == null) {
            super.onBackPressed()
        }

        mButtonScan!!.setOnClickListener {
        //binding.btnScan.setOnClickListener {
            mFingerprint.startGRAB()
            mButtonScan!!.isEnabled = false
        }

        mButtonCancel!!.setOnClickListener {
        //binding.btnCancel.setOnClickListener {
            mFingerprint.stopGRAB()
            val intent = Intent()
            setResult(Activity.RESULT_CANCELED, intent)
            finish()
        }

        // init()

        // Inicializar dispositivo
        //lifecycleScope.launch {
            //initFingerprint()
        //}
    }

    override fun onPause() {
        super.onPause()
        //mFingerprint.stopGRAB()
        Log.d(TAG, "onPause")
        //mFingerprint.free()
        mFingerprint.stopGRAB()
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume")
        InitTask().execute()
        /*lifecycleScope.launch {
            initFingerprint()
        }*/
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    /*private suspend fun initFingerprint() {
        /*val progressDialog = ProgressDialog(this).apply {
            setProgressStyle(ProgressDialog.STYLE_SPINNER)
            setMessage("init...")
            setCanceledOnTouchOutside(false)
            show()
        }
         */

        val result = withContext(Dispatchers.IO) {
            mFingerprint.init()
        }

        //progressDialog.dismiss()

        isPower = result
        val message = if (result) "init success" else "init fail"
        //Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        Log.d(TAG, message)
    }*/

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return super.onKeyDown(keyCode, event)
    }

    private fun checkReadWritePermission() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                if (!Environment.isExternalStorageManager()) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:$packageName")
                    startActivityForResult(intent, 0)
                    finish()
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 0)
                }
                if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
                }
            }
        }
    }

    private fun scrollToBottom() {
        handler.post { scroll?.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    /*private fun initViewPageData() {
        val file = File(PATH)
        if (!file.exists()) file.mkdirs()
    }*/

    fun init() {
        mFingerprint.free()
        InitTask().execute()
    }

    /*private fun stopScanBio() {
        mButtonScan!!.isEnabled = true
        mButtonCancel!!.isEnabled = true
    }*/

    private fun verifyFingerBioValidate(dedo: Int) {
        when (dedo) {
            1 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_md1)
            2 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_md2)
            3 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_md3)
            4 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_md4)
            5 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_md5)
            6 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_me1)
            7 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_me2)
            8 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_me3)
            9 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_me4)
            10 -> mFingerImageValidate!!.setImageResource(R.drawable.biometria_me5)
            else -> Log.d(TAG, Constants.NENHUM_DEDO_CADASTRATADO)
        }
    }

    private fun verificarConectividade() {
        connect = NetworkUtils().verifyAvailableNetwork(this@BiometriaChainwayActivity)
        if (!connect) showSimpleAlert(Constants.PRECISA_INTERNET_VALIDAR_BIOMETRIA)
    }

    /*
    fun validarOnlineBiometria(bodyCadastroOnlineBiometria: CadastroOnlineBiometria) {
        Thread(Runnable {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .build()

                val pathWSHomeCare = Settings.PATH_SERVICE.WSHOMECARE_VALIDAR_BIOMETRIA
                url = if (Settings.ENV.BANCO == BancoEnv.HOSPDESE.toString() ||
                    Settings.ENV.BANCO == BancoEnv.HOSPHOMO.toString()) {
                    "${Settings.URL_BASE.HAPNET}${pathWSHomeCare}"
                } else { "${Settings.URL_BASE.HAPCOM}${pathWSHomeCare}" }

                val g = GsonBuilder().create()
                val jsonString = g.toJson(bodyCadastroOnlineBiometria)

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val json = jsonString.toRequestBody(mediaType)

                val request = Request.Builder().url(url).post(json).build()

                val response = client.newCall(request).execute()
                val responseBody = response.body!!.string()
                val statusCode = response.code

                // we could use jackson if we got a JSON
                val gson = Gson()
                val objData = gson.fromJson(responseBody, ResponseBiometriaOnline::class.java)

                if (statusCode == StatusCode.OK.code) {
                    val intent = Intent()
                    intent.putExtra("resultDigitalBioCStat", objData.result!!.cStat)
                    intent.putExtra("resultDigitalBioXMotivo", objData.result!!.xMotivo)
                    intent.putExtra("resultDigitalBioPerfil", mPerfilSelecionado)
                    setResult(Activity.RESULT_OK, intent)
                    finish()
                }
            } catch (ex: Exception) {
                runOnUiThread {
                    val intent = Intent()
                    intent.putExtra("resultDigitalBioCStat", "5000")
                    intent.putExtra("resultDigitalBioXMotivo", Constants.ERRO_VERIFICAR_DIGITAL_COLETADA)
                    intent.putExtra("resultDigitalBioPerfil", mPerfilSelecionado)
                    setResult(Activity.RESULT_OK, intent)
                    finish()
                    // showAlertWithValidation(Constants.ERRO_VERIFICAR_DIGITAL_COLETADA)
                }
            }
        }).start()
    }*/

    private fun replaceQuebradeLinha(imgGerada: String): String {
        return imgGerada.replace("\n", "")
    }

    @SuppressLint("SetTextI18n")
    private fun verificaBiometria() {

        /*val fileBMP = MyBitmapFile(mImageWidth, mImageHeight, mImageFP!!)
        val imageEncoded = Base64.encodeToString(fileBMP.toBytes(), Base64.DEFAULT)

        validarOnlineBiometria(
            CadastroOnlineBiometria(
                mCodigoPessoaHap.toString(),
                replaceQuebradeLinha(imageEncoded),
                mDedo.toString()
            )
        )*/

    }

    /*@SuppressLint("SetTextI18n")
    private fun SaveImageByFileFormat(fileFormat: String, fileName: String) {
        if (fileFormat.compareTo("WSQ") == 0) {
            val devScan = Scanner()

            val bRet: Boolean = if (mUsbHostMode) {
                devScan.OpenDeviceOnInterfaceUsbHost(usbHostCtx)
            } else {
                devScan.OpenDevice()
            }

            if (!bRet) {
                mMessage!!.text = devScan.GetErrorMessage()
                return
            }

            // val wsqImg = ByteArray(mImageWidth * mImageHeight)
            // val hDevice = devScan.GetDeviceHandle()
            // val wsqHelper = ftrWsqAndroidHelper()

            /*
            if (wsqHelper.ConvertRawToWsq(
                    hDevice,
                    mImageWidth,
                    mImageHeight,
                    2.25f,
                    mImageFP,
                    wsqImg
                )
            ) {
                val file = File(fileName)
                try {
                    val out = FileOutputStream(file)
                    out.write(wsqImg, 0, wsqHelper.mWSQ_size) // save the wsq_size bytes data to file
                    out.close()
                    mMessage!!.text = "$Constants.IMAGE_IS_SAVED_AS $fileName"
                } catch (e: Exception) {
                    mMessage!!.text = Constants.EXCEPTION_IN_SAVING_FILE
                }
            } else {
                mMessage!!.text = Constants.FAILED_CONVERT_IMAGE
            }
            */

            if (mUsbHostMode) {
                devScan.CloseDeviceUsbHost()
            } else {
                devScan.CloseDevice()
            }

            return
        }
        // 0 - save bitmap file
        val file = File(fileName)
        try {
            val out = FileOutputStream(file)
            // mBitmapFP.compress(Bitmap.CompressFormat.PNG, 90, out);
            val fileBMP = MyBitmapFile(mImageWidth, mImageHeight, mImageFP!!)
            out.write(fileBMP.toBytes())
            out.close()
            mMessage!!.text = "${Constants.IMAGE_IS_SAVED_AS} $fileName"
        } catch (e: Exception) {
            mMessage!!.text = Constants.EXCEPTION_IN_SAVING_FILE
        }

    }*/

    @SuppressLint("SetTextI18n")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        showToast("onActivityResult")

       /* if (data != null) {
            showToast(data.getStringExtra("nome").toString())
        }

        when (requestCode) {
            REQUEST_FILE_FORMAT -> {
                if (resultCode == RESULT_OK) {
                    // Get the file format
                    val extraString = data!!.extras!!.getStringArray(SelectFileFormatActivity.EXTRA_FILE_FORMAT)
                    val fileFormat = extraString!![0]
                    val fileName = extraString[1]
                    SaveImageByFileFormat(fileFormat, fileName)
                } else {
                    mMessage!!.text = Constants.CANCELLED
                }
            }
        }*/
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private fun showSimpleAlert(msg: String) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(Constants.ATENCAO)
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.OK){ _, _ ->
            // code
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun showAlertWithValidation(msg: String) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(Constants.ATENCAO)
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.OK){ _, _ ->
            verificarConectividade()
            //startScanBio()
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    inner class InitTask : AsyncTask<String, Int, Boolean>() {

        override fun doInBackground(vararg params: String?): Boolean {
            return mFingerprint.init()
        }

        override fun onPostExecute(result: Boolean) {
            super.onPostExecute(result)
            isPower = result
            Log.d(TAG, if (result) "init success" else "init fail")
        }

        override fun onPreExecute() {
            super.onPreExecute()
            Log.d(TAG, "init...")
        }
    }




    inner class GRABCall : FingerprintWithFIPS.GRABCallBack {
        override fun messageInfo(s: String) {
            if (oldMsg != s) {
                val str1: String = tvInfo?.text.toString()
                val strMsg = "$str1$s.\r\n"
                //tvInfo.setText(strMsg)
                //Log.d(TAG, strMsg)
                Log.d(TAG, "else onComplete $strMsg")
                oldMsg = s
                scrollToBottom()

            }
        }

        override fun onComplete(result: Boolean, bytes: ByteArray?, failuerCode: Int) {
            Log.i(TAG, "failuerCode=$failuerCode  result=$result")

            if (result) {
                if (mFingerprint.generateImg(bytes, filePath)) {
                    val bitmap = BitmapFactory.decodeFile(filePath)
                    if (bitmap != null) {
                        mFingerImage?.setImageBitmap(bitmap)
                        //binding.imageFinger.setImageBitmap(bitmap)

                        //val bmpBase64: String = FileUtils.convertBitmapToBase64(bitmap)
                        //val newBmpBase64: String = replaceQuebradeLinha(bmpBase64)

                       // mContext.playSound(1)
                    }
                }
            } else {
                //mContext.playSound(2)
                Log.d(TAG, "else onComplete")
            }
            mButtonScan!!.isEnabled = true
            //binding.btnScan.isEnabled = true
        }

        override fun progress(i: Int) {
            //tvPro!!.setText("$i%")
            mScannerInfo!!.text = "$i%"
            //binding.tvMessage.text = "$i%"
            Log.d(TAG, "$i%")
        }
    }

    private fun encodeImageToBase64(imageBytes: ByteArray): String {
        return Base64.encodeToString(imageBytes, Base64.DEFAULT)
    }

    /*private fun checkReadWritePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivityForResult(intent, 0)
                finish()
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 0)
            }
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
            }
        }
    }*/

}
