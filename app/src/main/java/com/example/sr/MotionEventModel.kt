package com.example.sr

import android.view.MotionEvent
import com.google.gson.Gson

class MotionEventModel {
    var downTime: Long = -1
    var eventTime: Long = -1
    var action: Int = -1
    var pointerCount: Int = -1
    var metaState: Int = -1
    var buttonState: Int = -1
    var xPrecision: Float = -1f
    var yPrecision: Float = -1f
    var deviceId: Int = -1
    var edgeFlags: Int = -1
    var source: Int = -1
    var flags: Int = -1
    var x: Float = -1f
    var y: Float = -1f
    var pressure: Float = -1f
    var size: Float = -1f
    var touchMajor: Float = -1f
    var orientation: Float = -1f

    override fun toString(): String {
        return Gson().toJson(this)
    }

    companion object {
        fun form(event: MotionEvent): ByteArray {
            return MotionEventModel().apply {
                downTime = event.downTime
                eventTime = event.eventTime
                action = event.action
                pointerCount = event.pointerCount
                metaState = event.metaState
                buttonState = event.buttonState
                xPrecision = event.xPrecision
                yPrecision = event.yPrecision
                deviceId = event.deviceId
                edgeFlags = event.edgeFlags
                source = event.source
                flags = event.flags
                x = event.x
                y = event.y
                pressure = event.pressure
                size = event.size
                touchMajor = event.touchMajor
                orientation = event.orientation
            }.run {
                Gson().toJson(this).encodeToByteArray()
            }
        }

        fun to(data: ByteArray): MotionEventModel {
            val s = data.decodeToString()
            val model = Gson().fromJson(s, MotionEventModel::class.java)
            return model
        }
    }
}
