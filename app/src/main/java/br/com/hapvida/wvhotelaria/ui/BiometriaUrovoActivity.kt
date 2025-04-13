package br.com.hapvida.wvhotelaria.ui

import SelectFileFormatActivity
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Message
import android.os.PowerManager
import android.os.PowerManager.WakeLock
import android.os.SystemClock
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import androidx.core.net.toUri
import br.com.hapvida.wvhotelaria.R
import br.com.hapvida.wvhotelaria.futronictech.MyBitmapFile
import br.com.hapvida.wvhotelaria.urovo.DataStorage
import br.com.hapvida.wvhotelaria.urovo.OtgUtils
import br.com.hapvida.wvhotelaria.utils.Constants
import br.com.hapvida.wvhotelaria.utils.NetworkUtils
import br.com.hapvida.wvhotelaria.utils.SharedPreference
import com.futronictech.Scanner
import com.suprema.BioMiniFactory
import com.suprema.CaptureResponder
import com.suprema.IBioMiniDevice
import com.suprema.IBioMiniDevice.CaptureOption
import com.suprema.IBioMiniDevice.FingerState
import com.suprema.IBioMiniDevice.FpQualityMode
import com.suprema.IBioMiniDevice.TemplateData
import com.suprema.IBioMiniDevice.TransferMode
import com.suprema.IUsbEventHandler.DeviceChangeEvent
import com.suprema.util.Logger
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.locks.Condition
import java.util.concurrent.locks.ReentrantLock

@Suppress("DEPRECATED_IDENTITY_EQUALS")
class BiometriaUrovoActivity : AppCompatActivity() {


    private lateinit var mContext: Context
    private lateinit var mDataStorage: DataStorage
    private lateinit var mPermissionIntent: PendingIntent


    private var mBioMiniFactory: BioMiniFactory? = null
    private var mCurrentDevice: IBioMiniDevice? = null
    private var mUsbManager: UsbManager? = null
    private var mUsbDevice: UsbDevice? = null

    private var mWakeLock: WakeLock? = null
    private val mCaptureOption = CaptureOption()
    private val mUsers: ArrayList<UserData> = ArrayList()
    private var mDetect_core = 0
    private var mTemplateQualityEx = 0
    private var mUserName = ""
    private var mEncyptKey: String? = ""

    private var mTemplateData: TemplateData? = null
    private val mCaptureImage: Bitmap? = null
    private var mTransferMode: TransferMode? = null
    private var mCaptureStartTime: Long = 0
    private var isAbortCapturing = false

    private var connect: Boolean = false
    private var sharedPreference: SharedPreference? = null
    private var url: String = ""

    private var mCodigoPessoaHap: Long = 0L
    private var mDedo: Int = 0
    private var mPerfilSelecionado: String? = null

    companion object {
        private val TAG = BiometriaUrovoActivity::class.java.simpleName

        private const val ACTION_USB_PERMISSION: String = "com.android.example.USB_PERMISSION"
        private const val REQUEST_WRITE_PERMISSION: Int = 786
        private const val FILE_SELECT_CODE: Int = 511

        private val mSyncObj = ReentrantLock() // TEMP
        private val mConditionSyncObj: Condition = mSyncObj.newCondition() // TEMP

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

        private var mIsRunning: Boolean = false
        private var mIsPrefRefreshed: Boolean = false
        private var mIsParamInitiated: Boolean = false
        private var bHwLfdSupport: Boolean = false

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

        // Menu Event
        private const val BASE_MENU_EVENT = 4000
        private const val FAST_MODE_MENU = BASE_MENU_EVENT + 1
        private const val CROP_MODE_MENU = BASE_MENU_EVENT + 2
        private const val SENSITIVITY_MENU = BASE_MENU_EVENT + 3
        private const val SECURITY_MENU = BASE_MENU_EVENT + 4
        private const val TIMEOUT_MENU = BASE_MENU_EVENT + 5
        private const val DEVICE_LFD_MENU = BASE_MENU_EVENT + 6
        private const val SW_LFD_MENU = BASE_MENU_EVENT + 7
        private const val Ext_Trigger_MENU = BASE_MENU_EVENT + 8
        private const val Auto_Sleep_MENU = BASE_MENU_EVENT + 9
        private const val Auto_Rotate_MENU = BASE_MENU_EVENT + 10
        private const val Detect_Core_MENU = BASE_MENU_EVENT + 11
        private const val Template_Quality_Ex_MENU = BASE_MENU_EVENT + 12
        private const val Firmware_Update_MENU = BASE_MENU_EVENT + 13

        // File Browser Event
        private const val BASE_FILE_BROWSER_EVENT = 5000
        private const val FIRMWARE_UPDATE_EVENT = BASE_FILE_BROWSER_EVENT + 1
        private const val LFD_FROM_IMAGE_FILE_EVENT = BASE_FILE_BROWSER_EVENT + 2

        // Device ID
        private const val BioMiniOC4 = 0x0406
        private const val BioMiniSlim = 0x0407
        private const val BioMiniSlim2 = 0x0408
        private const val BioMiniPlus2 = 0x0409
        private const val BioMiniSlimS = 0x0420
        private const val BioMiniSlim2S = 0x0421
        private const val BioMiniSlim3 = 0x0460
        private const val BioMiniSlim3HID = 0x0423
    }

    // The Handler that gets information back from the FPScan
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
                    // _rsApi.terminate();
                    removeDevice()
                }

                UPDATE_DEVICE_INFO -> {
                    Log.d(TAG, "UPDATE_DEVICE_INFO")
                }

                REQUEST_USB_PERMISSION -> {
                    Log.d(TAG, "REQUEST_USB_PERMISSION")
                    mPermissionIntent = PendingIntent.getBroadcast(mContext, 0, Intent(ACTION_USB_PERMISSION), 0)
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
                    addDeviceToUsbDeviceList()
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
                    showToast(msg.obj.toString())
                }

                SHOW_CAPTURE_IMAGE_DEVICE -> {
                    Log.d(TAG, "SHOW_CAPTURE_IMAGE_DEVICE")
                    var _captureImgDev = msg.obj as Bitmap?
                    _captureImgDev = replaceBitmapColor(_captureImgDev, Color.argb(0, 233, 10, 10))
                    _captureImgDev = getAlphaBitmap(_captureImgDev, Color.BLACK)
                    mFingerImage?.setImageBitmap(_captureImgDev) // mImageView.setImageBitmap(_captureImgDev)
                }
            }
        }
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

    private fun addDeviceToUsbDeviceList() {
        Log.d(TAG, "start!")
        if (mUsbManager == null) {
            Log.d(TAG, "mUsbManager is null")
            return
        }
        if (mUsbDevice != null) {
            Log.d(TAG, "usbdevice is not null!")
            return
        }

        val deviceList = mUsbManager!!.deviceList
        val deviceIter: Iterator<UsbDevice> = deviceList.values.iterator()
        while (deviceIter.hasNext()) {
            val _device = deviceIter.next()
            if (_device.vendorId == 0x16d1) {
                Log.d(TAG, "found suprema usb device")
                mUsbDevice = _device
                if (mUsbManager!!.hasPermission(mUsbDevice) == false) {
                    Log.d(TAG, "This device need to Usb Permission!")
                    mHandler.sendEmptyMessage(REQUEST_USB_PERMISSION)
                } else {
                    Log.d(TAG,"This device alread have USB permission! please activate this device.")
                    // _rsApi.deviceAttached(mUsbDevice)
                    mHandler.sendEmptyMessage(ACTIVATE_USB_DEVICE)
                }
            } else {
                Log.d(TAG,"This device is not suprema device!  : " + _device.vendorId)
            }
        }
    }

    private fun setEnableMenuForDevice() {
        Log.d(TAG, "START!")
        setInitPreference()
    }

    private fun setInitPreference() {
        //HW LFD
        val _device: UsbDevice? = mUsbDevice
        if (_device == null) {
            Logger.e("No Usb Device. Return.")
            return
        }

        val _bioMiniDevice: IBioMiniDevice? = mCurrentDevice
        if (_bioMiniDevice == null) {
            Logger.e("No BioMini Device. Return.")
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
        clearDeviceInfoView()
        cleareViewForCapture()
        clearSharedPreferenceData()
    }

    inner class UserData(var name: String, data: ByteArray, len: Int) {
        var template: ByteArray = data.copyOf(len)
    }

    fun getContext(): Context { return mContext }

    private fun initDataStorage() {
        Logger.d("START!")
        mDataStorage = DataStorage()
        mDataStorage.init(mContext)
    }

    @SuppressLint("SetTextI18n")
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_biometria)

        mContext = this@BiometriaUrovoActivity
        sharedPreference = SharedPreference(mContext)

        mUsbHostMode = true // TEMP

        OtgUtils.setPOGOPINEnable(true)
        initDataStorage()

        mButtonScan = findViewById<View>(R.id.btnScan) as Button
        mButtonCancel = findViewById<View>(R.id.btnCancel) as Button
        mMessage = findViewById<View>(R.id.tvMessage) as TextView
        mPerfil = findViewById<View>(R.id.tvPerfil) as TextView
        mNomeBio = findViewById<View>(R.id.tvNomeBio) as TextView
        mScannerInfo = findViewById<View>(R.id.tvScannerInfo) as TextView
        mFingerImage = findViewById<View>(R.id.imageFinger) as ImageView
        mFingerImageValidate = findViewById<View>(R.id.imgFingerValidate) as ImageView

        // usbHostCtx = UsbDeviceDataExchangeImpl(this@BiometriaUrovoActivity, mHandler) // DELETE
        SyncDir = getExternalFilesDir(null) // TEMP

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
        verifyFingerBioValidate(mDedo)

        if (mCodigoPessoaHap <= 0 || mNomeBio!!.text == null || mDedo < -1
            || mDedo > 10 || mPerfil == null) {
            OtgUtils.setPOGOPINEnable(false)
            super.onBackPressed()
        }

        if (mCurrentDevice == null) {
            setLogInTextView(mContext.resources.getString(R.string.error_device_not_conneted))
            // return
        }

        val err_other_capture_running = mContext.resources.getString(R.string.error_other_capture_runnging)

        mButtonScan!!.setOnClickListener {
            // mButtonScan!!.isEnabled = false
            // mButtonCancel!!.isEnabled = false
            if (mCurrentDevice!!.isCapturing) {
                setLogInTextView(err_other_capture_running)
                setUiClickable(false)
                // return@setOnClickListener
            }

            Log.d(TAG, "bt_capturesingle clicked!")
            doSinlgeCapture()
        }

        mButtonCancel!!.setOnClickListener {
            val intent = Intent()
            setResult(Activity.RESULT_CANCELED, intent)
            finish()
        }

        // startScanBio()

        initUsbListener()
        addDeviceToUsbDeviceList() // COMMENT
    }

    override fun onPostResume() {
        super.onPostResume()
        Log.d(TAG, "onPostResume()")
        if (!mWakeLock!!.isHeld) mWakeLock!!.acquire()
    }

    override fun onResume() {
        super.onResume();
        Log.d(TAG,"onResume()")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause()")
        if (mWakeLock!!.isHeld) mWakeLock!!.release()
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop()")
        if (mWakeLock!!.isHeld) mWakeLock!!.release()
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy()")

        // OtgUtils.setPOGOPINEnable(false);

        var result = 0
        if (mCurrentDevice != null) {
            if (mCurrentDevice!!.isCapturing) {
                doAbortCapture()
                while (mCurrentDevice!!.isCapturing) {
                    SystemClock.sleep(10)
                }
            }
        }
        if (mBioMiniFactory != null) {
            if (mUsbDevice != null) result = mBioMiniFactory!!.removeDevice(mUsbDevice)

            if (result == IBioMiniDevice.ErrorCode.OK.value() || result == IBioMiniDevice.ErrorCode.ERR_NO_DEVICE.value()) {
                mBioMiniFactory!!.close()
                mContext.unregisterReceiver(mUsbReceiver)
                mUsbDevice = null
                mCurrentDevice = null
            }
        }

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

    private fun setUiClickable(isClickable: Boolean) {
        Log.d(TAG, "isClickable = $isClickable")
        // Code: mCaptureSingleButton.setClickable(isClickable);
    }

    @Synchronized
    fun setLogInTextView(msg: String) {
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

    private fun checkCurrentSystemTheme() {
        val currentNightMode = mContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        when (currentNightMode) {
            Configuration.UI_MODE_NIGHT_NO -> {
                // Night mode is not active, we're using the light theme
                Log.d(TAG, "current theme is UI_MODE_NIGHT_NO")
                // mCurrentNightMode = false
            }

            Configuration.UI_MODE_NIGHT_YES -> {
                // Night mode is active, we're using dark theme
                Log.d(TAG, "current theme is UI_MODE_NIGHT_YES")
                // mCurrentNightMode = true
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun initUsbListener() {
        Log.e(TAG, "initUsbListener() ")
        val pi = PendingIntent.getBroadcast(mContext, 0, Intent(ACTION_USB_PERMISSION), 0)
        mContext.registerReceiver(mUsbReceiver, IntentFilter(ACTION_USB_PERMISSION))
        val attachfilter = IntentFilter(UsbManager.ACTION_USB_DEVICE_ATTACHED)
        mContext.registerReceiver(mUsbReceiver, attachfilter)
        val detachfilter = IntentFilter(UsbManager.ACTION_USB_DEVICE_DETACHED)
        mContext.registerReceiver(mUsbReceiver, detachfilter)
    }

    private var ACTION_USB_STRING = ""

    private val mUsbReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            when (action) {
                ACTION_USB_PERMISSION -> if (ACTION_USB_STRING != action) {
                    ACTION_USB_STRING = action
                    Log.e(TAG, "mUsbReceiver——ACTION_USB_PERMISSION!")
                    val hasUsbPermission =
                        intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    if (hasUsbPermission && mUsbDevice != null) {
                        Log.d(TAG, mUsbDevice!!.deviceName + " is acquire the usb permission. activate this device.")
                        mHandler.sendEmptyMessage(ACTIVATE_USB_DEVICE)
                    } else {
                        Log.d(TAG, "USB permission is not granted!")
                    }
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    Log.e(TAG, "mUsbReceiver——ACTION_USB_DEVICE_ATTACHED!")
                    if (ACTION_USB_STRING != action) {
                        ACTION_USB_STRING = action
                        addDeviceToUsbDeviceList()
                    }
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Log.d(TAG, "mUsbReceiver——ACTION_USB_DEVICE_DETACHED")
                    if (ACTION_USB_STRING != action) {
                        ACTION_USB_STRING = action
                        // setLogInTextView(resources.getString(R.string.usb_detached))
                        // mViewPager.setCurrentItem(0)
                        removeDevice()
                    }
                }

                else -> {
                    // code
                }
            }
        }
    }

    private var mCaptureCallBack: CaptureResponder = object : CaptureResponder() {

        override fun onCapture(context: Any, fingerState: FingerState) {
            super.onCapture(context, fingerState)
        }

        override fun onCaptureEx(
            context: Any,
            option: CaptureOption,
            capturedImage: Bitmap,
            capturedTemplate: TemplateData,
            fingerState: FingerState,
        ): Boolean {
            Log.d(TAG, "onCaptureEx()  : " + mCaptureOption.captureFuntion.toString())

            if (capturedTemplate != null) {
                Log.d(TAG,"onCaptureEx()  TemplateData is not null!")
                mTemplateData = capturedTemplate
            }

            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.ENROLLMENT && mTemplateData != null) {
                Log.d(TAG,"onCaptureEx()  register user template data.")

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
                        Log.d(TAG,"onCaptureEx()  Match found : $matchedName")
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
                    Log.d(TAG, "onCaptureEx()   <<ERROR>> Template is not extracted...")

                     setLogInTextView(resources.getString(R.string.verify_fail))
                }
            }

            // if((option.captureFuntion != IBioMiniDevice.CaptureFuntion.START_CAPTURING && option.captureFuntion != IBioMiniDevice.CaptureFuntion.NONE))

            if (capturedTemplate != null) {
                Log.d(TAG,"onCaptureEx()  check additional capture result.")
                if (mCurrentDevice != null && mCurrentDevice!!.lfdLevel > 0) {
                    setLogInTextView("onCaptureEx()  LFD SCORE : " + mCurrentDevice!!.lfdScoreFromCapture)
                }
                if (mDetect_core == 1) {
                    val _coord = mCurrentDevice!!.coreCoordinate
                    setLogInTextView("onCaptureEx()  Core Coordinate X : " + _coord[0] + " Y : " + _coord[1])
                }
                if (mTemplateQualityEx == 1) {
                    val _templateQualityExValue = mCurrentDevice!!.templateQualityExValue
                    setLogInTextView("onCaptureEx()  template Quality : $_templateQualityExValue")
                }
            }

            // FPQuality Example
            if (mCurrentDevice != null) {
                val imageData = mCurrentDevice!!.captureImageAsRAW_8
                if (imageData != null) {
                    val mode = FpQualityMode.NQS_MODE_DEFAULT
                    val _fpquality = mCurrentDevice!!.getFPQuality(
                        imageData,
                        mCurrentDevice!!.imageWidth,
                        mCurrentDevice!!.imageHeight,
                        mode.value()
                    )

                    Log.d(TAG,"onCaptureEx()   _fpquality : $_fpquality")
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

            if (option.captureFuntion == IBioMiniDevice.CaptureFuntion.CAPTURE_SINGLE || option.captureFuntion == IBioMiniDevice.CaptureFuntion.ENROLLMENT || option.captureFuntion == IBioMiniDevice.CaptureFuntion.VERIFY) {
                Log.d(TAG,"onCaptureEx()  set ui event is available.")

                // mViewPager.setUserInputEnabled(true)
                // setUiClickable(true)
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

            // mViewPager.setUserInputEnabled(true)
            // setUiClickable(true)
        }
    }

    private fun createBioMiniDevice() {
        Log.d(TAG, "createBioMiniDevice() ")
        if (mUsbDevice == null) {
            setLogInTextView(resources.getString(R.string.error_device_not_conneted))
            return
        }

        if (mBioMiniFactory != null) {
            mBioMiniFactory!!.close()
        }

        Log.d(TAG,"createBioMiniDevice()   new BioMiniFactory( )")
        mBioMiniFactory = object : BioMiniFactory(mContext, mUsbManager) {
            // for android sample
            override fun onDeviceChange(event: DeviceChangeEvent, dev: Any) {
                Log.d(TAG,"onDeviceChange : $event")
                handleDevChange(event, dev)
            }
        }

        Log.d(TAG, "createBioMiniDevice()   new BioMiniFactory( ) : $mBioMiniFactory")

        // val _transferMode: Boolean = mSettingFragment.mDataStorage.getUseNativeUsbModeParam() // DELETE
        // Log.d(TAG, "_transferMode : $_transferMode")
        // setTransferMode(_transferMode, false)

        val _result = (mBioMiniFactory as BioMiniFactory).addDevice(mUsbDevice)

        if (_result) {
            mCurrentDevice = (mBioMiniFactory as BioMiniFactory).getDevice(0)
            if (mCurrentDevice != null) {
                setLogInTextView(resources.getString(R.string.device_attached))
                Log.d(TAG, "mCurrentDevice attached : $mCurrentDevice")
                // mViewPager.setCurrentItem(0) // DELETE
                runOnUiThread {
                    if (mCurrentDevice != null /*&& mCurrentDevice.getDeviceInfo() != null*/) {
                        // mDeviceTextView.setText(mCurrentDevice!!.deviceInfo.deviceName)
                        // mToolbar.setTitle(mCurrentDevice!!.deviceInfo.deviceName)
                        // mSerialNumTextView.setText(mCurrentDevice!!.deviceInfo.deviceSN)
                        // mFwVersionTextView.setText(mCurrentDevice!!.deviceInfo.versionFW)
                        // mSdkInfoTextView.setText(mBioMiniFactory.getSdkVersionInfo())
                        if (mCurrentDevice!!.deviceInfo.scannerType.deviceClass == IBioMiniDevice.ScannerClass.HID_DEVICE) {
                            // mFwVersionTextView.setVisibility(View.VISIBLE)
                            // mFwVersionTextViewMenu.setVisibility(View.VISIBLE)
                            // mFwVersionTextView.setText(mCurrentDevice!!.deviceInfo.versionFW)
                        } else {
                            // mFwVersionTextView.setVisibility(View.GONE)
                            // mFwVersionTextViewMenu.setVisibility(View.GONE)
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            requestWritePermission()
                        }

                        setEnableMenuForDevice()
                        getDefaultParameterFromDevice()
                        cleareImageView()
                        // cleareLogView() // DELETE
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

    private fun handleDevChange(event: DeviceChangeEvent, dev: Any) {
        Log.d(TAG, "START!")
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private fun requestWritePermission() {
        Log.d(TAG, "Start!")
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
                Log.d(TAG,"ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
                intent.setAction(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.setData("package:$packageName".toUri())
                startActivity(intent)
            }
        }
    }

    fun resetSettingMenu() {
        // mToolbar.setTitle("SUPREMA ID")
        if (mCurrentDevice == null) {
            // Code... mCaptureSingleButton.setEnabled(false);
        }
    }

    private fun clearDeviceInfoView() {
        // Code... mDeviceTextView.setText("")
    }

    private fun cleareLogView() {
        // if (mLogView != null) mLogView.setText(null)
    }

    private fun cleareImageView() {
        // if (mImageView != null) mImageView.setImageBitmap(null)
    }

    private fun cleareViewForCapture() {
        cleareImageView()
        cleareLogView()
    }

    // TODO
    private fun doSinlgeCapture() {
        Log.d(TAG, "START!")
        mCaptureStartTime = System.currentTimeMillis()
        mTemplateData = null
        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.CAPTURE_SINGLE
        mCaptureOption.extractParam.captureTemplate = true
        cleareViewForCapture()
        // mViewPager.setUserInputEnabled(false) // DELETE
        setLogInTextView(resources.getString(R.string.toast_viewpager_capturing))
        if (mCurrentDevice != null) {
            val result = mCurrentDevice!!.captureSingle(
                mCaptureOption,
                mCaptureCallBack,
                true
            )
        }
    }

    private fun doCapturePreview() {
        var result = 0
        mTemplateData = null
        mCaptureOption.extractParam.captureTemplate = false
        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.START_CAPTURING
        cleareViewForCapture()
        // mViewPager.setUserInputEnabled(false) // DELETE
        setLogInTextView(resources.getString(R.string.toast_viewpager_capturing))
        if (mCurrentDevice != null) {
            result = mCurrentDevice!!.startCapturing(
                mCaptureOption,
                mCaptureCallBack
            )
            if (result == IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()) {
                setLogInTextView("This device is not support preview!")
            }
        }
    }

    private fun doAutoCapture() {
        Log.d(TAG, "buttonCaptureAuto clicked")
        mTemplateData = null
        mCaptureOption.extractParam.captureTemplate = true
        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.CAPTURE_AUTO
        cleareViewForCapture()
        // mViewPager.setUserInputEnabled(false) // DELETE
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
                if (mCurrentDevice!!.isCapturing == false) {
                    setLogInTextView("Capture Function is already aborted.")
                    mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.NONE
                    // DELETE mViewPager.setUserInputEnabled(true)
                    // DELETE setUiClickable(true)
                    isAbortCapturing = false
                    return@Runnable
                }
                val result = mCurrentDevice!!.abortCapturing()
                val nRetryCount = 0
                /*
                while (mCurrentDevice != null && mCurrentDevice.isCapturing()) {
                    SystemClock.sleep(10);
                    nRetryCount++;
                }
                */
                Log.d(TAG, "run: abortCapturing : $result")
                if (result == 0) {
                    if (mCaptureOption.captureFuntion != IBioMiniDevice.CaptureFuntion.NONE) setLogInTextView(
                        mCaptureOption.captureFuntion.name + " is aborted."
                    )

                    mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.NONE
                    // DELETE mViewPager.setUserInputEnabled(true)
                    // DELETE setUiClickable(true)
                    isAbortCapturing = false
                } else {
                    /*
                    if(mCurrentDevice.isCapturing() == false && IBioMiniDevice.ErrorCode.CTRL_ERR_CAPTURE_IS_NOT_RUNNING.value() == result)
                    {
                        setLogInTextView("Capture Function is already aborted.");
                        mCaptureOption.captureFuntion = IBioMiniDevice.CaptureFuntion.NONE;
                        mViewPager.setUserInputEnabled(true);
                        isAbortCapturing = false;
                    }
                    else
                    */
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

            val imageEncoded: String = encodeImageToBase64(bmp)
            val removerQuebradeLinha: String = replaceQuebradeLinha(imageEncoded)

            if (bmp == null) {
                Log.d(TAG, "<<ERROR>> Cannot get BMP buffer")
                setLogInTextView(resources.getString(R.string.export_bmp_fail))
                return
            }
            try {
                val strCurrentTime: String = getCurrentTime()
                val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString() + "/" + strCurrentTime + "_capturedImage.bmp")
                val fos = FileOutputStream(file)
                fos.write(bmp)
                Log.d(TAG, "buttonExportBmp : " + file.length() + "  bmp.length : " + bmp.size)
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

            val imageEncoded: String = encodeImageToBase64(wsq)
            val removerQuebradeLinha: String = replaceQuebradeLinha(imageEncoded)

            if (wsq == null) {
                Log.d(TAG, "<<ERROR>> Cannot get WSQ buffer")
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
        Log.d(TAG, "START!")
        if (mCurrentDevice != null) {
            val _dataStorage: DataStorage = mDataStorage
            var hw_lfd_level = 0
            var sw_lfd_level = 0
            var result = -1

            if (_dataStorage.containKey(mContext, _dataStorage.securityKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    val security_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.SECURITY_LEVEL).value.toInt()
                    _dataStorage.securityParam = security_level
                    result = setParameterToDevice(
                        _dataStorage.securityKey,
                        _dataStorage.securityParam,
                        true
                    )
                } else {
                    result = setParameterToDevice(
                        _dataStorage.securityKey,
                        DataStorage.DEFAULT_SECURITY_VALUE,
                        true
                    )
                }
                if (result != 0) {
                    Log.d(TAG, "setSensitivityPref(false)")
                }
            } else {
                setParameterToDevice(
                    _dataStorage.securityKey,
                    _dataStorage.securityParam,
                    true
                )
            }

            if (_dataStorage.containKey(mContext, _dataStorage.securityKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    val sensitivity_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.SENSITIVITY).value.toInt()
                    _dataStorage.sensitivityPram = sensitivity_level
                    setParameterToDevice(
                        _dataStorage.sensitivityKey,
                        _dataStorage.sensitivityPram,
                        true
                    )
                } else {
                    setParameterToDevice(
                        _dataStorage.sensitivityKey,
                        DataStorage.DEFAULT_SENSITIVITY_VALUE,
                        true
                    )
                }
                if (result != 0) {
                    Log.d(TAG, "setSecurityPref(false)")
                }
            } else {
                setParameterToDevice(
                    _dataStorage.sensitivityKey,
                    _dataStorage.sensitivityPram,
                    true
                )
            }

            if (_dataStorage.containKey(mContext, _dataStorage.timeoutKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    val timeout = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.TIMEOUT).value.toInt()
                    _dataStorage.timeoutParam = timeout / 1000
                    setParameterToDevice(
                        _dataStorage.timeoutKey,
                        _dataStorage.timeoutParam,
                        true
                    )
                } else setParameterToDevice(
                    _dataStorage.timeoutKey,
                    DataStorage.DEFAULT_TIMEOUT_VALUE,
                    true
                )

                if (result != 0) {
                    Log.d(TAG, "setTimeOutPref(false)")
                }
            } else {
                setParameterToDevice(
                    _dataStorage.timeoutKey,
                    _dataStorage.timeoutParam,
                    true
                )
            }

            if (_dataStorage.containKey(mContext, _dataStorage.lfdWithDeviceKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    hw_lfd_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.DETECT_FAKE_HW).value.toInt()
                    _dataStorage.lfdWithDeviceParam = hw_lfd_level
                    setParameterToDevice(
                        _dataStorage.lfdWithDeviceKey,
                        _dataStorage.lfdWithDeviceParam,
                        true
                    )
                } else result = setParameterToDevice(
                    _dataStorage.lfdWithDeviceKey,
                    DataStorage.DEFAULT_LFD_WITH_DEVICE_VALUE,
                    true
                )

                if (result != 0) {
                    Log.d(TAG, "setHwLfdPref(false)")
                }
            } else {
                setParameterToDevice(
                    _dataStorage.lfdWithDeviceKey,
                    _dataStorage.lfdWithDeviceParam,
                    true
                )
            }

            if (_dataStorage.containKey(mContext, _dataStorage.lfdWithSdkKey) === false) {
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    sw_lfd_level = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.DETECT_FAKE_SW).value.toInt()
                    _dataStorage.lfdWithSdkParam = sw_lfd_level
                    setParameterToDevice(
                        _dataStorage.lfdWithSdkKey,
                        _dataStorage.lfdWithSdkParam,
                        true
                    )
                } else {
                    result = setParameterToDevice(
                        _dataStorage.lfdWithSdkKey,
                        DataStorage.DEFAULT_LFD_WITH_SDK_VALUE,
                        true
                    )
                }

                if (result != 0) {
                    Log.d(TAG, "setSwLfdPref(false)")
                }
            } else {
                setParameterToDevice(
                    _dataStorage.lfdWithSdkKey,
                    _dataStorage.lfdWithSdkParam,
                    true
                )
            }
            if (_dataStorage.containKey(mContext, _dataStorage.fastModeKey) === false) {
                val fast_mode = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.FAST_MODE).value == 1L
                _dataStorage.setFastModeParam(fast_mode)
            } else {
                val fast_mode: Boolean = _dataStorage.fastModeParam
                setParameterToDevice(
                    _dataStorage.fastModeKey,
                    if (fast_mode) 1 else 0,
                    true
                )
            }

            if (_dataStorage.containKey(mContext, _dataStorage.cropModeKey) === false) {
                Log.d(TAG, "this key is not used.")
                var crop_mode = false
                crop_mode = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.SCANNING_MODE).value == 1L
                result = setParameterToDevice(
                    _dataStorage.cropModeKey,
                    if (crop_mode) 1 else 0,
                    true
                )
                if (result != 0) {
                    Log.d(TAG, "setCropModePref(false)")
                } else {
                    _dataStorage.setCropModeParam(crop_mode)
                }
                Log.d(TAG,"crop_mode: $crop_mode")
            } else {
                Log.d(TAG, "this key is used.")
                val crop_mode: Boolean = _dataStorage.cropModeParam
                setParameterToDevice(
                    _dataStorage.cropModeKey,
                    if (crop_mode) 1 else 0,
                    true
                )
            }

            if (_dataStorage.containKey(mContext, _dataStorage.extTriggerKey) === false) {
                var ext_trigger = false
                if (mUsbDevice!!.productId == BioMiniSlim2S) {
                    ext_trigger = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.EXT_TRIGGER).value == 1L
                    _dataStorage.extTriggerParam = ext_trigger
                    setParameterToDevice(
                        _dataStorage.extTriggerKey,
                        if (ext_trigger) 1 else 0,
                        true
                    )
                } else {
                    setParameterToDevice(
                        _dataStorage.extTriggerKey,
                        if (DataStorage.DEFAULT_EXT_TRIGGER_VALUE) 1 else 0,
                        true
                    )
                }
            } else {
                setParameterToDevice(
                    _dataStorage.extTriggerKey,
                    if (_dataStorage.extTriggerParam) 1 else 0,
                    true
                )
            }

            val auto_sleep = mCurrentDevice!!.getParameter(IBioMiniDevice.ParameterType.ENABLE_AUTOSLEEP).value == 1L
            _dataStorage.setAutoSleepParam(auto_sleep)
            result = setParameterToDevice(
                _dataStorage.autoSleepKey,
                if (_dataStorage.autoSleepParam) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setAutoSleepPref(false)")
            }

            val image_flip_180d: Boolean = _dataStorage.imageFlip180dParam
            result = setParameterToDevice(
                _dataStorage.imageFlip180dKey,
                if (image_flip_180d) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setImageFlip180dPref(false)")
            }

            val omnidir_verify: Boolean = _dataStorage.omniDirVerifyParam
            result = setParameterToDevice(
                _dataStorage.omniDirVerifyKey,
                if (omnidir_verify) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setOmniDirVerifyPref(false)")
            }

            val detect_core: Boolean = _dataStorage.detectCoreParam
            result = setParameterToDevice(
                _dataStorage.detectCoreKey,
                if (detect_core) 1 else 0,
                true
            )
            if (result != 0) {
                Log.d(TAG, "setDetectCorePref(false)")
            }

            val template_qualityEx: Boolean = _dataStorage.templateQualityExParam
            result = setParameterToDevice(
                _dataStorage.templateQualityExKey,
                if (template_qualityEx) 1 else 0,
                true
            )

            if (result != 0) {
                Log.d(TAG, "setTemplateQualityExPref(false)")
            }

            setTransferMode(_dataStorage.useNativeUsbModeParam, false)
        }
        mIsParamInitiated = true
        // mSettingFragment.mHandler.sendEmptyMessage(mSettingFragment.EVENT_SCREEN_UPDATE)
    }

    private fun setParameterToDevice(paramName: String, value: Int, bInit: Boolean): Int {
        var result = -1
        Log.d(TAG, "paramName : $paramName value : $value")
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

    private fun setTransferMode(_value: Boolean, _prefchanged: Boolean): Int {
        Log.d(TAG, "setTransferMode : $_value _prefchanged : $_prefchanged")
        var result = 0

        mTransferMode = if (_value) {
            TransferMode.MODE2
        } else {
            TransferMode.MODE1
        }

        result = mBioMiniFactory!!.setTransferMode(mTransferMode)

        if (result != IBioMiniDevice.ErrorCode.OK.value()) {
            if (result == IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()) {
                Log.d(TAG, "setUseNativeUsbModePref(false)")
            }
            return IBioMiniDevice.ErrorCode.ERR_NOT_SUPPORTED.value()
        }

        if (_prefchanged) recreate()

        return result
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
        if (!connect) showSimpleAlert(Constants.PRECISA_INTERNET_VALIDAR_BIO_FACIAL)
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
    }
    */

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

    private fun replaceQuebradeLinha(imgGerada: String): String {
        return imgGerada.replace("\n", "")
    }

    @SuppressLint("SetTextI18n")
    private fun verificaBiometria() {

        val fileBMP = MyBitmapFile(mImageWidth, mImageHeight, mImageFP!!)
        val imageEncoded = Base64.encodeToString(fileBMP.toBytes(), Base64.DEFAULT)

        /*
        validarOnlineBiometria(
            CadastroOnlineBiometria(
                mCodigoPessoaHap.toString(),
                replaceQuebradeLinha(imageEncoded),
                mDedo.toString()
            )
        )
        */
    }

    @SuppressLint("SetTextI18n")
    private fun SaveImageByFileFormat(fileFormat: String, fileName: String) {
        if (fileFormat.compareTo("WSQ") == 0) {
            val devScan = Scanner()

            val bRet: Boolean = if (mUsbHostMode) {
//                devScan.OpenDeviceOnInterfaceUsbHost(usbHostCtx)
                true // TEMP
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

        showToast("onActivityResult")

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
        Toast.makeText(mContext, msg, Toast.LENGTH_SHORT).show();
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
