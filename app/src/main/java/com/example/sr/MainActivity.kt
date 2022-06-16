package com.example.sr

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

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
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it == true) {

            }
        }.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        //无障碍权限
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {

            }
        }.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    }
}