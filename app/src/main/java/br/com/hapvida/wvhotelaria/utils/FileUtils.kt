package br.com.hapvida.wvhotelaria.utils

import android.graphics.Bitmap
import android.os.Environment
import android.util.Base64
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.Locale

/**
 * Created by Administrator on 2017-5-22.
 */
object FileUtils {
    val PATH: String = (Environment
        .getExternalStorageDirectory()
        .toString() + File.separator
            + "fingerprint_fips"
            + File.separator
            + "Template"
            + File.separator)

    fun WritFile(fileName: String, data: String) {
        if (data.isEmpty()) return
        val filePath = PATH + fileName
        val file = File(filePath)
        var fileOutputStream: FileOutputStream? = null
        if (!file.exists()) {
            try {
                file.createNewFile()
                val runtime = Runtime.getRuntime()
                runtime.exec("chmod 0666 $file")
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
        try {
            fileOutputStream = FileOutputStream(file)
            fileOutputStream.write(data.toByteArray())
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                fileOutputStream!!.close()
            } catch (e: Exception) {
            }
        }
    }

    fun ReadFile(fileName: String): String? {
        val filePath = PATH + fileName
        val file = File(fileName)
        var data = ""

        if (!file.exists()) return null

        var fis: FileInputStream? = null
        var inputreader: InputStreamReader? = null
        var buffreader: BufferedReader? = null
        try {
            fis = FileInputStream(file)
            inputreader = InputStreamReader(fis)
            buffreader = BufferedReader(inputreader)
            data = buffreader.readLine()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                fis!!.close()
                inputreader!!.close()
                buffreader!!.close()
            } catch (e: Exception) {
            }
        }
        return data
    }

    fun ReadFileName(): HashMap<String, String>? {
        val map = HashMap<String, String>()
        val file = File(PATH)
        if (file.exists()) {
            val files = file.listFiles()
            for (k in files!!.indices) {
                /**   String str1=files[k].getAbsolutePath(); */
                //  String str2=files[k].getPath();
                map[files[k].name] = files[k].absolutePath
            }
            return map
        }
        return null
    }

    /**
     * byte类型数组转十六进制字符串
     *
     * @param b
     * byte类型数组
     * @param size
     * 数组长度
     * @return 十六进制字符串
     */
    fun bytes2HexString(b: ByteArray, size: Int): String {
        var ret = ""

        try {
            for (i in 0 until size) {
                var hex = Integer.toHexString(b[i].toInt() and 0xFF)
                if (hex.length == 1) {
                    hex = "0$hex"
                }
                //   ret += hex.toUpperCase();
                ret = ret + ("0x" + hex.uppercase(Locale.getDefault()) + ",")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return ret
    }

    fun bytes2HexString2(b: ByteArray, size: Int): String {
        val stringBuilder = StringBuilder()

        try {
            for (i in 0 until size) {
                val hex = Integer.toHexString(b[i].toInt() and 0xFF)
                if (hex.length == 1) {
                    stringBuilder.append("0")
                    //   hex = "0" + hex;
                }
                stringBuilder.append(hex)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return stringBuilder.toString()
    }

    fun convertBitmapToBase64(bitmap: Bitmap?): String? {
        if (bitmap == null) {
            return null // Verifica se o Bitmap é nulo
        }

        try {
            // Cria um ByteArrayOutputStream para armazenar os bytes da imagem
            val byteArrayOutputStream = ByteArrayOutputStream()

            // Comprime o Bitmap em formato PNG e escreve no OutputStream
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)

            // Converte o OutputStream para um array de bytes
            val byteArray = byteArrayOutputStream.toByteArray()

            // Codifica os bytes da imagem em Base64
            return Base64.encodeToString(byteArray, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace() // Log do erro
            return null
        }
    }
}
