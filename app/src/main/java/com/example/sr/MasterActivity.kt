package com.example.sr

import android.annotation.SuppressLint
import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.os.Parcel
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.net.ServerSocket


///控制端
class MasterActivity : AppCompatActivity() {
    private lateinit var inputStream: BufferedInputStream
    private lateinit var decoder: MediaCodec
    private val TIME_INTERNAL = 1000
    private var mCount = 0
    private var isRuning = true
    private val mainScope = MainScope()

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        val surfaceView = findViewById<SurfaceView>(R.id.surfaceview_play)
        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                runCatching {
                    val mediaFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, 1080, 1920)
                    decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                    decoder.configure(mediaFormat, holder.surface, null, 0)
                    decoder.start()
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
            override fun surfaceDestroyed(holder: SurfaceHolder) {}
        })
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val serverSocket = ServerSocket(6111)
                val socket = serverSocket.accept()
                inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                while (isRuning) {
                    val readCount = inputStream.available()
                    if (readCount < 4) {
                        delay(10)
                        continue
                    }
                    val headerData = ByteArray(4)
                    var ret = 0
                    do {
                        ret += inputStream.read(headerData, ret, 4 - ret)
                    } while (ret < 4)
                    paseTeacherMessage(inputStream, headerData, onFrame)
                }
                inputStream.close()
            }
        }

        mainScope.launch(Dispatchers.IO) {
            try {
                val serverSocket = ServerSocket(6112)
                val clientSocket = serverSocket.accept()
                val outputStream = BufferedOutputStream(clientSocket.getOutputStream())
                surfaceView.setOnTouchListener { _, event: MotionEvent ->
                    mainScope.launch(Dispatchers.IO) {
                        runCatching {
                            val parcel = Parcel.obtain()
                            event.writeToParcel(parcel, 0)
                            val data = parcel.marshall()
                            parcel.recycle()
                            val content = generateFrame(data)
                            outputStream.write(content, 0, content.size)
                            outputStream.flush()
                        }.onFailure {
                            it.printStackTrace()
                        }
                    }
                    return@setOnTouchListener true
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }


    val onFrame = { buf: ByteArray ->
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


    override fun onDestroy() {
        isRuning = false
        mainScope.cancel()
        super.onDestroy()
    }
}