package com.example.sr

import android.annotation.SuppressLint
import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.ServerSocket


///控制端
class MasterActivity : AppCompatActivity() {
    private lateinit var decoder: MediaCodec
    private val TIME_INTERNAL = 1000
    private var mCount = 0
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
                    decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                        configure(mediaFormat, holder.surface, null, 0)
                        start()
                    }
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
            override fun surfaceDestroyed(holder: SurfaceHolder) {}
        })
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val serverSocket = ServerSocket(6111)
                val socket = serverSocket.accept()
                val inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                handlerInputStream(this, inputStream, onFrame)
            }
        }

        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val serverSocket = ServerSocket(6112)
                val socket = serverSocket.accept()
                val inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                surfaceView.setOnTouchListener { _, event: MotionEvent ->
                    val data = MotionEventModel.toByteArray(event)
                    handlerOutputStream(mainScope, outputStream, data)
                    return@setOnTouchListener true
                }
            }
        }
    }


    private val onFrame: (ByteArray) -> Unit = {
        val inputBuffers = decoder.inputBuffers
        val inputBufferIndex = decoder.dequeueInputBuffer(0)
        if (inputBufferIndex >= 0) {
            val inputBuffer = inputBuffers[inputBufferIndex]
            inputBuffer.clear()
            inputBuffer.put(it, 0, it.size)
            decoder.queueInputBuffer(inputBufferIndex, 0, it.size, (mCount * 1000000 / TIME_INTERNAL).toLong(), 0)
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
        mainScope.cancel()
        super.onDestroy()
    }
}