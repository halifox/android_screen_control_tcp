package com.example.app

import android.media.MediaCodec
import android.media.MediaFormat
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.view.SurfaceHolder
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.app.databinding.ActivityClientBinding
import io.netty.bootstrap.Bootstrap
import io.netty.channel.ChannelInitializer
import io.netty.channel.SimpleChannelInboundHandler
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.SocketChannel
import io.netty.channel.socket.nio.NioSocketChannel
import io.netty.handler.codec.bytes.ByteArrayDecoder
import io.netty.handler.codec.bytes.ByteArrayEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClientActivity : AppCompatActivity() {
    private lateinit var binding: ActivityClientBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClientBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val serviceInfo = intent.getParcelableExtra<NsdServiceInfo>("serviceInfo")!!


        binding.surface.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                runCatching {
                    val mediaFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, 1080, 1920)
                    val decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                        configure(mediaFormat, holder.surface, null, 0)
                        start()
                    }
                    extracted(serviceInfo, decoder)

                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
            override fun surfaceDestroyed(holder: SurfaceHolder) {}
        })


    }

    inner class BinaryClientHandler(val decoder: MediaCodec) : SimpleChannelInboundHandler<ByteArray>() {
        var mCount = 0L
        override fun channelRead0(ctx: io.netty.channel.ChannelHandlerContext, msg: ByteArray) {
            val buffer = msg
            val size = msg.size

            val inputBuffers = decoder.inputBuffers
            val inputBufferIndex = decoder.dequeueInputBuffer(0)
            if (inputBufferIndex >= 0) {
                val inputBuffer = inputBuffers[inputBufferIndex]
                inputBuffer.clear()
                inputBuffer.put(buffer, 0, size)
                decoder.queueInputBuffer(inputBufferIndex, 0, size, mCount * 1000000 / 1000, 0)
                mCount++
            }
            val bufferInfo = MediaCodec.BufferInfo()
            var outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0)
            while (outputBufferIndex >= 0) {
                decoder.releaseOutputBuffer(outputBufferIndex, true)
                outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0)
            }

        }

        override fun channelActive(ctx: io.netty.channel.ChannelHandlerContext) {
            // 可以在此处发送数据给服务器（如果需要）

        }
    }

    private fun extracted(serviceInfo: NsdServiceInfo, decoder: MediaCodec) {
        lifecycleScope.launch(Dispatchers.IO) {
            val group = NioEventLoopGroup()
            try {
                val bootstrap = Bootstrap()
                bootstrap.group(group)
                    .channel(NioSocketChannel::class.java)
                    .handler(object : ChannelInitializer<SocketChannel>() {
                        override fun initChannel(ch: SocketChannel) {
                            ch.pipeline().addLast(ByteArrayDecoder(), ByteArrayEncoder(), BinaryClientHandler(decoder))
                        }
                    })

                // 连接到服务器
                val host = serviceInfo.host.hostAddress
                val port = serviceInfo.port
                val channelFuture = bootstrap.connect(host, port).sync()
                channelFuture.channel().closeFuture().sync()
            } finally {
                group.shutdownGracefully()
            }
        }
    }
}