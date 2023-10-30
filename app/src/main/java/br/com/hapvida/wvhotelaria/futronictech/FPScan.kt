package br.com.hapvida.wvhotelaria.futronictech

import android.os.Handler
import android.os.SystemClock
import android.util.Log
import br.com.hapvida.wvhotelaria.ui.BiometriaActivity
import com.futronictech.Scanner
import com.futronictech.UsbDeviceDataExchangeImpl
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.withLock

class FPScan(context: UsbDeviceDataExchangeImpl?, dirSync: File, private val mHandler: Handler) {
    private var mScanThread: ScanThread? = null
    private var ctx: UsbDeviceDataExchangeImpl? = null
    private val mDirSync: File

    init {
        ctx = context
        mDirSync = dirSync
    }

    @Synchronized
    fun start() {
        if (mScanThread == null) {
            mScanThread = ScanThread()
            mScanThread!!.start()
        }
    }

    @Synchronized
    fun stop() {
        if (mScanThread != null) {
            mScanThread!!.cancel()
            mScanThread = null
        }
    }

    private inner class ScanThread : Thread() {
        private var bGetInfo: Boolean = false
        private var devScan: Scanner? = null
        private var strInfo: String? = null
        private var mask: Int = 0
        private var flag: Int = 0
        private var errCode: Int = 0
        private var bRet: Boolean = false
        private var nNfiq: Int = 0

        override fun run() {
            while (!BiometriaActivity.mStop) {
                if (!bGetInfo) {
                    Log.i("FUTRONIC", "Run fp scan")
                    val bRet: Boolean = if (BiometriaActivity.mUsbHostMode) devScan!!.OpenDeviceOnInterfaceUsbHost(ctx) else devScan!!.OpenDevice()
                    if (!bRet) {
                        // Toast.makeText(this, strInfo, Toast.LENGTH_LONG).show();
                        if (BiometriaActivity.mUsbHostMode) ctx!!.CloseDevice()
                        mHandler.obtainMessage(
                            BiometriaActivity.MESSAGE_SHOW_MSG,
                            -1,
                            -1,
                            devScan!!.GetErrorMessage()
                        ).sendToTarget()

                        mHandler.obtainMessage(BiometriaActivity.MESSAGE_ERROR).sendToTarget()
                        return
                    }
                    if (!devScan!!.GetImageSize()) {
                        mHandler.obtainMessage(
                            BiometriaActivity.MESSAGE_SHOW_MSG,
                            -1,
                            -1,
                            devScan!!.GetErrorMessage()
                        ).sendToTarget()

                        if (BiometriaActivity.mUsbHostMode) devScan!!.CloseDeviceUsbHost() else devScan!!.CloseDevice()
                        mHandler.obtainMessage(BiometriaActivity.MESSAGE_ERROR).sendToTarget()
                        return
                    }

                    BiometriaActivity.InitFingerPictureParameters(
                        devScan!!.GetImageWidth(),
                        devScan!!.GetImaegHeight()
                    )

                    strInfo = "Leitor FS80H conectado" // devScan!!.GetVersionInfo()
                    mHandler.obtainMessage(
                        BiometriaActivity.MESSAGE_SHOW_SCANNER_INFO,
                        -1,
                        -1,
                        strInfo
                    ).sendToTarget()
                    bGetInfo = true
                }

                //set options
                flag = 0
                mask = devScan!!.FTR_OPTIONS_DETECT_FAKE_FINGER or devScan!!.FTR_OPTIONS_INVERT_IMAGE
                if (BiometriaActivity.mLFD) flag = flag or devScan!!.FTR_OPTIONS_DETECT_FAKE_FINGER
                if (BiometriaActivity.mInvertImage) flag = flag or devScan!!.FTR_OPTIONS_INVERT_IMAGE
                if (!devScan!!.SetOptions(mask, flag)) mHandler.obtainMessage(
                    BiometriaActivity.MESSAGE_SHOW_MSG,
                    -1,
                    -1,
                    devScan!!.GetErrorMessage()
                ).sendToTarget()

                // get frame / image2
                val lT1 = SystemClock.uptimeMillis()
                bRet =
                    if (BiometriaActivity.mFrame) devScan!!.GetFrame(
                        BiometriaActivity.mImageFP
                    ) else devScan!!.GetImage2(4, BiometriaActivity.mImageFP)
                if (!bRet) {
                    mHandler.obtainMessage(
                        BiometriaActivity.MESSAGE_SHOW_MSG,
                        -1,
                        -1,
                        devScan!!.GetErrorMessage()
                    ).sendToTarget()

                    errCode = devScan!!.GetErrorCode()
                    if (errCode != devScan!!.FTR_ERROR_EMPTY_FRAME && errCode != devScan!!.FTR_ERROR_MOVABLE_FINGER && errCode != devScan!!.FTR_ERROR_NO_FRAME) {
                        if (BiometriaActivity.mUsbHostMode) devScan?.CloseDeviceUsbHost() else devScan!!.CloseDevice()
                        mHandler.obtainMessage(BiometriaActivity.MESSAGE_ERROR)
                            .sendToTarget()
                        return
                    }
                } else {
                    if (BiometriaActivity.mNFIQ) {
                        if (devScan!!.GetNfiqFromImage(
                                BiometriaActivity.mImageFP,
                                BiometriaActivity.mImageWidth,
                                BiometriaActivity.mImageHeight
                            )
                        ) nNfiq = devScan!!.GetNIFQValue()
                    }

                    strInfo = if (BiometriaActivity.mFrame) String.format(
                        "OK. GetFrame time is %d(ms)",
                        SystemClock.uptimeMillis() - lT1
                    ) else String.format(
                        "OK. GetImage2 time is %d(ms)",
                        SystemClock.uptimeMillis() - lT1
                    )

                    if (BiometriaActivity.mNFIQ) {
                        strInfo += String.format("NFIQ=%d", nNfiq)
                    }

                    mHandler.obtainMessage(
                        BiometriaActivity.MESSAGE_SHOW_MSG,
                        -1,
                        -1,
                        strInfo
                    ).sendToTarget()
                }

                BiometriaActivity.mSyncObj.withLock {
                    mHandler.obtainMessage(BiometriaActivity.MESSAGE_SHOW_IMAGE).sendToTarget()
                    try {
                        BiometriaActivity.mConditionSyncObj.await(2000, TimeUnit.MILLISECONDS)
                    } catch (e: InterruptedException) {
                        e.printStackTrace()
                    }
                }

            }

            // close device
            if (BiometriaActivity.mUsbHostMode) {
                devScan!!.CloseDeviceUsbHost()
            } else {
                devScan!!.CloseDevice()
            }
        }

        fun cancel() {
            BiometriaActivity.mStop = true
            try {
                BiometriaActivity.mSyncObj.withLock {
                    BiometriaActivity.mConditionSyncObj.signalAll()
                }

                this.join()
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }

        init {
            bGetInfo = false
            devScan = Scanner()
            // set the GlobalSyncDir to 'getExternalFilesDir'
            // *** Returns the absolute path to the directory on the primary shared/external storage device where the application can place persistent files it owns. *** //
			if(!devScan!!.SetGlobalSyncDir(mDirSync.toString())) {
				mHandler.obtainMessage(BiometriaActivity.MESSAGE_SHOW_MSG, -1, -1, devScan!!.GetErrorMessage()).sendToTarget()
				mHandler.obtainMessage(BiometriaActivity.MESSAGE_ERROR).sendToTarget()
				devScan = null
            }

            /**
             * // By default, a directory of "/mnt/sdcard/Android/" is necessary for libftrScanAPI.so to work properly
             * // in case you want to change it, you can set it by calling the below function
             * String SyncDir =  "/mnt/sdcard/test/";  // YOUR DIRECTORY
             * if( !devScan.SetGlobalSyncDir(SyncDir) )
             * {
             * mHandler.obtainMessage(FtrScanDemoActivity.MESSAGE_SHOW_MSG, -1, -1, devScan.GetErrorMessage()).sendToTarget();
             * mHandler.obtainMessage(FtrScanDemoActivity.MESSAGE_ERROR).sendToTarget();
             * devScan = null;
             * return;
             * }
             */
        }
    }
}