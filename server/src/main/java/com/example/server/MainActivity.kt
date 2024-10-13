package com.example.server

import android.annotation.SuppressLint
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.util.DisplayMetrics
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity


//被连接的一端
@SuppressLint("HardwareIds")
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val mediaProjectionManager = getSystemService(MediaProjectionManager::class.java)
        val createScreenCaptureIntent = mediaProjectionManager?.createScreenCaptureIntent()
        val registerForActivityResult = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val displayMetrics = DisplayMetrics()
            windowManager.defaultDisplay.getMetrics(displayMetrics)
            val width = displayMetrics.widthPixels // 屏幕宽度（像素）
            val height = displayMetrics.heightPixels // 屏幕高度（像素）
            val density = displayMetrics.densityDpi // 像素密度（dpi）

            val intent = Intent(this, MediaProjectionService::class.java)
            intent.putExtra("resultCode", it.resultCode)
            intent.putExtra("data", it.data)
            intent.putExtra("width", width)
            intent.putExtra("height", height)
            intent.putExtra("density", density)
            startService(intent)
        }
        registerForActivityResult.launch(createScreenCaptureIntent)
    }
}