package com.example.sr

import android.Manifest
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService

class MainActivity : AppCompatActivity() {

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

    }
}