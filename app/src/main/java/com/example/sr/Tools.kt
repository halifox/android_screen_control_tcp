package com.example.sr

import kotlinx.coroutines.*
import java.io.InputStream
import java.io.OutputStream

fun handlerInputStream(coroutineScope: CoroutineScope, inputStream: InputStream, onFrame: (ByteArray) -> Unit) {
    coroutineScope.launch(Dispatchers.IO) {
        var ret = 0
        while (coroutineScope.isActive) {
            val readCount = inputStream.available()
            if (readCount < 4) {
                delay(10)
                continue
            }
            val headerData = ByteArray(4)
            ret = 0
            do {
                ret += inputStream.read(headerData, ret, 4 - ret)
            } while (ret < 4)
            val size = bytesToInt(headerData, 0) //帧大小
            val data = ByteArray(size)
            runCatching {
                ret = 0
                do {
                    ret += inputStream.read(data, ret, size - ret)
                } while (ret < size)
                onFrame(data)
            }.onFailure {
                it.printStackTrace()
            }
        }
        inputStream.close()
    }
}

fun handlerOutputStream(coroutineScope: CoroutineScope, outputStream: OutputStream, data: ByteArray) {
    coroutineScope.launch(Dispatchers.IO) {
        runCatching {
            val content = ByteArray(data.size + 4)
            System.arraycopy(intToBytes(data.size), 0, content, 0, 4)
            System.arraycopy(data, 0, content, 4, data.size)
            outputStream.write(content, 0, content.size)
            outputStream.flush()
        }.onFailure {
            it.printStackTrace()
        }
    }
}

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
