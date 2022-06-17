package com.example.sr

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        requestPermission()
        findViewById<View>(R.id.button_tcp_master).setOnClickListener {
            startActivity(Intent(this@MainActivity, MasterActivity::class.java))
        }
        findViewById<View>(R.id.button_tcp_slave).setOnClickListener {
            startActivity(Intent(this@MainActivity, SlaveActivity::class.java))
        }
    }

    //储存权限
    private fun requestPermission() {
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it == true) {

            } else {
                Toast.makeText(this, "需要储存权限才能使用", Toast.LENGTH_SHORT).show()
                requestPermission()
            }
        }.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
}