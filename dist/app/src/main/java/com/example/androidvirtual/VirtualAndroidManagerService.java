package com.example.androidvirtual;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.Process;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

public class VirtualAndroidManagerService extends Service {

    private static final String TAG = "VirtualAndroidManagerService";
    private VirtualAndroidManager virtualAndroidManager;
    private Process qemuProcess;
    private Thread qemuMonitorThread;
    private boolean isRunning = false;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "VirtualAndroidManagerService created");
        virtualAndroidManager = new VirtualAndroidManager(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null && "START_VIRTUAL".equals(intent.getAction())) {
            startVirtualAndroid();
        }
        return START_NOT_STICKY;
    }

    private void startVirtualAndroid() {
        if (isRunning) {
            Log.w(TAG, "Virtual Android is already running");
            return;
        }

        new Thread(() -> {
            try {
                Log.i(TAG, "Starting virtual Android environment...");
                boolean success = virtualAndroidManager.start();
                
                if (success) {
                    isRunning = true;
                    Log.i(TAG, "Virtual Android environment started successfully");
                } else {
                    Log.e(TAG, "Failed to start virtual Android environment");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error starting virtual Android", e);
            }
        }).start();
    }

    private void startMonitoring() {
        // 启动QEMU输出监控
        qemuMonitorThread = new Thread(() -> {
            try {
                if (qemuProcess != null) {
                    InputStream inputStream = qemuProcess.getInputStream();
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        String output = new String(buffer, 0, bytesRead);
                        Log.d(TAG, "QEMU Output: " + output);
                        // 可以在这里添加实时日志显示到UI
                    }
                }
            } catch (IOException e) {
                Log.e(TAG, "Error reading QEMU output", e);
            }
        });
        qemuMonitorThread.start();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopVirtualAndroid();
        Log.i(TAG, "VirtualAndroidManagerService destroyed");
    }

    private void stopVirtualAndroid() {
        if (qemuProcess != null) {
            try {
                qemuProcess.destroy();
                qemuProcess.waitFor();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping virtual Android", e);
            }
        }
        isRunning = false;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return new VirtualAndroidManagerBinder();
    }

    public class VirtualAndroidManagerBinder extends android.os.Binder {
        public VirtualAndroidManagerService getService() {
            return VirtualAndroidManagerService.this;
        }
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void stop() {
        stopSelf();
    }