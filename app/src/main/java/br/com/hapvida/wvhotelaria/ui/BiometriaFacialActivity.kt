package br.com.hapvida.wvhotelaria.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import br.com.hapvida.wvhotelaria.utils.Settings
import br.com.hapvida.wvhotelaria.BuildConfig
import br.com.hapvida.wvhotelaria.R
import br.com.hapvida.wvhotelaria.databinding.ActivityFacialBiometricsBinding
import br.com.hapvida.wvhotelaria.model.BiometriaFacial
import br.com.hapvida.wvhotelaria.model.response.BiometriaFacialResponse
import br.com.hapvida.wvhotelaria.utils.*
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

class BiometriaFacialActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFacialBiometricsBinding
    private lateinit var mCurrentImagePath: String
    private lateinit var mCurrentUri: Uri

    private var connect: Boolean = false
    private var permissions: Permissions? = null
    private var latestTmpUri: Uri? = null

    private var mCodigoPessoaHap: Long = 0L
    private var mIsLivenessService: String = "N"
    private var mNomeAplicacao: String = ""
    private var mRotacionar: String? = "N"
    private var mIgnorarMascara: String? = "N"
    private var mImgQualityPersist: Int? = 75
    private var mAngulo: Int? = 1

    private val previewImage by lazy { binding.imagePreview }

    private val takeImageResult = registerForActivityResult(
        ActivityResultContracts.TakePicture()) { isSuccess ->
        if (isSuccess) {
            latestTmpUri?.let { uri ->
                previewImage.setImageURI(uri)
                binding.validarFacialButton.isEnabled = true
            }
        }
    }

    /*
    private val selectImageFromGalleryResult = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            previewImage.setImageURI(uri)
        }
    }
    */

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFacialBiometricsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mCodigoPessoaHap = intent.getLongExtra("codigoPessoaHap", 0L)
        mIsLivenessService = intent.getStringExtra("isLivenessService").toString()
        mNomeAplicacao = intent.getStringExtra("nomeAplicacao").toString()
        mRotacionar = intent.getStringExtra("rotacionar").toString()
        mIgnorarMascara = intent.getStringExtra("ignorarMascara").toString()
        mImgQualityPersist = intent.getIntExtra("imgQualityPersist", 75)
        mAngulo = intent.getIntExtra("angulo", 1)

        previewImage.setImageResource(R.drawable.biofacial)
        binding.validarFacialButton.isEnabled = false

        verificarConectividade()
        permissions = Permissions(applicationContext)
        permissions!!.getPermissions()

        binding.validarFacialButton.setOnClickListener {
            verificarConectividade()
            if(connect) {
                validarBiometriaFacial()
                binding.validarFacialButton.text = Constants.VALIDANDO_BIO_FACIAL
                binding.validarFacialButton.isEnabled = false
                binding.cancelarButton.isEnabled = false
                binding.cameraCaptureButton.isEnabled = false
            }
        }

        binding.cameraCaptureButton.setOnClickListener {
            verificarConectividade()
            if(connect) { capturarImagem() }
        }

        binding.cancelarButton.setOnClickListener {
            val intent = Intent()
            setResult(Activity.RESULT_CANCELED, intent)
            finish()
        }
    }

    private fun capturarImagem() {
        lifecycleScope.launchWhenStarted {
            getTmpFileUri().let { uri ->
                latestTmpUri = uri
                takeImageResult.launch(uri)
            }
        }
    }

    // private fun selectImageFromGallery() = selectImageFromGalleryResult.launch("image/*")

    private fun Bitmap.fixRotation(uri: Uri): Float {
        val ei = ExifInterface(uri.path!!)
        val orientation: Int = ei.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_UNDEFINED
        )

        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90F
            ExifInterface.ORIENTATION_ROTATE_180 -> 180F
            ExifInterface.ORIENTATION_ROTATE_270 -> 270F
            ExifInterface.ORIENTATION_NORMAL -> 0F
            else -> 0F
        }
    }

    private fun getTmpFileUri(): Uri {
        val tmpFile = File.createTempFile(PREFIX_IMG, FILE_FORMAT_JPEG, cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }

        mCurrentImagePath = tmpFile.absolutePath
        mCurrentUri = mCurrentImagePath.toUri()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(
                applicationContext,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                tmpFile)
        } else {
            Uri.fromFile(tmpFile)
        }
    }

    private fun verificarConectividade() {
        connect = NetworkUtils().verifyAvailableNetwork(this@BiometriaFacialActivity)
        if (!connect) showSimpleAlert(Constants.PRECISA_INTERNET_VALIDAR_BIO_FACIAL)
    }

    private fun validarBiometriaFacial() {
        Thread(Runnable {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .addInterceptor { chain ->
                        val originalRequest = chain.request()
                        val newRequest = originalRequest.newBuilder()
                            .header(
                                Settings.ENV.OCP_APIM_SUBSCRIPTION_KEY,
                                Settings.ENV.getValueOcpApimSubscriptionKey()
                            ).build()
                        chain.proceed(newRequest)
                    }.build()

                val bitmapInput: Bitmap = BitmapFactory.decodeFile(mCurrentImagePath)
                val stream = ByteArrayOutputStream()
                val bitmapOutput: Bitmap
                val degrees = bitmapInput.fixRotation(mCurrentUri)
                val matrix = Matrix()

                matrix.setRotate(degrees)

                bitmapOutput = Bitmap.createBitmap(bitmapInput, 0, 0, bitmapInput.width,
                    bitmapInput.height, matrix, true)

                bitmapOutput.compress(Bitmap.CompressFormat.JPEG, 75, stream)

                val byteArray = stream.toByteArray()
                val imageEncoded = Base64.encodeToString(byteArray, Base64.DEFAULT)

                val bodyBioFacial = BiometriaFacial(
                    mCodigoPessoaHap.toString(),
                    arrayListOf(imageEncoded!!),
                    mNomeAplicacao,
                    mRotacionar!!,
                    mIgnorarMascara!!,
                    mImgQualityPersist!!,
                    mAngulo!!
                )

                val g = GsonBuilder().create()
                val jsonString = g.toJson(bodyBioFacial)

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val json = jsonString.toRequestBody(mediaType)

                var selectBiofaceUrl = ""
                if (mIsLivenessService == "S") {
                    selectBiofaceUrl = Settings.URL_SERVICE.WSBIOFACE_VALIDAR
                } else {
                    selectBiofaceUrl = Settings.URL_SERVICE.BIO_WSBIOFACE_VERIFICACAO
                }

                val request = Request.Builder()
                    .url(selectBiofaceUrl)
                    .post(json)
                    .build()

                val response = client.newCall(request).execute()
                val responseBody = response.body!!.string()
                val statusCode = response.code

                val gson = Gson()
                val objData = gson.fromJson(responseBody, BiometriaFacialResponse::class.java)

                if (statusCode == StatusCode.OK.code && objData.cod == VerificacaoBioFace.POSITIVA.value) {
                    resultFacialBiometrics(objData.cod, objData.mensagem)
                } else if (statusCode == StatusCode.OK.code
                    && objData.cod == VerificacaoBioFace.NEGATIVA.value
                    || objData.cod == VerificacaoBioFace.PESSOA_NAO_ENCONTRADA.value
                    || objData.cod == VerificacaoBioFace.ROSTO_NAO_ENCONTRADO.value
                    || objData.cod == VerificacaoBioFace.FOTO_FALSA_DETECTADA.value) {
                    resultFacialBiometrics(objData.cod, objData.mensagem)
                } else {
                    resultFacialBiometrics(statusCode, Constants.SERVICO_RECONHECIMENTO_BIOMETRIA_FACIAL_INDISPONIVEL)
                }

            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }).start()

    }

    private fun resultFacialBiometrics(codigo: Int, memsagem: String) {
        val intent = Intent()
        intent.putExtra("resultFacialBioCodigo", codigo)
        intent.putExtra("resultFacialBioMensagem", memsagem)
        setResult(Activity.RESULT_OK, intent)
        finish()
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

    companion object {
        private val TAG = BiometriaFacialActivity::class.java.simpleName
        const val FILE_FORMAT_JPEG = ".jpeg"
        const val PREFIX_IMG = "tmp_"
    }
}
