package com.example.sr

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import java.io.BufferedInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.net.ServerSocket

///控制端
class MasterActivity : AppCompatActivity() {
    private lateinit var inputStream: BufferedInputStream
    private lateinit var decoder: MediaCodec
    private val TIME_INTERNAL = 1000
    private var mCount = 0
    private var isStart = true
    private val mainScope = MainScope()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        findViewById<SurfaceView>(R.id.surfaceview_play).holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                initMediaDecoder(holder.surface)
                mainScope.launch(Dispatchers.IO) {
                    try {
                        val serverSocket = ServerSocket(6111)
                        val clientSocket = serverSocket.accept()
                        inputStream = BufferedInputStream(clientSocket.getInputStream())
                        while (isStart) {
                            val readsize = inputStream.available()
                            var ret = 0
                            if (readsize < 4) {
                                delay(10)
                                continue
                            }
                            val tmpArray = ByteArray(4)
                            do {
                                ret += inputStream.read(tmpArray, ret, 4 - ret)
                            } while (ret < 4)
                            paseTeacherMessage(tmpArray)
                        }
                        inputStream.close()
                    } catch (e: IOException) {
                        e.printStackTrace()
                    }
                }.start()
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
            override fun surfaceDestroyed(holder: SurfaceHolder) {}
        })
    }

    private fun paseTeacherMessage(data: ByteArray) {
        val size = bytesToInt(data, 0) //帧大小
        val tmpArray = ByteArray(size)
        var ret = 0
        try {
            do {
                ret += inputStream.read(tmpArray, ret, size - ret)
            } while (ret < size)
            onFrame(tmpArray)
        } catch (e: FileNotFoundException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun onFrame(buf: ByteArray) {
        val inputBuffers = decoder.inputBuffers
        val inputBufferIndex = decoder.dequeueInputBuffer(0)
        if (inputBufferIndex >= 0) {
            val inputBuffer = inputBuffers[inputBufferIndex]
            inputBuffer.clear()
            inputBuffer.put(buf, 0, buf.size)
            decoder.queueInputBuffer(inputBufferIndex, 0, buf.size, (mCount * 1000000 / TIME_INTERNAL).toLong(), 0)
            mCount++
        }
        val bufferInfo = MediaCodec.BufferInfo()
        var outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0)
        while (outputBufferIndex >= 0) {
            decoder.releaseOutputBuffer(outputBufferIndex, true)
            outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0)
        }
    }

    private fun initMediaDecoder(surface: Surface) {
        val mediaFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, 1080, 1920)
        try {
            decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            decoder.configure(mediaFormat, surface, null, 0)
            decoder.start()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        isStart = false
        mainScope.cancel()
        super.onDestroy()
    }

    private fun bytesToInt(ary: ByteArray, offset: Int): Int {
        return (ary[offset].toInt() and 0xFF
                or (ary[offset + 1].toInt() shl 8 and 0xFF00)
                or (ary[offset + 2].toInt() shl 16 and 0xFF0000)
                or (ary[offset + 3].toInt() shl 24 and -0x1000000))
    }


}