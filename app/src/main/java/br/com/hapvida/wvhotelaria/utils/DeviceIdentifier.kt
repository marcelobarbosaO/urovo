package br.com.hapvida.wvhotelaria.utils

import android.content.Context
import android.os.Build
import android.util.Log

class DeviceIdentifier(private val context: Context) {

    private val TAG = DeviceIdentifier::class.java.simpleName

    fun getDeviceBrand(): String {
        return Build.BRAND.lowercase()
    }

    fun getDeviceModel(): String {
        return Build.MODEL
    }

    fun getDeviceManufacturer(): String {
        return Build.MANUFACTURER.lowercase()
    }

    fun isDeviceBrandUrovo(): Boolean {
        return getDeviceBrand().contains("urovo") ||
                getDeviceManufacturer().contains("urovo")
    }

    fun isDeviceBrandSamsung(): Boolean {
        return getDeviceBrand().contains("samsung") ||
                getDeviceManufacturer().contains("samsung")
    }

    fun getDeviceType(): DeviceType {
        Log.d(TAG, "Marca: ${getDeviceBrand()}, Fabricante: ${getDeviceManufacturer()}, Modelo: ${getDeviceModel()}")

        return when {
            isDeviceBrandUrovo() -> DeviceType.DEVICE_UROVO
            isDeviceBrandSamsung() -> DeviceType.DEVICE_SAMSUNG
            else -> DeviceType.UNKNOWN
        }
    }
}
