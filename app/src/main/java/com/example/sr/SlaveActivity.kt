package com.example.sr

import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Parcel
import android.util.Log
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import com.blankj.utilcode.util.ScreenUtils
import com.example.sr.opengl.MediaEncoder
import com.example.sr.opengl.MediaEncoder.OnScreenCallBack
import kotlinx.coroutines.*
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.Socket
import java.nio.charset.Charset


///被控制端
class SlaveActivity : AppCompatActivity() {
    private var isRuning = false
    private val BIT = 3000000
    private val FPS = 8 //FPS

    private lateinit var encoder: MediaEncoder
    private var outputStream: BufferedOutputStream? = null

    private val mainScope = MainScope()

    private val mediaProjectionManager by lazy { getSystemService<MediaProjectionManager>() }
    private val displayManager by lazy { getSystemService<DisplayManager>() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tcp_send)
        //申请录屏权限
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) {
                val mediaProjection = mediaProjectionManager?.getMediaProjection(it.resultCode, it.data!!)
                encoder = MediaEncoder(mediaProjection, 1080, 1920, ScreenUtils.getScreenDensityDpi())
                startRecording()
                startPush()
            } else {
                Toast.makeText(this, "无法录制屏幕", Toast.LENGTH_SHORT).show()
            }
        }.launch(mediaProjectionManager?.createScreenCaptureIntent())
    }

    private fun startPush() {
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val socket = Socket("192.168.28.7", 6111)
                val inputStream = BufferedInputStream(socket.getInputStream())
                outputStream = BufferedOutputStream(socket.getOutputStream())
                isRuning = true
                while (isRuning) {
                    val readSize = inputStream.available() ?: 0
                    if (readSize < 4) delay(10)
                }
            }
        }
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val socket = Socket("192.168.28.7", 6112)
                val inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                isRuning = true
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

    }


    val onFrame = { data: ByteArray ->
        Log.e("TAG", "onFrame1: ${data.toString(Charset.defaultCharset())}")
        val parcel = Parcel.obtain()
        parcel.unmarshall(data, 0, data.size)
        parcel.setDataPosition(0)
        val event = MotionEvent.CREATOR.createFromParcel(parcel)
        Unit
    }


    /**
     * 开始录屏
     */
    private fun startRecording() {
        encoder.apply {
            setVideoBit(BIT)
            setVideoFPS(FPS)
            setOnScreenCallBack(object : OnScreenCallBack {
                override fun onScreenInfo(data: ByteArray) {
                    runCatching {
                        val content = generateFrame(data)
                        outputStream?.write(content, 0, content.size)
                        outputStream?.flush()
                    }.onFailure {
                        it.printStackTrace()
                    }
                }

                override fun onCutScreen(bitmap: Bitmap) {}
            })
        }.start()
    }

    override fun onDestroy() {
        mainScope.cancel()
        isRuning = false
        encoder.stopScreen() //关闭截屏
        super.onDestroy()
    }


//        val mAccessibilityManager = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
//        val accessibilityServices = mAccessibilityManager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
//        Log.e("TAG", "accessibilityServices:${accessibilityServices.map { it.id }} ")
}