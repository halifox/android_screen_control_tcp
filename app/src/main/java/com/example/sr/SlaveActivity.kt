package com.example.sr

import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import com.blankj.utilcode.util.ScreenUtils
import com.example.sr.opengl.MediaEncoder
import com.example.sr.opengl.MediaEncoder.OnScreenCallBack
import com.genymobile.scrcpy.Controller
import com.genymobile.scrcpy.Device
import com.genymobile.scrcpy.Options
import com.genymobile.scrcpy.Position
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.Socket


///被控制端
class SlaveActivity : AppCompatActivity() {
    private val BIT = 3000000
    private val FPS = 8 //FPS

    private var encoder: MediaEncoder? = null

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
                startPush()
            } else {
                Toast.makeText(this, "无法录制屏幕", Toast.LENGTH_SHORT).show()
            }
        }.launch(mediaProjectionManager?.createScreenCaptureIntent())
    }

    private fun startPush() {
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val socket = Socket("192.168.31.166", 6111)
                val inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                encoder?.apply {
                    setVideoBit(BIT)
                    setVideoFPS(FPS)
                    setOnScreenCallBack(object : OnScreenCallBack {
                        override fun onScreenInfo(data: ByteArray) {
                            outputStream.let {
                                handlerOutputStream(mainScope, it, data)
                            }
                        }

                        override fun onCutScreen(bitmap: Bitmap) {}
                    })
                }?.run {
                    start()
                }
            }
        }
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val socket = Socket("192.168.31.166", 6112)
                val inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                val options = Options()
                val device = Device(options)
                val controller = Controller(device, null, options.clipboardAutosync, options.powerOn)
                handlerInputStream(this, inputStream) {
                    val model = MotionEventModel.toMotionEventModel(it)
                    Log.e("TAG", "6112: ${model}")
                    controller.injectTouch(model.action, 0, Position(model.x.toInt(), model.y.toInt(), 1080, 2160), model.pressure, model.buttonState)
                }
            }
        }
    }

    override fun onDestroy() {
        mainScope.cancel()
        encoder?.stopScreen() //关闭截屏
        super.onDestroy()
    }
}