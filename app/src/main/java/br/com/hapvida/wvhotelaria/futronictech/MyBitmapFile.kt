package br.com.hapvida.wvhotelaria.futronictech

import okhttp3.internal.and

class MyBitmapFile {
    private var m_fileHeaderBitmap: BITMAPFILEHEADER
    private var m_infoBitmap: BITMAPINFO
    private lateinit var m_BmpData: ByteArray

    constructor() {
        m_fileHeaderBitmap = BITMAPFILEHEADER()
        m_infoBitmap = BITMAPINFO()
    }

    constructor(nWidth: Int, nHeight: Int, pImage: ByteArray?) {
        m_fileHeaderBitmap = BITMAPFILEHEADER()
        m_infoBitmap = BITMAPINFO()
        val length = m_fileHeaderBitmap.sizeof() + m_infoBitmap.sizeof() + nWidth * nHeight
        m_fileHeaderBitmap.bfSize = length
        m_fileHeaderBitmap.bfOffBits = m_fileHeaderBitmap.sizeof() + m_infoBitmap.sizeof()
        m_infoBitmap.bmiHeader.biWidth = nWidth
        m_infoBitmap.bmiHeader.biHeight = nHeight
        m_BmpData = ByteArray(length)
        var TempData: ByteArray? = m_fileHeaderBitmap.toBytes()
        System.arraycopy(TempData!!, 0, m_BmpData, 0, TempData.size)
        var offset = TempData.size
        TempData = m_infoBitmap.bmiHeader.toBytes()
        System.arraycopy(TempData, 0, m_BmpData, offset, TempData.size)
        offset += TempData.size
        TempData = m_infoBitmap.bmiColors.GetGRBTableByteData()
        System.arraycopy(TempData, 0, m_BmpData, offset, TempData.size)
        offset += TempData.size
        // rotate image
        var pRotateImage: ByteArray? = ByteArray(nWidth * nHeight)
        var nImgOffset = 0
        for (iCyc in 0 until nHeight) {
            System.arraycopy(
                pImage!!,
                (nHeight - iCyc - 1) * nWidth,
                pRotateImage,
                nImgOffset,
                nWidth
            )
            nImgOffset += nWidth
        }
        System.arraycopy(pRotateImage!!, 0, m_BmpData, offset, nWidth * nHeight)
        pRotateImage = null
        TempData = null
    }

    fun toBytes(): ByteArray {
        return m_BmpData
    }

    inner class BITMAPFILEHEADER {
        var bfType: Short
        var bfSize = 0
        var bfReserved1: Short
        var bfReserved2: Short
        var bfOffBits = 0

        fun sizeof(): Int {
            return 14
        }

        fun toBytes(): ByteArray {
            val m_Data = ByteArray(14)
            var bytes = convet2bytes.short2bytes(bfType)
            System.arraycopy(bytes, 0, m_Data, 0, 2)
            bytes = convet2bytes.int2bytes(bfSize)
            System.arraycopy(bytes, 0, m_Data, 2, 4)
            bytes = convet2bytes.short2bytes(bfReserved1)
            System.arraycopy(bytes, 0, m_Data, 6, 2)
            bytes = convet2bytes.short2bytes(bfReserved2)
            System.arraycopy(bytes, 0, m_Data, 8, 2)
            bytes = convet2bytes.int2bytes(bfOffBits)
            System.arraycopy(bytes, 0, m_Data, 10, 4)
            return m_Data
        }

        init {
            bfType = ('B'.toInt() + 'M'.toInt() * 0x100).toShort()
            bfReserved2 = 0
            bfReserved1 = bfReserved2
        }
    }

    inner class RGBQUAD {
        var rgbBlue: Byte = 0
        var rgbGreen: Byte = 0
        var rgbRed: Byte = 0
        var rgbReserved: Byte = 0
        fun GetGRBTableByteData(): ByteArray {
            val m_Data = ByteArray(256 * 4)
            var nOffset = 0
            for (i in 0..255) {
                m_Data[nOffset] = i.toByte()
                m_Data[nOffset + 1] = i.toByte()
                m_Data[nOffset + 2] = i.toByte()
                m_Data[nOffset + 3] = i.toByte()
                nOffset += 4
            }
            return m_Data
        }
    }

    inner class BITMAPINFOHEADER {
        var biSize: Int
        var biWidth = 0
        var biHeight = 0
        var biPlanes: Short = 1
        var biBitCount: Short = 8
        var biCompression = 0
        var biSizeImage = 0
        var biXPelsPerMeter: Int
        var biYPelsPerMeter: Int
        var biClrUsed: Int
        var biClrImportant = 0
        fun toBytes(): ByteArray {
            val m_Data = ByteArray(40)
            var bytes = convet2bytes.int2bytes(biSize)
            System.arraycopy(bytes, 0, m_Data, 0, 4)
            bytes = convet2bytes.int2bytes(biWidth)
            System.arraycopy(bytes, 0, m_Data, 4, 4)
            bytes = convet2bytes.int2bytes(biHeight)
            System.arraycopy(bytes, 0, m_Data, 8, 4)
            bytes = convet2bytes.short2bytes(biPlanes)
            System.arraycopy(bytes, 0, m_Data, 12, 2)
            bytes = convet2bytes.short2bytes(biBitCount)
            System.arraycopy(bytes, 0, m_Data, 14, 2)
            bytes = convet2bytes.int2bytes(biCompression)
            System.arraycopy(bytes, 0, m_Data, 16, 4)
            bytes = convet2bytes.int2bytes(biSizeImage)
            System.arraycopy(bytes, 0, m_Data, 20, 4)
            bytes = convet2bytes.int2bytes(biXPelsPerMeter)
            System.arraycopy(bytes, 0, m_Data, 24, 4)
            bytes = convet2bytes.int2bytes(biYPelsPerMeter)
            System.arraycopy(bytes, 0, m_Data, 28, 4)
            bytes = convet2bytes.int2bytes(biClrUsed)
            System.arraycopy(bytes, 0, m_Data, 32, 4)
            bytes = convet2bytes.int2bytes(biClrImportant)
            System.arraycopy(bytes, 0, m_Data, 36, 4)
            return m_Data
        }

        init {
            // BI_RGB; #define BI_RGB        0L
            biClrUsed = biClrImportant
            biXPelsPerMeter = 0x4CE6 //500DPI
            biYPelsPerMeter = 0x4CE6 //500DPI
            biSize = 40
        }
    }

    inner class BITMAPINFO {
        var bmiHeader: BITMAPINFOHEADER
        var bmiColors: RGBQUAD
        fun sizeof(): Int {
            return bmiHeader.biSize + 4 * 256
        }

        init {
            bmiHeader = BITMAPINFOHEADER()
            bmiColors = RGBQUAD()
        }
    }

    object convet2bytes {
        fun short2bytes(s: Short): ByteArray {
            val ret = ByteArray(2)
            ret[0] = (s and 0x00ff).toByte()
            ret[1] = (s and 0xff00 shr 8).toByte()
            return ret
        }

        fun int2bytes(i: Int): ByteArray {
            val ret = ByteArray(4)
            ret[0] = (i and 0xff).toByte()
            ret[1] = (i and 0xff00 shr 8).toByte()
            ret[2] = (i and 0xff0000 shr 16).toByte()
            ret[3] = (i and -0x1000000 shr 24).toByte()
            return ret
        }
    }
}
