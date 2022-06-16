package com.example.sr

import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream


fun bytesToInt(ary: ByteArray, offset: Int): Int {
    return (ary[offset].toInt() and 0xFF
            or (ary[offset + 1].toInt() shl 8 and 0xFF00)
            or (ary[offset + 2].toInt() shl 16 and 0xFF0000)
            or (ary[offset + 3].toInt() shl 24 and -0x1000000))
}


fun intToBytes(value: Int): ByteArray {
    val byteSrc = ByteArray(4)
    byteSrc[3] = (value and -0x1000000 shr 24).toByte()
    byteSrc[2] = (value and 0x00FF0000 shr 16).toByte()
    byteSrc[1] = (value and 0x0000FF00 shr 8).toByte()
    byteSrc[0] = (value and 0x000000FF).toByte()
    return byteSrc
}

fun generateFrame(data: ByteArray): ByteArray {
    val content = ByteArray(data.size + 4)
    System.arraycopy(intToBytes(data.size), 0, content, 0, 4)
    System.arraycopy(data, 0, content, 4, data.size)
    return content
}


fun paseTeacherMessage(inputStream: InputStream, headerData: ByteArray, onFrame: (ByteArray) -> Unit) {
    val size = bytesToInt(headerData, 0) //帧大小
    val data = ByteArray(size)
    var ret = 0
    try {
        do {
            ret += inputStream.read(data, ret, size - ret)
        } while (ret < size)
        onFrame(data)
    } catch (e: FileNotFoundException) {
        e.printStackTrace()
    } catch (e: IOException) {
        e.printStackTrace()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
