package com.example.sr;

import android.app.Activity;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.os.Bundle;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.io.BufferedInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;

public class PlayerActivity extends Activity {

    private BufferedInputStream dataInputStream;
    private MediaCodec decoder;
    private int TIME_INTERNAL = 1000;
    private int mCount = 0;
    private boolean isStart = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);
        SurfaceView surfaceview_play = ((SurfaceView) findViewById(R.id.surfaceview_play));
        surfaceview_play.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                initMediaDecoder(holder.getSurface());
                new Thread(() -> {
                    try {
                        ServerSocket serverSocket = new ServerSocket(6111);
                        Socket clientSocket = serverSocket.accept();
                        dataInputStream = new BufferedInputStream(clientSocket.getInputStream());
                        while (isStart) {
                            int readsize = dataInputStream.available();
                            int ret = 0;
                            if (readsize < 4) {
                                try {
                                    Thread.sleep(10);
                                } catch (InterruptedException e) {
                                    e.printStackTrace();
                                }
                                continue;
                            }
                            byte[] tmpArray = new byte[4];
                            do {
                                ret += dataInputStream.read(tmpArray, ret, 4 - ret);
                            } while (ret < 4);
                            paseTeacherMessage(tmpArray);
                        }
                        if (dataInputStream != null)
                            dataInputStream.close();
                        if (clientSocket != null)
                            clientSocket.close();
                        if (serverSocket != null)
                            serverSocket.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }).start();
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
            }

        });
    }


    private void paseTeacherMessage(byte[] data) {
        int size = bytesToInt(data, 0);//帧大小
        byte[] tmpArray = new byte[size];
        int ret = 0;
        try {
            do {
                ret += dataInputStream.read(tmpArray, ret, size - ret);
            } while (ret < size);
            onFrame(tmpArray);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static int bytesToInt(byte[] ary, int offset) {
        int value;
        value = (int) ((ary[offset] & 0xFF)
                | ((ary[offset + 1] << 8) & 0xFF00)
                | ((ary[offset + 2] << 16) & 0xFF0000)
                | ((ary[offset + 3] << 24) & 0xFF000000));
        return value;
    }


    public void onFrame(byte[] buf) {
        ByteBuffer[] inputBuffers = decoder.getInputBuffers();
        int inputBufferIndex = decoder.dequeueInputBuffer(0);
        if (inputBufferIndex >= 0) {
            ByteBuffer inputBuffer = inputBuffers[inputBufferIndex];
            inputBuffer.clear();
            inputBuffer.put(buf, 0, buf.length);
            decoder.queueInputBuffer(inputBufferIndex, 0, buf.length, mCount * 1000000 / TIME_INTERNAL, 0);
            mCount++;
        }

        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
        int outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0);
        while (outputBufferIndex >= 0) {
            decoder.releaseOutputBuffer(outputBufferIndex, true);
            outputBufferIndex = decoder.dequeueOutputBuffer(bufferInfo, 0);
        }
    }

    private void initMediaDecoder(Surface surface) {
        MediaFormat mediaFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, 1080, 1920);
        try {
            decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
            decoder.configure(mediaFormat, surface, null, 0);
            decoder.start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isStart = false;
    }
}
