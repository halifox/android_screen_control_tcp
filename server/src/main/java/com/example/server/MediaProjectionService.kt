package com.example.server

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdManager.RegistrationListener
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.appcompat.app.AppCompatActivity.RESULT_OK
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleService
import com.example.server.opengl.MediaEncoder
import com.example.server.opengl.MediaEncoder.OnScreenCallBack
import io.netty.bootstrap.ServerBootstrap
import io.netty.channel.ChannelInitializer
import io.netty.channel.SimpleChannelInboundHandler
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.SocketChannel
import io.netty.channel.socket.nio.NioServerSocketChannel
import io.netty.handler.codec.bytes.ByteArrayDecoder
import io.netty.handler.codec.bytes.ByteArrayEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.net.InetSocketAddress

class MediaProjectionService : LifecycleService() {
    private val lifecycleScope = MainScope()
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Media Projection Channel", NotificationManager.IMPORTANCE_DEFAULT)
            manager.createNotificationChannel(channel)
        }
        // 创建通知，显示在前台
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Media Projection")
            .setContentText("Media projection is active")
            .setSmallIcon(R.drawable.ic_launcher_foreground) // 更改为您的图标
            .build()
        startForeground(1, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            return super.onStartCommand(intent, flags, startId)
        }
        val mediaProjectionManager = getSystemService(MediaProjectionManager::class.java)
        val resultCode = intent.getIntExtra("resultCode", -1)
        val width = intent.getIntExtra("width", -1)
        val height = intent.getIntExtra("height", -1)
        val density = intent.getIntExtra("density", -1)
        val data = intent.getParcelableExtra<Intent>("data")
        if (resultCode == RESULT_OK && data != null) {
            val mediaProjection = mediaProjectionManager!!.getMediaProjection(resultCode, data)
            val encoder = MediaEncoder(mediaProjection, 1920, 1080, density)
            start(encoder)
        }
        return START_STICKY
    }

    private var isClientConnected = false

    inner class BinaryServerHandler(private val encoder: MediaEncoder) : SimpleChannelInboundHandler<ByteArray>() {
        override fun channelActive(ctx: io.netty.channel.ChannelHandlerContext) {
            if (isClientConnected) {
                ctx.close()
            } else {
                isClientConnected = true
                encoder.setOnScreenCallBack(object : OnScreenCallBack {
                    override fun onScreenInfo(data: ByteArray) {
                        ctx.writeAndFlush(data)
                    }

                    override fun onCutScreen(bitmap: Bitmap) {}
                })
                encoder.start()
            }
        }

        override fun channelRead0(ctx: io.netty.channel.ChannelHandlerContext, msg: ByteArray) {

        }

        override fun channelInactive(ctx: io.netty.channel.ChannelHandlerContext) {
            isClientConnected = false // 客户端断开时重置状态
            encoder.stopScreen()
        }
    }

    fun start(encoder: MediaEncoder) {
        lifecycleScope.launch(Dispatchers.IO) {
            val bossGroup = NioEventLoopGroup()
            val workerGroup = NioEventLoopGroup()
            try {
                val bootstrap = ServerBootstrap()
                bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel::class.java)
                    .childHandler(object : ChannelInitializer<SocketChannel>() {
                        override fun initChannel(ch: SocketChannel) {
                            ch.pipeline().addLast(ByteArrayDecoder(), ByteArrayEncoder(), BinaryServerHandler(encoder))
                        }
                    })
                val future = bootstrap.bind(0).sync()
                val channel = future.channel()
                val address = channel.localAddress() as InetSocketAddress
                registerService(address.port)
                channel.closeFuture().sync()
            } finally {
                workerGroup.shutdownGracefully()
                bossGroup.shutdownGracefully()
            }
        }
    }

    private fun registerService(localPort: Int) {
        val nsdManager by lazy { getSystemService<NsdManager>()!! }

        val serviceInfo = NsdServiceInfo().apply {
            serviceName = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
            serviceType = "_rdp._tcp."
            port = localPort
        }
        val registrationListener = object : RegistrationListener {
            private val TAG = "RegistrationListener${serviceInfo.serviceName}"
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                Log.d(TAG, "Registration Failed ${serviceInfo} ${errorCode}")
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                Log.d(TAG, "UnRegistration Failed ${serviceInfo} ${errorCode}")
            }

            override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) {
                Log.d(TAG, "Service Registered ${serviceInfo}")
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) {
                Log.d(TAG, "Service Unregistered ${serviceInfo}")
            }
        }

        nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener)
        lifecycleScope.launch(Dispatchers.Main) {
            lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    nsdManager.unregisterService(registrationListener)
                }
            })
        }
    }

    override fun onBind(intent: Intent): IBinder? {
        return null
    }

    companion object {
        private const val CHANNEL_ID = "101"
    }
}
