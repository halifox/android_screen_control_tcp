package com.example.sr

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.*
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.Socket


class GestureAccessibilityService : AccessibilityService() {
    private val mainScope = MainScope()
    private var isRunning = true

    /**
     * 当启动服务的时候就会被调用,系统成功绑定该服务时被触发，也就是当你在设置中开启相应的服务，
     * 系统成功的绑定了该服务时会触发，通常我们可以在这里做一些初始化操作
     */
    override fun onServiceConnected() {
        super.onServiceConnected()
        var strokeBuilder = GestureDescription.Builder()
        var path = Path()
        path.moveTo(300f, 300f)
        path.lineTo(300f, 400f)
        path.lineTo(400f, 400f)
        path.lineTo(500f, 400f)
        path.lineTo(500f, 500f)
        path.lineTo(500f, 600f)
        strokeBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 2000))
        dispatchGesture(strokeBuilder.build(), null, null)
        return
        mainScope.launch(Dispatchers.IO) {
            runCatching {
                val socket = Socket("192.168.28.7", 6112)
                val inputStream = BufferedInputStream(socket.getInputStream())
                val outputStream = BufferedOutputStream(socket.getOutputStream())
                isRunning = true
                while (isRunning) {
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
                    paseTeacherMessage(inputStream, headerData) { data: ByteArray ->
                        val model = MotionEventModel.to(data)
                        if (model.action == MotionEvent.ACTION_DOWN) {
                            path = Path()
                            path.moveTo(model.x, model.y)
                            strokeBuilder = GestureDescription.Builder()
                        } else if (model.action == MotionEvent.ACTION_MOVE) {
                            path.lineTo(model.x, model.y)
                            path.moveTo(model.x, model.y)
                        } else if (model.action == MotionEvent.ACTION_UP) {
                            strokeBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 16))
                            path.reset()
                            dispatchGesture(strokeBuilder.build(), null, null)
                        }
                        Log.e("TAG", "onFrame1: ${model}")
                        Unit
                    }
                }
                inputStream.close()
            }
        }
    }

    override fun onDestroy() {
        isRunning = false
        mainScope.cancel()
        super.onDestroy()
    }

    /**
     * 通过系统监听窗口变化的回调,sendAccessibiliyEvent()不断的发送AccessibilityEvent到此处
     *
     * @param event
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val eventType = event.eventType
        //根据时间回调类型进行处理.
    }

    /**
     * 中断服务时的回调.
     */
    override fun onInterrupt() {}

    /**
     * 查找拥有特定焦点类型的控件
     *
     * @param focus
     * @return
     */
    override fun findFocus(focus: Int): AccessibilityNodeInfo {
        return super.findFocus(focus)
    }

    /**
     * 如果配置能够获取窗口内容,则会返回当前活动窗口的根结点
     *
     * @return
     */
    override fun getRootInActiveWindow(): AccessibilityNodeInfo {
        return super.getRootInActiveWindow()
    }

    /**
     * 获取系统服务
     *
     * @param name
     * @return
     */
    override fun getSystemService(name: String): Any {
        return super.getSystemService(name)
    }

    /**
     * 如果允许服务监听按键操作，该方法是按键事件的回调，需要注意，这个过程发生了系统处理按键事件之前
     *
     * @param event
     * @return
     */
    override fun onKeyEvent(event: KeyEvent): Boolean {
        return super.onKeyEvent(event)
    }
}