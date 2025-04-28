package br.com.hapvida.wvhotelaria.ui

import SelectFileFormatActivity
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Bundle
import android.os.Handler
import android.os.Message
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import br.com.hapvida.wvhotelaria.R
import br.com.hapvida.wvhotelaria.futronictech.FPScan
import br.com.hapvida.wvhotelaria.futronictech.MyBitmapFile
import br.com.hapvida.wvhotelaria.model.CadastroOnlineBiometria
import br.com.hapvida.wvhotelaria.model.response.ResponseBiometriaOnline
import br.com.hapvida.wvhotelaria.utils.BancoEnv
import br.com.hapvida.wvhotelaria.utils.Constants
import br.com.hapvida.wvhotelaria.utils.NetworkUtils
import br.com.hapvida.wvhotelaria.utils.Settings
import br.com.hapvida.wvhotelaria.utils.SharedPreference
import br.com.hapvida.wvhotelaria.utils.StatusCode
import com.futronictech.Scanner
import com.futronictech.UsbDeviceDataExchangeImpl
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock


class BiometriaActivity : AppCompatActivity() {

    private var connect: Boolean = false
//    private var nTentativas = 1
//    private var quality: Int = 0
//    private var cdPessoaOperadorTemplate: String? = null
//    private var templateB64: String? = null
//    private var dpTemplate: ByteArray? = null
//    private var cdCarc: String? = ""
//    private var listTemplateBio = ArrayList<ITemplate>()
    private var mFPScan: FPScan? = null
    private var usbHostCtx: UsbDeviceDataExchangeImpl? = null
    private var sharedPreference: SharedPreference? = null
//    private var cdAtendimento: String? = null
//    private var idOperador: String? = null
//    private var cdSetor: String? = null
//    private var cdPessoaOperador: String? = null
    private var url: String = ""

    // Dasdos de referência da Biometria Digital
    private var mCodigoPessoaHap: Long = 0L
    private var mDedo: Int = 0
    private var mPerfilSelecionado: String? = null

    companion object {
        private val TAG = BiometriaActivity::class.java.simpleName

        val mSyncObj = ReentrantLock()
        val mConditionSyncObj = mSyncObj.newCondition()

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
        // @SuppressLint("StaticFieldLeak")
        // private var mButtonStop: Button? = null


        var mTLFD = false
        var mALFD = false

        var mStop = false
        var mFrame = false // Frame com fundo branco... (true p/ fundo preto)
        var mLFD = true // Fundo branco
        var mInvertImage = true // Fundo branco e imagem preta
        var mNFIQ = false

        val MESSAGE_SHOW_MSG = 1
        val MESSAGE_SHOW_SCANNER_INFO = 2
        val MESSAGE_SHOW_IMAGE = 3
        val MESSAGE_ERROR = 4
        val MESSAGE_TRACE = 5

        var mImageFP: ByteArray? = null
        var mImageWidth = 0
        var mImageHeight = 0

        var mUsbHostMode = true

        private var mPixels: IntArray? = null
        private var mBitmapFP: Bitmap? = null
        private var mCanvas: Canvas? = null
        private var mPaint: Paint? = null
        private val REQUEST_FILE_FORMAT = 1

        private var SyncDir: File? = null

        fun InitFingerPictureParameters(wight: Int, height: Int) {
            mImageWidth = wight
            mImageHeight = height
            mImageFP = ByteArray(mImageWidth * mImageHeight)

            mPixels = IntArray(mImageWidth * mImageHeight)
            mBitmapFP = Bitmap.createBitmap(wight, height, Bitmap.Config.RGB_565)

            mCanvas = Canvas(mBitmapFP!!)
            mPaint = Paint()

            val cm = ColorMatrix()
            cm.setSaturation(0f)
            val f = ColorMatrixColorFilter(cm)
            mPaint!!.colorFilter = f
        }

        private fun ShowBitmap() {
            for (i in 0 until mImageWidth * mImageHeight) {
                mPixels!![i] = Color.rgb(
                    mImageFP!![i].toInt(),
                    mImageFP!![i].toInt(),
                    mImageFP!![i].toInt()
                )
            }

            mCanvas!!.drawBitmap(
                mPixels!!,
                0,
                mImageWidth,
                0,
                0,
                mImageWidth,
                mImageHeight,
                false,
                mPaint
            )

            mFingerImage!!.setImageBitmap(mBitmapFP)
            mFingerImage!!.invalidate()

            try {
                mSyncObj.withLock {
                    mConditionSyncObj.signalAll()
                }
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }

        }

        data class Imagem(var image: String)
    }

    // Objetos do exemplo de funcionamento
    // internal var engine: IEngine = EngineImpl()

    // The Handler that gets information back from the FPScan
    private val mHandler = @SuppressLint("HandlerLeak")

    object : Handler() {
        @SuppressLint("SetTextI18n")
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MESSAGE_SHOW_MSG -> {
                    val showMsg = msg.obj as String
                    mMessage!!.text = showMsg
                }

                MESSAGE_SHOW_SCANNER_INFO -> {
                    val showInfo = msg.obj as String
                    mScannerInfo!!.text = showInfo
                }

                MESSAGE_SHOW_IMAGE -> {
                    ShowBitmap()
                }

                MESSAGE_ERROR -> {
                    mButtonScan!!.isEnabled = true
                    mButtonCancel!!.isEnabled = true
                }

                UsbDeviceDataExchangeImpl.MESSAGE_ALLOW_DEVICE -> {
                    if (usbHostCtx!!.ValidateContext()) {
                        if (StartScan()) {
                            mButtonScan!!.isEnabled = false
                            mButtonCancel!!.isEnabled = false
                        }
                    } else {
                        mMessage!!.text = Constants.CANT_OPEN_SCANNER_DEVICE
                    }
                }

                UsbDeviceDataExchangeImpl.MESSAGE_DENY_DEVICE -> {
                    mMessage!!.text = Constants.USER_DENY_SCANNER_DEVICE
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_biometria)

        mFrame = false
        mUsbHostMode = true
        mALFD = false
        mInvertImage = mALFD
        mTLFD = mInvertImage
        // mLFD = false
        mInvertImage = true

        mButtonScan = findViewById<View>(R.id.btnScan) as Button
        mButtonCancel = findViewById<View>(R.id.btnCancel) as Button
        mMessage = findViewById<View>(R.id.tvMessage) as TextView
        mPerfil = findViewById<View>(R.id.tvPerfil) as TextView
        mNomeBio = findViewById<View>(R.id.tvNomeBio) as TextView
        mScannerInfo = findViewById<View>(R.id.tvScannerInfo) as TextView
        mFingerImage = findViewById<View>(R.id.imageFinger) as ImageView
        mFingerImageValidate = findViewById<View>(R.id.imgFingerValidate) as ImageView

        usbHostCtx = UsbDeviceDataExchangeImpl(this@BiometriaActivity, mHandler)
        SyncDir = getExternalFilesDir(null)

        if (!usbHostCtx!!.IsPendingOpen()) {
            mScannerInfo!!.text = Constants.LEITOR_NAO_IDENTIFICADO
        }

        sharedPreference = SharedPreference(this@BiometriaActivity)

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
            mButtonScan!!.isEnabled = false
            mButtonCancel!!.isEnabled = false
            startScanBio()
        }

        mButtonCancel!!.setOnClickListener {
            val intent = Intent()
            setResult(Activity.RESULT_CANCELED, intent)
            finish()
        }

        startScanBio()
    }

    override fun onDestroy() {
        super.onDestroy()
        mStop = true

        if (mFPScan != null) {
            mFPScan!!.stop()
            mFPScan = null
        }

        usbHostCtx!!.CloseDevice()
        usbHostCtx!!.Destroy()
        usbHostCtx = null

    }

    private fun StartScan(): Boolean {
        mFPScan = FPScan(usbHostCtx!!, SyncDir!!, mHandler)
        mFPScan!!.start()
        return true
    }

    @SuppressLint("SetTextI18n")
    private fun startScanBio() {
        // usbHostCtx = UsbDeviceDataExchangeImpl(this, mHandler)
        if (!usbHostCtx!!.IsPendingOpen()) {
            mScannerInfo!!.text = Constants.LEITOR_NAO_IDENTIFICADO
        }

        if (mFPScan != null) {
            mStop = true
            mFPScan!!.stop()
        }

        mStop = false

        if (mUsbHostMode) {
            usbHostCtx!!.CloseDevice()
            if (usbHostCtx!!.OpenDevice(0, true)) {
                if (StartScan()) {
                    mButtonScan!!.isEnabled = false
                    mButtonCancel!!.isEnabled = false
                }
            } else {
                if (!usbHostCtx!!.IsPendingOpen()) {
                    showSimpleAlert(Constants.CONECTE_LEITOR_APARELHO)
                    mMessage!!.text = Constants.CAN_NOT_START_SCAN_OPERATION
                }
            }
        } else {
            if (StartScan()) {
                mButtonScan!!.isEnabled = false
                mButtonCancel!!.isEnabled = false
            }
        }

        try {
            Handler().postDelayed({ stopScanBio() }, 4000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopScanBio() {
        mStop = true

        if (mFPScan != null) {
            mFPScan!!.stop()
            mFPScan = null
        }

        if (mImageFP != null) {
            verificaBiometria()
        }

        mButtonScan!!.isEnabled = true
        mButtonCancel!!.isEnabled = true
    }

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
            else -> Log.d(TAG, Constants.NENHUM_DEDO_CADASTRATADO) // showToast(Constants.NENHUM_DEDO_CADASTRATADO)
        }
    }

    private fun verificarConectividade() {
        connect = NetworkUtils().verifyAvailableNetwork(this@BiometriaActivity)
        if (!connect) showSimpleAlert(Constants.PRECISA_INTERNET_VALIDAR_BIOMETRIA)
    }

    private fun validarOnlineBiometria(bodyCadastroOnlineBiometria: CadastroOnlineBiometria) {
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
    }

    private fun replaceQuebradeLinha(imgGerada: String): String {
        return imgGerada.replace("\n", "")
    }

    @SuppressLint("SetTextI18n")
    private fun verificaBiometria() {

        val fileBMP = MyBitmapFile(mImageWidth, mImageHeight, mImageFP!!)
        val imageEncoded = Base64.encodeToString(fileBMP.toBytes(), Base64.DEFAULT)

        validarOnlineBiometria(
            CadastroOnlineBiometria(
                mCodigoPessoaHap.toString(),
                replaceQuebradeLinha(imageEncoded),
                mDedo.toString()
            )
        )

    }

    @SuppressLint("SetTextI18n")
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

    }

    @Deprecated("Deprecated in Java")
    @SuppressLint("SetTextI18n")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // showToast("onActivityResult")

        if (data != null) {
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
        }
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
            startScanBio()
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    /*
    private fun showAlert(msg: String) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Alert que muda background.")
        builder.setMessage(msg)
        builder.setPositiveButton(Constants.SIM){ dialog, which ->
            Toast.makeText(this,"Background está da cor azul.",Toast.LENGTH_SHORT).show()
        }
        builder.setNegativeButton(Constants.NAO){ dialog, which ->
            Toast.makeText(this,"Background está da cor branca.",Toast.LENGTH_SHORT).show()
        }
        builder.setNeutralButton(Constants.CANCELAR){_,_ ->
            Toast.makeText(this,"Você cancelou a ação.",Toast.LENGTH_SHORT).show()
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }
    */

}
