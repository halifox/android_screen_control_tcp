package com.example.sr

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val registerForActivityResult = registerForActivityResult(ActivityResultContracts.StartActivityForResult(), activityResultRegistry) {
            if (it.resultCode == Activity.RESULT_OK || true) {
                //TODO
                startActivity(Intent(this@MainActivity, SlaveActivity::class.java))
            } else {
                Toast.makeText(this, "无法控制屏幕", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.button_tcp_master).setOnClickListener {
            startActivity(Intent(this@MainActivity, MasterActivity::class.java))
        }
        findViewById<View>(R.id.button_tcp_slave).setOnClickListener {
            registerForActivityResult.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        //储存权限
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it == true) {

            }
        }.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        //无障碍权限

    }
}