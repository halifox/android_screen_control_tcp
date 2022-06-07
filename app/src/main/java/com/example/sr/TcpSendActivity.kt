package com.example.sr

import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import com.blankj.utilcode.util.ScreenUtils
import com.example.sr.tool.MediaEncoder
import com.example.sr.tool.MediaEncoder.OnScreenCallBack
import kotlinx.coroutines.*
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.Socket

class TcpSendActivity : AppCompatActivity() {
    private var isRuning = false
    private val BIT = 3000000
    private val FPS = 8 //FPS

    private lateinit var encoder: MediaEncoder
    private lateinit var inputStream: BufferedInputStream
    private lateinit var outputStream: BufferedOutputStream

    private val mainScope = MainScope()

    private val mediaProjectionManager by lazy { getSystemService<MediaProjectionManager>() }
    private val displayManager by lazy { getSystemService<DisplayManager>() }

    private var mediaProjection: MediaProjection? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tcp_send)
        //申请录屏权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                if (it.resultCode == RESULT_OK) {
                    mediaProjection = mediaProjectionManager?.getMediaProjection(it.resultCode, it.data!!)
                    encoder = MediaEncoder(mediaProjection, 1080, 1920, ScreenUtils.getScreenDensityDpi())
                    startPush()
                } else {
                    Toast.makeText(this, "无法录制屏幕", Toast.LENGTH_SHORT).show()
                }
            }.launch(mediaProjectionManager?.createScreenCaptureIntent())
        } else {
            encoder = MediaEncoder(displayManager, ScreenUtils.getScreenWidth(), ScreenUtils.getScreenHeight(), ScreenUtils.getScreenDensityDpi())
            startPush()
        }

    }

    private fun startPush() {
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val socket = Socket("192.168.137.19", 6111)
                inputStream = BufferedInputStream(socket.getInputStream())
                outputStream = BufferedOutputStream(socket.getOutputStream())
                startRecording()
                isRuning = true
                while (isRuning) {
                    val readSize = inputStream.available()
                    if (readSize < 4) delay(10)
                }
            }
        }
    }


    /**
     * 连接成功后开始录屏
     */
    private fun startRecording() {
        encoder.setVideoBit(BIT)
        encoder.setVideoFPS(FPS)
        encoder.setOnScreenCallBack(object : OnScreenCallBack {
            override fun onScreenInfo(data: ByteArray) {
                val content = ByteArray(data.size + 4)
                System.arraycopy(intToBytes(data.size), 0, content, 0, 4)
                System.arraycopy(data, 0, content, 4, data.size)
                runCatching {
                    outputStream.write(content, 0, content.size)
                    outputStream.flush()
                }.onFailure {
                    it.printStackTrace()
                }
            }

            override fun onCutScreen(bitmap: Bitmap) {}
        })
        encoder.start()
        Toast.makeText(this, "开始录制屏幕", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        mainScope.cancel()
        isRuning = false
        encoder.stopScreen() //关闭截屏
        super.onDestroy()
    }

    fun intToBytes(value: Int): ByteArray {
        val byteSrc = ByteArray(4)
        byteSrc[3] = (value and -0x1000000 shr 24).toByte()
        byteSrc[2] = (value and 0x00FF0000 shr 16).toByte()
        byteSrc[1] = (value and 0x0000FF00 shr 8).toByte()
        byteSrc[0] = (value and 0x000000FF).toByte()
        return byteSrc
    }


}