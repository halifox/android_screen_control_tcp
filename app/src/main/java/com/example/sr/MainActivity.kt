package com.example.sr

import android.Manifest
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService

class MainActivity : AppCompatActivity() {

    private val mediaProjectionManager by lazy { getSystemService<MediaProjectionManager>() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.button_tcp_preview).setOnClickListener {
            startActivity(Intent(this@MainActivity, PlayerActivity::class.java))
        }
        findViewById<View>(R.id.button_tcp_send).setOnClickListener {
            startActivity(Intent(this@MainActivity, TcpSendActivity::class.java))
        }

        //储存权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {
                //
            }.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

        //录屏权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                if (it.resultCode == RESULT_OK) {
                    mediaProjection = mediaProjectionManager?.getMediaProjection(it.resultCode, it.data!!)
                } else {
                    Toast.makeText(this, "无法录制屏幕", Toast.LENGTH_SHORT).show()
                }
            }.launch(mediaProjectionManager?.createScreenCaptureIntent())
        }
    }

    companion object {
        @JvmField
        var mediaProjection: MediaProjection? = null
    }
}