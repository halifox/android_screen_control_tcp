package com.example.sr

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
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

///被控制端
class SlaveActivity : AppCompatActivity() {
    private var isRuning = false
    private val BIT = 3000000
    private val FPS = 8 //FPS

    private lateinit var encoder: MediaEncoder
    private var inputStream: BufferedInputStream? = null
    private var outputStream: BufferedOutputStream? = null

    private val mainScope = MainScope()

    private val mediaProjectionManager by lazy { getSystemService<MediaProjectionManager>() }
    private val displayManager by lazy { getSystemService<DisplayManager>() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tcp_send)
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {

            }
        }.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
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
                inputStream = BufferedInputStream(socket.getInputStream())
                outputStream = BufferedOutputStream(socket.getOutputStream())
                isRuning = true
                while (isRuning) {
                    val readSize = inputStream?.available() ?: 0
                    if (readSize < 4) delay(10)
                }
            }
        }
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
                    val content = ByteArray(data.size + 4)
                    System.arraycopy(intToBytes(data.size), 0, content, 0, 4)
                    System.arraycopy(data, 0, content, 4, data.size)
                    runCatching {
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

    fun intToBytes(value: Int): ByteArray {
        val byteSrc = ByteArray(4)
        byteSrc[3] = (value and -0x1000000 shr 24).toByte()
        byteSrc[2] = (value and 0x00FF0000 shr 16).toByte()
        byteSrc[1] = (value and 0x0000FF00 shr 8).toByte()
        byteSrc[0] = (value and 0x000000FF).toByte()
        return byteSrc
    }
//        val mAccessibilityManager = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
//        val accessibilityServices = mAccessibilityManager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
//        Log.e("TAG", "accessibilityServices:${accessibilityServices.map { it.id }} ")
}