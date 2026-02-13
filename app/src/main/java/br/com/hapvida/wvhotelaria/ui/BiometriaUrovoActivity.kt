package br.com.hapvida.wvhotelaria.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.device.DeviceManager
import android.graphics.Bitmap
import android.graphics.Color
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Message
import android.os.PowerManager
import android.os.PowerManager.WakeLock
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import androidx.core.net.toUri
import br.com.hapvida.wvhotelaria.R
import br.com.hapvida.wvhotelaria.futronictech.MyBitmapFile
import br.com.hapvida.wvhotelaria.model.CadastroOnlineBiometria
import br.com.hapvida.wvhotelaria.model.response.ResponseBiometriaOnline
import br.com.hapvida.wvhotelaria.urovo.DataStorage
import br.com.hapvida.wvhotelaria.urovo.OtgUtils
import br.com.hapvida.wvhotelaria.utils.BancoEnv
import br.com.hapvida.wvhotelaria.utils.Constants
import br.com.hapvida.wvhotelaria.utils.NetworkUtils
import br.com.hapvida.wvhotelaria.utils.Settings
import br.com.hapvida.wvhotelaria.utils.SharedPreference
import br.com.hapvida.wvhotelaria.utils.StatusCode
import com.biominiseries.BioMiniFactory
import com.biominiseries.CaptureResponder
import com.biominiseries.IBioMiniDevice
import com.biominiseries.IUsbEventHandler
import com.biominiseries.util.Logger
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.TimeUnit
import android.provider.Settings as SettingsProvider

@Suppress("DEPRECATED_IDENTITY_EQUALS")
class BiometriaUrovoActivity : AppCompatActivity() {


    private lateinit var mContext: Context
    private lateinit var mDataStorage: DataStorage
    private lateinit var mPermissionIntent: PendingIntent

    private var sharedPreference: SharedPreference? = null

    private var mDeviceManager = DeviceManager()
    private var mBioMiniFactory: BioMiniFactory? = null
    private var mCurrentDevice: IBioMiniDevice? = null
    private var mUsbManager: UsbManager? = null
    private var mUsbDevice: UsbDevice? = null

    private var mWakeLock: WakeLock? = null
    private val mCaptureOption = IBioMiniDevice.CaptureOption()
    private val mUsers: ArrayList<UserData> = ArrayList()
    private var mDetect_core = 0
    private var mTemplateQualityEx = 0
    private var mUserName = ""
    private var mEncyptKey: String? = ""

    private var mTemplateData: IBioMiniDevice.TemplateData? = null
    private val mCaptureImage: Bitmap? = null
    private var mTransferMode: IBioMiniDevice.TransferMode? = null
    private var mCaptureStartTime: Long = 0
    private var isAbortCapturing = false

    private var connect: Boolean = false

    private var url: String = ""

    private var mCodigoPessoaHap: Long = 0L
    private var mDedo: Int = 0
    private var mPerfilSelecionado: String? = null
    private var isReceiverRegistered = false

    companion object {
        private val TAG = BiometriaUrovoActivity::class.java.simpleName

        private const val ACTION_USB_PERMISSION: String = "com.android.example.USB_PERMISSION"
        private const val REQUEST_WRITE_PERMISSION: Int = 786
        private const val FILE_SELECT_CODE: Int = 511

        @SuppressLint("StaticFieldLeak")
        private var mButtonScan: Button? = null
        @SuppressLint("StaticFieldLeak")
        private var mButtonCancel: Button? = null
        @SuppressLint("StaticFieldLeak")
        private var mMessage: TextView? = null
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

        var mImageFP: ByteArray? = null // TEMP
        var mImageWidth = 0
        var mImageHeight = 0

        private var mBitmapFP: Bitmap? = null
        private var mIsParamInitiated: Boolean = false

        // Basic Event
        private const val BASE_EVENT: Int = 3000
        private const val ACTIVATE_USB_DEVICE: Int = BASE_EVENT + 1
        private const val REMOVE_USB_DEVICE: Int = BASE_EVENT + 2
        private const val UPDATE_DEVICE_INFO: Int = BASE_EVENT + 3
        private const val REQUEST_USB_PERMISSION: Int = BASE_EVENT + 4
        private const val MAKE_DELAY_1SEC: Int = BASE_EVENT + 5
        private const val ADD_DEVICE: Int = BASE_EVENT + 6
        private const val CLEAR_VIEW_FOR_CAPTURE: Int = BASE_EVENT + 8
        private const val SET_TEXT_LOGVIEW: Int = BASE_EVENT + 10
        private const val MAKE_TOAST: Int = BASE_EVENT + 11
        private const val SHOW_CAPTURE_IMAGE_DEVICE: Int = BASE_EVENT + 12

        private const val REQUEST_FILE_FORMAT = 1

        private const val FINGER_PATCH1_53S = "/sys/devices/virtual/pogo/pogo_pin/pogo_otg_mode" //finger

        private const val BioMiniSlim2S = 0x0421
        // private const val BioMiniSlim3 = 0x0460
        // private const val BioMiniSlim3HID = 0x0423
    }

    @SuppressLint("SetTextI18n")
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_biometria)

        mContext = this@BiometriaUrovoActivity
        sharedPreference = SharedPreference(mContext)

        OtgUtils.setPOGOPINEnable(true)

        verificarConectividade()
        initDataStorage()

        mButtonScan = findViewById<View>(R.id.btnScan) as Button
        mButtonCancel = findViewById<View>(R.id.btnCancel) as Button
        mMessage = findViewById<View>(R.id.tvMessage) as TextView
        mPerfil = findViewById<View>(R.id.tvPerfil) as TextView
        mNomeBio = findViewById<View>(R.id.tvNomeBio) as TextView
        mScannerInfo = findViewById<View>(R.id.tvScannerInfo) as TextView
        mFingerImage = findViewById<View>(R.id.imageFinger) as ImageView
        mFingerImageValidate = findViewById<View>(R.id.imgFingerValidate) as ImageView

        requestWakeLock()

        if (mUsbManager == null) {
            mUsbManager = getSystemService(USB_SERVICE) as UsbManager
        } else {
            mScannerInfo!!.text = Constants.LEITOR_NAO_IDENTIFICADO
        }

        mCodigoPessoaHap = intent.getLongExtra("codigoPessoaHap", 0L)
        mNomeBio!!.text = intent.getStringExtra("nome")
        mDedo = intent.getIntExtra("dedo", 0)
        mPerfil!!.text = intent.getStringExtra("perfil")
        mPerfilSelecionado = intent.getStringExtra("perfil")


        if (mCodigoPessoaHap <= 0 || mNomeBio!!.text == null || mDedo < -1
            || mDedo > 10 || mPerfil == null) {
            OtgUtils.setPOGOPINEnable(false)
            super.onBackPressed()
        }

        // Initialize UI message with "Please wait" instead of "Not connected" error
        mScannerInfo!!.text = mContext.resources.getString(R.string.update_msg_checking)
        setLogInTextView(mContext.resources.getString(R.string.update_msg_checking))
        runOnUiThread { setUiClickable(true) }

        verifyFingerBioValidate(mDedo)
        verifyBackHostMode(mContext)

        mButtonScan!!.setOnClickListener {
            verificarConectividade()
            verifyBackHostMode(mContext)
            
            if (mCurrentDevice == null) {
                Log.d(TAG, "mCurrentDevice is null, trying to re-identify...")
                addDeviceToUsbDeviceList(showError = true)
                return@setOnClickListener
            }

            runOnUiThread { setUiClickable(false) }
            if (mCurrentDevice != null && mCurrentDevice!!.isCapturing) {
                val err = mContext.resources.getString(R.string.error_other_capture_runnging)
                setLogInTextView(err)
                runOnUiThread { setUiClickable(false) }
            }

            // Log.d(TAG, "START! <mButtonScan>")

            doSinlgeCapture()
        }

        mButtonCancel!!.setOnClickListener {
            val intent = Intent()
            setResult(Activity.RESULT_CANCELED, intent)
            finish()
        }

        initUsbListener()
        controlPower(true)
        // Give it a small delay before checking for device, as power-on might take a moment
        mHandler.sendEmptyMessageDelayed(ADD_DEVICE, 500)
    }

    override fun onPostResume() {
        super.onPostResume()
        Log.d(TAG, "onPostResume()")
        if (mWakeLock != null && !mWakeLock!!.isHeld) mWakeLock!!.acquire(10*60*1000L /*10 minutes*/)
    }

    override fun onResume() {
        super.onResume();
        Log.d(TAG,"onResume()")

        // addDeviceToUsbDeviceList() // Movido para onCreate e tratado via Receiver
        
        // Prevent the module from being unable to connect due to power-off caused by other applications and failure to perform power-on.
        // Only call controlPower if we don't have a device yet or if it's disconnected
        if (mCurrentDevice == null && mUsbDevice == null) {
            controlPower(true)
        }
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause()")
        if (mWakeLock != null && mWakeLock!!.isHeld) mWakeLock!!.release()
        
        if (mCurrentDevice != null) {
            if (mCurrentDevice!!.isCapturing) {
                doAbortCapture()
                while (mCurrentDevice!!.isCapturing) {
                    SystemClock.sleep(10)
                }
            }
        }

        // Removido o fechamento do factory e limpeza do device aqui para evitar perder estado no diálogo de permissão
        /*
        if (mBioMiniFactory != null) {
            if (mUsbDevice != null) mBioMiniFactory!!.removeDevice(mUsbDevice)
            mBioMiniFactory!!.close()
            mUsbDevice = null
            mCurrentDevice = null
        }
        
        unregisterUsbReceiver()
        */
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop()")
        if (mWakeLock != null && mWakeLock!!.isHeld) mWakeLock!!.release()
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy()")

        if (mCurrentDevice != null) {
            if (mCurrentDevice!!.isCapturing) {
                doAbortCapture()
                while (mCurrentDevice!!.isCapturing) {
                    SystemClock.sleep(10)
                }
            }
        }

        if (mBioMiniFactory != null) {
            if (mUsbDevice != null) mBioMiniFactory!!.removeDevice(mUsbDevice)
            mBioMiniFactory!!.close()
            mUsbDevice = null
            mCurrentDevice = null
        }

        unregisterUsbReceiver()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_WRITE_PERMISSION && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            setLogInTextView("write permission granted")
            requestBatteryOptimization()
        }
    }

    // The Handler that gets information back from the Scan
    private val mHandler = @SuppressLint("HandlerLeak")

    object : Handler() {
        @SuppressLint("SetTextI18n")
        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            when (msg.what) {
                ACTIVATE_USB_DEVICE -> {
                    if (mUsbDevice != null) Log.d(TAG, "ACTIVATE_USB_DEVICE : " + mUsbDevice!!.deviceName)
                    createBioMiniDevice()
                }

                REMOVE_USB_DEVICE -> {
                    Log.d(TAG, "REMOVE_USB_DEVICE")
                    removeDevice()
                }

                UPDATE_DEVICE_INFO -> {
                    Log.d(TAG, "UPDATE_DEVICE_INFO")
                }

                REQUEST_USB_PERMISSION -> {
                    Log.d(TAG, "REQUEST_USB_PERMISSION")
                    val intent = Intent(ACTION_USB_PERMISSION)
                    intent.setPackage(mContext.packageName)
                    mPermissionIntent = PendingIntent.getBroadcast(mContext, 0, intent, getPendingIntentFlags())
                    mUsbManager!!.requestPermission(mUsbDevice, mPermissionIntent)
                }

                MAKE_DELAY_1SEC -> {
                    Log.d(TAG, "MAKE_DELAY_1SEC")
                    try {
                        Thread.sleep(1000)
                    } catch (e: InterruptedException) {
                        e.printStackTrace()
                    }
                }

                ADD_DEVICE -> {
                    Log.d(TAG, "ADD_DEVICE")
                    addDeviceToUsbDeviceList(showError = false)
                }

                CLEAR_VIEW_FOR_CAPTURE -> {
                    Log.d(TAG, "CLEAR_VIEW_FOR_CAPTURE")
                    cleareViewForCapture()
                }

                SET_TEXT_LOGVIEW -> {
                    Log.d(TAG, "SET_TEXT_LOGVIEW")
                    Log.d(TAG, msg.obj.toString())
                }

                MAKE_TOAST -> {
                    Log.d(TAG, "MAKE_TOAST : " + msg.obj)
                }

                SHOW_CAPTURE_IMAGE_DEVICE -> {
                    Log.d(TAG, "SHOW_CAPTURE_IMAGE_DEVICE")
                    var captureImgDev = msg.obj as Bitmap?
                    captureImgDev = replaceBitmapColor(captureImgDev, Color.argb(0, 0, 0, 0))
                    captureImgDev = getAlphaBitmap(captureImgDev, Color.BLACK)
                    mFingerImage?.setImageBitmap(captureImgDev)
                }
            }
        }
    }

    private fun getPendingIntentFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
    }

    fun controlPower(enable: Boolean) {
        mDeviceManager.setSettingProperty(
            "File-$FINGER_PATCH1_53S",
            if (enable) "2" else "0"
        )
    }

    fun getBackHostModeFlag(context: Context): Boolean {
        val uri: Uri = "content://settings/system/".toUri()
        val projection = arrayOf("value")
        val selection = "name=?"
        val selectionArgs = arrayOf("sys.docker.function")
        var backHostMode = false

        context.contentResolver.query(
            uri,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val valueColumnIndex = cursor.getColumnIndexOrThrow("value")
                val value = cursor.getString(valueColumnIndex)
                backHostMode = value == "1"
            }
            cursor.close()
        }

        Log.d(TAG, "BackHostModeFlag : $backHostMode")
        return backHostMode
    }

    private fun addDeviceToUsbDeviceList(showError: Boolean = false) {
        Log.d(TAG, "START! (showError=$showError)")
        if (mUsbManager == null) {
            Log.d(TAG, "mUsbManager is null")
            mUsbManager = getSystemService(USB_SERVICE) as UsbManager
        }
        
        // Se mUsbDevice não é nulo e já tem permissão, não precisamos fazer nada
        if (mUsbDevice != null && mUsbManager!!.hasPermission(mUsbDevice)) {
            Log.d(TAG, "usbdevice is already set and has permission!")
            if (mCurrentDevice == null) {
                mHandler.sendEmptyMessage(ACTIVATE_USB_DEVICE)
            }
            return
        }

        val deviceList = mUsbManager!!.deviceList
        var found = false
        val deviceIter: Iterator<UsbDevice> = deviceList.values.iterator()
        while (deviceIter.hasNext()) {
            val device = deviceIter.next()
            Log.d(TAG, "Device: $device")
            if (device.vendorId == 0x16d1) {
                Log.d(TAG, "found suprema usb device")
                mUsbDevice = device
                found = true
                if (!mUsbManager!!.hasPermission(mUsbDevice)) {
                    Log.d(TAG, "This device need to Usb Permission!")
                    mHandler.sendEmptyMessage(REQUEST_USB_PERMISSION)
                } else {
                    Log.d(TAG,"This device alread have USB permission! please activate this device.")
                    mHandler.sendEmptyMessage(ACTIVATE_USB_DEVICE)
                }
            } else {
                Log.d(TAG,"This device is not suprema device!  : " + device.vendorId)
            }
        }

        if (!found) {
            Log.d(TAG, "No Suprema device found in current USB list")
            if (showError) {
                runOnUiThread {
                    mScannerInfo!!.text = mContext.resources.getString(R.string.error_device_not_conneted)
                    setLogInTextView(mContext.resources.getString(R.string.error_device_not_conneted))
                }
            }
        }
    }

    private fun initDataStorage() {
        Logger.d("START!")
        mDataStorage = DataStorage()
        mDataStorage.init(mContext)
    }

    private fun setInitPreference() {
        Log.d(TAG, "START! <setInitPreference>")

        //HW LFD
        val device: UsbDevice? = mUsbDevice
        if (device == null) {
            Logger.e("No Usb Device. Return.")
            // Log.d(TAG, "No Usb Device. Return.")
            return
        }

        val bioMiniDevice: IBioMiniDevice? = mCurrentDevice
        if (bioMiniDevice == null) {
            Logger.e("No BioMini Device. Return.")
            // Log.d(TAG, "No BioMini Device. Return.")
            return
        }
    }

    private fun removeDevice() {
        Log.d(TAG, "removeDevice()")
        if (mBioMiniFactory != null) {
            mBioMiniFactory!!.removeDevice(mUsbDevice)
            mBioMiniFactory!!.close()
        }

        mUsbDevice = null
        mCurrentDevice = null
        cleareViewForCapture()
        clearSharedPreferenceData()
    }

    inner class UserData(var name: String, data: ByteArray, len: Int) {
        var template: ByteArray = data.copyOf(len)
    }

    private fun setUiClickable(isClickable: Boolean = true) {
        mButtonScan!!.isEnabled = isClickable
    }

    @Synchronized
    private fun setLogInTextView(msg: String) {
        sendMsgToHandler(SET_TEXT_LOGVIEW, msg)
    }

    private fun requestWakeLock() {
        Log.d(TAG, "requestWakeLock()")
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        mWakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, ":BioMini WakeLock")
        mWakeLock!!.acquire(10*60*1000L) // 10 minutes
    }

    private fun sendMsgToHandler(what: Int, msgToSend: String) {
        val msg = Message()
        msg.what = what
        msg.obj = msgToSend
        mHandler.sendMessage(msg)
    }

    private fun sendMsgToHandler(what: Int, objToSend: Any) {
        val msg = Message()
        msg.what = what
        msg.obj = objToSend
        mHandler.sendMessage(msg)
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun initUsbListener() {
        if (isReceiverRegistered) return

        Log.d(TAG, "initUsbListener(): Registering USB receiver")

        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }

        // Android 14 (API 34) requires RECEIVER_EXPORTED or RECEIVER_NOT_EXPORTED
        // for receivers registered in code.
        val listenFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RECEIVER_EXPORTED
        } else {
            0
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mContext.registerReceiver(mUsbReceiver, filter, listenFlags)
        } else {
            mContext.registerReceiver(mUsbReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private fun unregisterUsbReceiver() {
        if (isReceiverRegistered) {
            try {
                mContext.unregisterReceiver(mUsbReceiver)
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering receiver", e)
            }
            isReceiverRegistered = false
        }
    }

    private var ACTION_USB_STRING = ""

    private val mUsbReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (val action = intent.action) {
                ACTION_USB_PERMISSION -> {
                    ACTION_USB_STRING = action
                    Log.d(TAG, "mUsbReceiver——ACTION_USB_PERMISSION!")
                    val hasUsbPermission =
                        intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    
                    Log.d(TAG, "Permission granted: $hasUsbPermission")
                    
                    val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }

                    if (hasUsbPermission) {
                        val deviceToActivate = device ?: mUsbDevice
                        if (deviceToActivate != null) {
                            mUsbDevice = deviceToActivate
                            Log.d(TAG, "${mUsbDevice!!.deviceName} has USB permission. Activating...")
                            mHandler.sendEmptyMessage(ACTIVATE_USB_DEVICE)
                        } else {
                            Log.e(TAG, "USB permission granted but UsbDevice is null!")
                        }
                    } else {
                        Log.e(TAG, "USB permission denied by user or system.")
                        runOnUiThread {
                            setLogInTextView(mContext.resources.getString(R.string.strPermissionDeny))
                        }
                    }
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    Log.d(TAG, "mUsbReceiver——ACTION_USB_DEVICE_ATTACHED!")
                    // ACTION_USB_STRING = action
                    addDeviceToUsbDeviceList(showError = false)
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Log.d(TAG, "mUsbReceiver——ACTION_USB_DEVICE_DETACHED")
                    // ACTION_USB_STRING = action
                    mScannerInfo!!.text = resources.getString(R.string.usb_detached)
                    setLogInTextView(resources.getString(R.string.usb_detached))
                    runOnUiThread { setUiClickable(false) }
                    removeDevice()
                }

                else -> {
                    // code
                }
            }
        }
    }

    private var mCaptureCallBack: CaptureResponder = object : CaptureResponder() {

        override fun onCapture(context: Any, fingerState: IBioMiniDevice.FingerState) {
            super.onCapture(context, fingerState)
        }

        override fun onCaptureEx(
            context: Any,
            option: IBioMiniDevice.CaptureOption,
            capturedImage: Bitmap,
            capturedTemplate: IBioMiniDevice.TemplateData?,
            fingerState: IBioMiniDevice.FingerState,
        ): Boolean {
            // Log.d(TAG, "onCaptureEx()  : " + mCaptureOption.captureFuntion.toString())
            // Log.d(TAG,"onCaptureEx()  TemplateData is not null!")
            mTemplateData = capturedTemplate

            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.ENROLLMENT && mTemplateData != null) {
                // Log.d(TAG,"onCaptureEx()  register user template data.")
                val result = mUsers.add(UserData(mUserName, mTemplateData!!.data, mTemplateData!!.data.size))

                if (result) {
                    setLogInTextView(resources.getString(R.string.enroll_ok) + " for User : " + mUserName)
                } else {
                    setLogInTextView(mUserName + " " + resources.getString(R.string.enroll_fail) + " for ID : " + mUserName)
                }
            }

            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.VERIFY && mTemplateData != null) {
                if (capturedTemplate != null) {
                    var isMatched = false
                    var matchedName = ""
                    for (ud in mUsers) {
                        if (mCurrentDevice!!.verify(
                                mTemplateData!!.data, mTemplateData!!.data.size,
                                ud.template, ud.template.size
                            )
                        ) {
                            isMatched = true
                            matchedName = ud.name
                            break
                        }
                    }
                    if (isMatched) {
                        // Log.d(TAG,"onCaptureEx()  Match found : $matchedName")
                        setLogInTextView(resources.getString(R.string.verify_ok))
                        setLogInTextView(resources.getString(R.string.verify_id) + " " + matchedName)
                    } else {
                        if (mCurrentDevice!!.lastError.value() == IBioMiniDevice.ErrorCode.ERR_TEMPLATE_TYPE.value()) {
                            setLogInTextView(resources.getString(R.string.verify_not_match_by_templateType))
                        } else {
                            setLogInTextView(resources.getString(R.string.verify_not_match_by_tempateData))
                        }
                    }
                } else {
                    // Log.d(TAG, "onCaptureEx()   <<ERROR>> Template is not extracted...")
                    setLogInTextView(resources.getString(R.string.verify_fail))
                }
            }

            // if((option.captureFuntion != IBioMiniDevice.CaptureFuntion.START_CAPTURING
            // && option.captureFuntion != IBioMiniDevice.CaptureFuntion.NONE))

            if (capturedTemplate != null) {
                // Log.d(TAG,"onCaptureEx()  check additional capture result.")
                if (mCurrentDevice != null && mCurrentDevice!!.lfdLevel > 0) {
                    setLogInTextView("onCaptureEx()  LFD SCORE : " + mCurrentDevice!!.lfdScoreFromCapture)
                }
                if (mDetect_core == 1) {
                    val _coord = mCurrentDevice!!.coreCoordinate
                    setLogInTextView("onCaptureEx()  Core Coordinate X : " + _coord[0] + " Y : " + _coord[1])
                }
                if (mTemplateQualityEx == 1) {
                    val templateQualityExValue = mCurrentDevice!!.templateQualityExValue
                    setLogInTextView("onCaptureEx()  template Quality : $templateQualityExValue")
                }
            }

            // FPQuality Example
            if (mCurrentDevice != null) {
                val imageData = mCurrentDevice!!.captureImageAsRAW_8
                if (imageData != null) {
                    val mode = IBioMiniDevice.FpQualityMode.NQS_MODE_DEFAULT
                    val fpquality = mCurrentDevice!!.getFPQuality(
                        imageData,
                        mCurrentDevice!!.imageWidth,
                        mCurrentDevice!!.imageHeight,
                        mode.value()
                    )

                    Log.d(TAG,"onCaptureEx()   fpquality : $fpquality")

                    mImageWidth = mCurrentDevice!!.imageWidth
                    mImageHeight = mCurrentDevice!!.imageHeight
                    // Log.d(TAG,"onCaptureEx()   mImageWidth : $mImageWidth & mImageHeight : $mImageHeight")
                    mImageFP = imageData
                }
            }

            /* TODO
            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.CAPTURE_SINGLE) setLogInTextView(
                // resources.getString(R.string.capture_single_ok)
            )

            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.CAPTURE_AUTO) setLogInTextView(
                // resources.getString(R.string.capture_auto_ok)
            )
            */

            Log.d(TAG,"onCaptureEx()  capture time = " + (System.currentTimeMillis() - mCaptureStartTime))
            sendMsgToHandler(SHOW_CAPTURE_IMAGE_DEVICE, capturedImage)

            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.CAPTURE_SINGLE
                || option.captureFuntion == IBioMiniDevice.CaptureFuntion.ENROLLMENT
                || option.captureFuntion == IBioMiniDevice.CaptureFuntion.VERIFY) {
                Log.d(TAG,"onCaptureEx() set ui event is available.")
                stopScanBio()
            }

            return true
        }

        override fun onCaptureError(context: Any, errorCode: Int, error: String) {
            if (errorCode == IBioMiniDevice.ErrorCode.CTRL_ERR_IS_CAPTURING.value()) {
                setLogInTextView("Other capture function is running. abort capture function first!")
            } else if (errorCode == IBioMiniDevice.ErrorCode.CTRL_ERR_CAPTURE_ABORTED.value()) {
                Log.d(TAG, "CTRL_ERR_CAPTURE_ABORTED occured.")
            } else if (errorCode == IBioMiniDevice.ErrorCode.CTRL_ERR_FAKE_FINGER.value()) {
                setLogInTextView("Fake Finger Detected")
                if (mCurrentDevice != null && mCurrentDevice!!.lfdLevel > 0) {
                    setLogInTextView("LFD SCORE : " + mCurrentDevice!!.lfdScoreFromCapture)
                }
            } else {
                setLogInTextView(mCaptureOption.captureFuntion.name + " is fail by " + error)
                setLogInTextView("Please try again.")
            }
            runOnUiThread { setUiClickable() }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun createBioMiniDevice() {
        Log.d(TAG, "createBioMiniDevice()")

        if (mUsbDevice == null) {
            setLogInTextView(resources.getString(R.string.error_device_not_conneted))
            runOnUiThread { setUiClickable(false) }
            return
        }

        if (mBioMiniFactory != null) {
            mBioMiniFactory!!.close()
        }

        Log.d(TAG,"createBioMiniDevice() new BioMiniFactory( )")
        mBioMiniFactory = object : BioMiniFactory(mContext, mUsbManager) {
            // for android sample
            override fun onDeviceChange(event: IUsbEventHandler.DeviceChangeEvent, dev: Any) {
                Log.d(TAG,"onDeviceChange : $event")
                handleDevChange(event, dev)
            }
        }

        Log.d(TAG, "createBioMiniDevice()   new BioMiniFactory( ) : $mBioMiniFactory")

        // val _transferMode: Boolean = mSettingFragment.mDataStorage.getUseNativeUsbModeParam() // DELETE
        // Log.d(TAG, "_transferMode : $_transferMode")
        // setTransferMode(_transferMode, false)

        val result = (mBioMiniFactory as BioMiniFactory).addDevice(mUsbDevice)

        if (result) {
            mCurrentDevice = (mBioMiniFactory as BioMiniFactory).getDevice(0)
            if (mCurrentDevice != null) {
                // Log.d(TAG, "mCurrentDevice attached : $mCurrentDevice")
                mScannerInfo!!.text = "${resources.getString(R.string.device_attached)} : ${mCurrentDevice!!.deviceInfo.deviceName}"
                setLogInTextView(resources.getString(R.string.device_attached))
                runOnUiThread {
                    if (mCurrentDevice != null /*&& mCurrentDevice.getDeviceInfo() != null*/) {
                        Log.d(TAG, "createBioMiniDevice : ${mCurrentDevice!!.deviceInfo.deviceName}")
                        // mDeviceTextView.setText(mCurrentDevice!!.deviceInfo.deviceName)
                        // mToolbar.setTitle(mCurrentDevice!!.deviceInfo.deviceName)
                        // mSerialNumTextView.setText(mCurrentDevice!!.deviceInfo.deviceSN)
                        // mFwVersionTextView.setText(mCurrentDevice!!.deviceInfo.versionFW)
                        // mSdkInfoTextView.setText(mBioMiniFactory.getSdkVersionInfo())

                        /*
                        if (mCurrentDevice!!.deviceInfo.scannerType.deviceClass == IBioMiniDevice.ScannerClass.HID_DEVICE) {
                            Log.d(TAG, "createBioMiniDevice : ${mCurrentDevice!!.deviceInfo.scannerType.name}")
                            // mFwVersionTextView.setVisibility(View.VISIBLE)
                            // mFwVersionTextViewMenu.setVisibility(View.VISIBLE)
                            // mFwVersionTextView.setText(mCurrentDevice!!.deviceInfo.versionFW)
                        } else {
                            Log.d(TAG, "createBioMiniDevice : ELSE")
                            // mFwVersionTextView.setVisibility(View.GONE)
                            // mFwVersionTextViewMenu.setVisibility(View.GONE)
                        }
                        */

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            requestWritePermission()
                        }

                        setInitPreference()
                        getDefaultParameterFromDevice()
                        cleareImageView()
                        doSinlgeCapture()
                    }
                }
            } else {
                Log.d(TAG, "mCurrentDevice is null")
            }
        } else {
            Log.d(TAG, "addDevice is fail!")
        }
        // mBioMiniFactory.setTransferMode(IBioMiniDevice.TransferMode.MODE2);
    }

    private fun handleDevChange(event: IUsbEventHandler.DeviceChangeEvent, dev: Any) {
        Log.d(TAG, "START! <handleDevChange>")
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private fun requestWritePermission() {
        Log.d(TAG, "START! <requestWritePermission>")
        if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                REQUEST_WRITE_PERMISSION
            )
        } else {
            Log.d(TAG, "WRITE_EXTERNAL_STORAGE permission already granted!")
            requestBatteryOptimization()
        }
    }

    private fun requestBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent()
            val packageName = packageName
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                // Log.d(TAG,"ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
                intent.setAction(SettingsProvider.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.setData("package:$packageName".toUri())
                startActivity(intent)
            }
        }
    }

    private fun cleareImageView() {
         if (mFingerImage != null) mFingerImage?.setImageBitmap(null)
    }

    private fun cleareViewForCapture() {
        cleareImageView()
    }

    private fun doSinlgeCapture() {
        Log.d(TAG, "START!")
        mCaptureStartTime = System.currentTimeMillis()
        mTemplateData = null
        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.CAPTURE_SINGLE
        mCaptureOption.extractParam.captureTemplate = true
        cleareViewForCapture()
        if (mCurrentDevice != null) {
            mScannerInfo!!.text = mCurrentDevice!!.deviceInfo.deviceName
            setLogInTextView(resources.getString(R.string.toast_viewpager_capturing))
            mCurrentDevice!!.captureSingle(
                mCaptureOption,
                mCaptureCallBack,
                true
            )
        }
    }

    private fun doCapturePreview() {
        mTemplateData = null
        mCaptureOption.extractParam.captureTemplate = false
        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.START_CAPTURING
        cleareViewForCapture()
        setLogInTextView(resources.getString(R.string.toast_viewpager_capturing))
        if (mCurrentDevice != null) {
            val result = mCurrentDevice!!.startCapturing(
                mCaptureOption,
                mCaptureCallBack
            )
            if (result == IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()) {
                setLogInTextView("This device is not support preview!")
            }
        }
    }

    private fun doAutoCapture() {
        // Log.d(TAG, "buttonCaptureAuto clicked")
        mTemplateData = null
        mCaptureOption.extractParam.captureTemplate = true
        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.CAPTURE_AUTO
        cleareViewForCapture()
        mCaptureOption.frameRate = IBioMiniDevice.FrameRate.LOW
        setLogInTextView(resources.getString(R.string.toast_viewpager_capturing))
        if (mCurrentDevice != null) {
            val result = mCurrentDevice!!.captureAuto(mCaptureOption, mCaptureCallBack)
            if (result == IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()) {
                setLogInTextView("This device is not support auto Capture!")
            }
        }
    }

    private fun doAbortCapture() {
        Thread(Runnable {
            if (mCurrentDevice != null) {
                // mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.NONE;
                if (!mCurrentDevice!!.isCapturing) {
                    setLogInTextView("Capture Function is already aborted.")
                    mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.NONE
                    runOnUiThread { setUiClickable() }
                    isAbortCapturing = false
                    return@Runnable
                }
                val result = mCurrentDevice!!.abortCapturing()
                // Log.d(TAG, "Run: abortCapturing : $result")
                if (result == 0) {
                    if (mCaptureOption.captureFuntion != IBioMiniDevice.CaptureFuntion.NONE) setLogInTextView(
                        mCaptureOption.captureFuntion.name + " is aborted."
                    )

                    mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.NONE
                    runOnUiThread { setUiClickable() }
                    isAbortCapturing = false
                } else {
                    if (result == IBioMiniDevice.ErrorCode.ERR_CAPTURE_ABORTING.value()) {
                        setLogInTextView("abortCapture is still running.")
                    } else setLogInTextView("abort capture fail!")
                }
            }
        }).start()
    }

    private fun doExportBmp() {
        if (mCurrentDevice != null) {
            val bmp = mCurrentDevice!!.captureImageAsBmp

            if (bmp == null) {
                // Log.d(TAG, "<<ERROR>> Cannot get BMP buffer")
                setLogInTextView(resources.getString(R.string.export_bmp_fail))
                return
            }
            try {
                val strCurrentTime: String = getCurrentTime()
                val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString() + "/" + strCurrentTime + "_capturedImage.bmp")
                val fos = FileOutputStream(file)
                fos.write(bmp)
                // Log.d(TAG, "buttonExportBmp : " + file.length() + "  bmp.length : " + bmp.size)
                fos.close()
                setLogInTextView(resources.getString(R.string.export_bmp_ok))
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    private fun doExportWsq() {
        if (mCurrentDevice != null) {
            val _width = mCurrentDevice!!.imageWidth
            val _height = mCurrentDevice!!.imageHeight
            val wsq = mCurrentDevice!!.getCaptureImageAsWsq(_width, _height, 3.5f, 0 /* 0 or 180 */)

            if (wsq == null) {
                // Log.d(TAG, "<<ERROR>> Cannot get WSQ buffer")
                setLogInTextView(resources.getString(R.string.export_wsq_fail))
                return
            }
            try {
                val strCurrentTime = getCurrentTime()
                val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString() + "/" + strCurrentTime + "_capturedImage.wsq")
                val fos = FileOutputStream(file)
                fos.write(wsq)
                fos.close()
                setLogInTextView(resources.getString(R.string.export_wsq_ok))
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    private fun getDefaultParameterFromDevice() {
        // Log.d(TAG, "START!")
        if (mCurrentDevice != null) {
            val dataStorage: DataStorage = mDataStorage
            var hw_lfd_level = 0
            var sw_lfd_level = 0
            var result = -1

            if (dataStorage.containKey(mContext, dataStorage.securityKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    val security_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.SECURITY_LEVEL).value.toInt()
                    dataStorage.securityParam = security_level
                    result = setParameterToDevice(
                        dataStorage.securityKey,
                        dataStorage.securityParam,
                        true
                    )
                } else {
                    result = setParameterToDevice(
                        dataStorage.securityKey,
                        DataStorage.DEFAULT_SECURITY_VALUE,
                        true
                    )
                }
                if (result != 0) {
                    Log.d(TAG, "setSensitivityPref(false)")
                }
            } else {
                setParameterToDevice(
                    dataStorage.securityKey,
                    dataStorage.securityParam,
                    true
                )
            }

            if (dataStorage.containKey(mContext, dataStorage.securityKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    val sensitivity_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.SENSITIVITY).value.toInt()
                    dataStorage.sensitivityPram = sensitivity_level
                    setParameterToDevice(
                        dataStorage.sensitivityKey,
                        dataStorage.sensitivityPram,
                        true
                    )
                } else {
                    setParameterToDevice(
                        dataStorage.sensitivityKey,
                        DataStorage.DEFAULT_SENSITIVITY_VALUE,
                        true
                    )
                }
                if (result != 0) {
                    Log.d(TAG, "setSecurityPref(false)")
                }
            } else {
                setParameterToDevice(
                    dataStorage.sensitivityKey,
                    dataStorage.sensitivityPram,
                    true
                )
            }

            if (dataStorage.containKey(mContext, dataStorage.timeoutKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    val timeout = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.TIMEOUT).value.toInt()
                    dataStorage.timeoutParam = timeout / 1000
                    setParameterToDevice(
                        dataStorage.timeoutKey,
                        dataStorage.timeoutParam,
                        true
                    )
                } else setParameterToDevice(
                    dataStorage.timeoutKey,
                    DataStorage.DEFAULT_TIMEOUT_VALUE,
                    true
                )

                if (result != 0) {
                    Log.d(TAG, "setTimeOutPref(false)")
                }
            } else {
                setParameterToDevice(
                    dataStorage.timeoutKey,
                    dataStorage.timeoutParam,
                    true
                )
            }

            if (dataStorage.containKey(mContext, dataStorage.lfdWithDeviceKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    hw_lfd_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.DETECT_FAKE_HW).value.toInt()
                    dataStorage.lfdWithDeviceParam = hw_lfd_level
                    setParameterToDevice(
                        dataStorage.lfdWithDeviceKey,
                        dataStorage.lfdWithDeviceParam,
                        true
                    )
                } else result = setParameterToDevice(
                    dataStorage.lfdWithDeviceKey,
                    DataStorage.DEFAULT_LFD_WITH_DEVICE_VALUE,
                    true
                )

                if (result != 0) {
                    Log.d(TAG, "setHwLfdPref(false)")
                }
            } else {
                setParameterToDevice(
                    dataStorage.lfdWithDeviceKey,
                    dataStorage.lfdWithDeviceParam,
                    true
                )
            }

            if (dataStorage.containKey(mContext, dataStorage.lfdWithSdkKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    sw_lfd_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.DETECT_FAKE_SW).value.toInt()
                    dataStorage.lfdWithSdkParam = sw_lfd_level
                    setParameterToDevice(
                        dataStorage.lfdWithSdkKey,
                        dataStorage.lfdWithSdkParam,
                        true
                    )
                } else {
                    result = setParameterToDevice(
                        dataStorage.lfdWithSdkKey,
                        DataStorage.DEFAULT_LFD_WITH_SDK_VALUE,
                        true
                    )
                }

                if (result != 0) {
                    Log.d(TAG, "setSwLfdPref(false)")
                }
            } else {
                setParameterToDevice(
                    dataStorage.lfdWithSdkKey,
                    dataStorage.lfdWithSdkParam,
                    true
                )
            }
            if (dataStorage.containKey(mContext, dataStorage.fastModeKey) === false) {
                val fast_mode = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.FAST_MODE).value == 1L
                dataStorage.setFastModeParam(fast_mode)
            } else {
                val fast_mode: Boolean = dataStorage.fastModeParam
                setParameterToDevice(
                    dataStorage.fastModeKey,
                    if (fast_mode) 1 else 0,
                    true
                )
            }

            if (dataStorage.containKey(mContext, dataStorage.cropModeKey) === false) {
                // Log.d(TAG, "this key is not used.")
                var crop_mode = false
                crop_mode = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.SCANNING_MODE).value == 1L
                result = setParameterToDevice(
                    dataStorage.cropModeKey,
                    if (crop_mode) 1 else 0,
                    true
                )
                if (result != 0) {
                    Log.d(TAG, "setCropModePref(false)")
                } else {
                    dataStorage.setCropModeParam(crop_mode)
                }
                Log.d(TAG,"crop_mode: $crop_mode")
            } else {
                Log.d(TAG, "this key is used.")
                val crop_mode: Boolean = dataStorage.cropModeParam
                setParameterToDevice(
                    dataStorage.cropModeKey,
                    if (crop_mode) 1 else 0,
                    true
                )
            }

            if (dataStorage.containKey(mContext, dataStorage.extTriggerKey) === false) {
                var ext_trigger = false
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    ext_trigger = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.EXT_TRIGGER).value == 1L
                    dataStorage.extTriggerParam = ext_trigger
                    setParameterToDevice(
                        dataStorage.extTriggerKey,
                        if (ext_trigger) 1 else 0,
                        true
                    )
                } else {
                    setParameterToDevice(
                        dataStorage.extTriggerKey,
                        if (DataStorage.DEFAULT_EXT_TRIGGER_VALUE) 1 else 0,
                        true
                    )
                }
            } else {
                setParameterToDevice(
                    dataStorage.extTriggerKey,
                    if (dataStorage.extTriggerParam) 1 else 0,
                    true
                )
            }

            val auto_sleep = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.ENABLE_AUTOSLEEP).value == 1L
            dataStorage.setAutoSleepParam(auto_sleep)
            result = setParameterToDevice(
                dataStorage.autoSleepKey,
                if (dataStorage.autoSleepParam) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setAutoSleepPref(false)")
            }

            val image_flip_180d: Boolean = dataStorage.imageFlip180dParam
            result = setParameterToDevice(
                dataStorage.imageFlip180dKey,
                if (image_flip_180d) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setImageFlip180dPref(false)")
            }

            val omnidir_verify: Boolean = dataStorage.omniDirVerifyParam
            result = setParameterToDevice(
                dataStorage.omniDirVerifyKey,
                if (omnidir_verify) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setOmniDirVerifyPref(false)")
            }

            val detect_core: Boolean = dataStorage.detectCoreParam
            result = setParameterToDevice(
                dataStorage.detectCoreKey,
                if (detect_core) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setDetectCorePref(false)")
            }

            val template_qualityEx: Boolean = dataStorage.templateQualityExParam
            result = setParameterToDevice(
                dataStorage.templateQualityExKey,
                if (template_qualityEx) 1 else 0,
                true
            )

            if (result != 0) {
                Log.d(TAG, "setTemplateQualityExPref(false)")
            }

            setTransferMode(dataStorage.useNativeUsbModeParam, false)
        }
        mIsParamInitiated = true
        // mSettingFragment.mHandler.sendEmptyMessage(mSettingFragment.EVENT_SCREEN_UPDATE)
    }

    private fun setParameterToDevice(paramName: String, value: Int, bInit: Boolean): Int {
        var result = -1
        Log.d(TAG, "paramName : $paramName value : $value")
        if (mCurrentDevice == null) return result
        
        when (paramName) {
            "pref_sensitivity" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.SENSITIVITY, value.toLong())
            )

            "pref_security" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.SECURITY_LEVEL, value.toLong())
            )

            "pref_timeout" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.TIMEOUT,
                    (value * 1000).toLong()
                )
            )

            "pref_hwlfd" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.DETECT_FAKE_HW, value.toLong())
            )

            "pref_swlfd" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.DETECT_FAKE_SW, value.toLong())
            )

            "pref_fastmode" -> {
                result = mCurrentDevice!!.setParameter(
                    IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.FAST_MODE, value.toLong())
                )
            }

            "pref_cropmode" -> {
                result = mCurrentDevice!!.setParameter(
                    IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.SCANNING_MODE, value.toLong())
                )
            }

            "pref_exttriger" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.EXT_TRIGGER, value.toLong())
            )

            "pref_autosleep" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.ENABLE_AUTOSLEEP, value.toLong())
            )

            "pref_manualsleep" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.ENABLE_MANUAL_SLEEP, value.toLong())
            )

            "pref_imageflip180d" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.IMAGE_FLIP, value.toLong())
            )

            "pref_omniDirVerify" -> result = mCurrentDevice!!.setParameter(
                IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.AUTO_ROTATE, value.toLong())
            )

            "pref_detectcore" -> {
                result = mCurrentDevice!!.setParameter(
                    IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.DETECT_CORE, value.toLong())
                )

                mDetect_core = value
            }

            "pref_templatequalityex" -> {
                result = mCurrentDevice!!.setParameter(
                    IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.TEMPLATE_QUALITY_EX, value.toLong())
                )

                mTemplateQualityEx = value
            }

            "pref_exporttemplatetype" -> {
                Log.d(TAG, "setTemplateType : $value")
                result = mCurrentDevice!!.setParameter(
                    IBioMiniDevice.Parameter(IBioMiniDevice.ParameterType.TEMPLATE_TYPE, value.toLong())
                )
            }
        }

        Log.d(TAG, "result : $result")
        if (!bInit) {
            if (result == 0) {
                setLogInTextView(paramName.substring(5) + " parameter was successfully set.")
            } else {
                setLogInTextView(
                    paramName.substring(5) + " parameter was not set due to "
                            + IBioMiniDevice.ErrorCode.fromInt(result)
                )
            }
        }

        return result
    }

    private fun clearSharedPreferenceData() {
        mDataStorage.clear(mContext)
    }

    private fun setTransferMode(value: Boolean, prefchanged: Boolean): Int {
        // Log.d(TAG, "setTransferMode : $_value prefchanged : $prefchanged")
        var result = 0
        if (mBioMiniFactory == null) return -1

        mTransferMode = if (value) {
            IBioMiniDevice.TransferMode.MODE2
        } else {
            IBioMiniDevice.TransferMode.MODE1
        }

        result = mBioMiniFactory!!.setTransferMode(mTransferMode)

        if (result != IBioMiniDevice.ErrorCode.OK.value()) {
            if (result == IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()) {
                Log.d(TAG, "setUseNativeUsbModePref(false)")
            }
            return IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()
        }

        if (prefchanged) recreate()

        return result
    }


    private fun verifyBackHostMode(context: Context) {
        if(!getBackHostModeFlag(context)) {
            showSimpleAlert(Constants.CONFIG_BACK_HOST_MODE)
        }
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
        connect = NetworkUtils().verifyAvailableNetwork(this@BiometriaUrovoActivity)
        if (!connect) showSimpleAlert(Constants.PRECISA_INTERNET_VALIDAR_BIOMETRIA)
    }

    private fun validarOnlineBiometria(body: CadastroOnlineBiometria) {
        runOnUiThread { setUiClickable(false) }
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
                val jsonString = g.toJson(body)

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
                    Thread.sleep(1000)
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

    @SuppressLint("SimpleDateFormat")
    private fun getCurrentTime(): String {
        Log.d(TAG, "START")
        var result = ""

        val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH_mm_ss")
        val time = Date()
        result = dateFormat.format(time)
        Log.d(TAG, "result : $result")

        return result
    }

    private fun encodeImageToBase64(imageBytes: ByteArray): String {
        return Base64.encodeToString(imageBytes, Base64.DEFAULT)
    }

    private fun replaceLineBreak(imgGen: String): String {
        return imgGen.replace("\n", "")
    }

    private fun stopScanBio() {
        if (mImageFP != null) {
            verificaBiometria()
        }

        runOnUiThread { setUiClickable() }
    }

    @SuppressLint("SetTextI18n")
    private fun verificaBiometria() {

        val fileBMP = MyBitmapFile(mImageWidth, mImageHeight, mImageFP!!)
        val imageEncoded = Base64.encodeToString(fileBMP.toBytes(), Base64.DEFAULT)

        validarOnlineBiometria(
            CadastroOnlineBiometria(
                mCodigoPessoaHap.toString(),
                replaceLineBreak(imageEncoded),
                mDedo.toString()
            )
        )

    }

    private fun getAlphaBitmap(mBitmap: Bitmap?, mColor: Int): Bitmap? {
        if (mBitmap == null) return null
        val mAlphaBitmap = createBitmap(mBitmap.width, mBitmap.height)
        val mBitmapWidth = mAlphaBitmap.width
        val mBitmapHeight = mAlphaBitmap.height

        for (i in 0 until mBitmapHeight) {
            for (j in 0 until mBitmapWidth) {
                val color = mBitmap[j, i]
                if (color != mColor) {
                    mAlphaBitmap[j, i] = color
                }
            }
        }

        return mAlphaBitmap
    }

    private fun changePng(img: Bitmap): Bitmap {
        val width = img.width
        val height = img.height
        val pixels = IntArray(width * height)

        img.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in 0 until height) {
            for (j in 0 until width) {
                val color = pixels[width * i + j]
                if (color != Color.TRANSPARENT) {
                    val r = Color.red(color)
                    val g = Color.green(color)
                    val b = Color.blue(color)
                    val al = Color.alpha(color)

                    pixels[width * i + j] = Color.argb(al, Color.red(Color.RED), 0, 0)
                }
            }
        }

        val result = createBitmap(width, height)
        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    private fun replaceBitmapColor(srcBitmap: Bitmap?, color: Int): Bitmap? {
        if (srcBitmap == null) return srcBitmap
        val result = srcBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val nWidth = result.width
        val nHeight = result.height
        for (y in 0 until nHeight) for (x in 0 until nWidth) {
            val nPixelColor = result[x, y]

            val r = Color.red(nPixelColor)
            val g = Color.green(nPixelColor)
            val b = Color.blue(nPixelColor)
            val a = Color.alpha(nPixelColor)

            if ((0 <= r && r < 180)
                && (0 <= g && g < 180)
                && (0 <= b && b < 180)
            ) {
                val newColor = Color.argb(
                    a,
                    Color.red(color) + (Math.random() * 10).toInt(),
                    Color.green(color),
                    Color.blue(color)
                )
                result[x, y] = newColor
            } else {
                result[x, y] = Color.TRANSPARENT
            }
        }
        return result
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
}
