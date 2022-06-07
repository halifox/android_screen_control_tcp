package com.example.sr;

import android.content.Context;
import android.graphics.Bitmap;
import android.hardware.display.DisplayManager;
import android.media.projection.MediaProjection;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.blankj.utilcode.util.ScreenUtils;
import com.example.sr.tool.MediaEncoder;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.Socket;


public class TcpSendActivity extends AppCompatActivity {
    boolean isRuning = false;

    private static final int BIT = 3000000;
    private static final int FPS = 8;//FPS

    private MediaEncoder encoder;
    private BufferedInputStream inputStream;
    private BufferedOutputStream outputStream;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tcp_send);
        new Thread(() -> {
            try {
                Socket socket = new Socket("192.168.137.19", 6111);
                inputStream = new BufferedInputStream(socket.getInputStream());
                outputStream = new BufferedOutputStream(socket.getOutputStream());
                startRecording();
                isRuning = true;
                while (isRuning) {
                    int readSize = inputStream.available();
                    if (readSize < 4) {
                        try {
                            Thread.sleep(10);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * 连接成功后开始录屏
     */
    private void startRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            MediaProjection mediaProjection = MainActivity.mediaProjection;
            if (mediaProjection != null) {
                encoder = new MediaEncoder(mediaProjection, 1080, 1920, ScreenUtils.getScreenDensityDpi())
                        .setVideoBit(BIT)
                        .setVideoFPS(FPS);
            }
        } else {
            DisplayManager displayManager = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
            if (displayManager != null) {
                encoder = new MediaEncoder(displayManager, ScreenUtils.getScreenWidth(), ScreenUtils.getScreenHeight(), ScreenUtils.getScreenDensityDpi())
                        .setVideoBit(BIT)
                        .setVideoFPS(FPS);
            }
        }
        if (encoder != null) {
            encoder.setOnScreenCallBack(new MediaEncoder.OnScreenCallBack() {
                @Override
                public void onScreenInfo(byte[] data) {
                    byte[] content = new byte[data.length + 4];
                    System.arraycopy(intToBytes(data.length), 0, content, 0, 4);
                    System.arraycopy(data, 0, content, 4, data.length);
                    try {
                        outputStream.write(content, 0, content.length);
                        outputStream.flush();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }

                @Override
                public void onCutScreen(Bitmap bitmap) {
                }
            });
            encoder.start();
        }
    }

    @Override
    protected void onDestroy() {
        isRuning = false;
        super.onDestroy();
        if (encoder != null)
            encoder.stopScreen();//关闭截屏

    }


    public static byte[] intToBytes(int value) {
        byte[] byte_src = new byte[4];
        byte_src[3] = (byte) ((value & 0xFF000000) >> 24);
        byte_src[2] = (byte) ((value & 0x00FF0000) >> 16);
        byte_src[1] = (byte) ((value & 0x0000FF00) >> 8);
        byte_src[0] = (byte) ((value & 0x000000FF));
        return byte_src;
    }


}
