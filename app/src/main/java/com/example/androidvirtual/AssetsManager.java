package com.example.androidvirtual;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class AssetsManager {

    private static final String TAG = "AssetsManager";
    private final Context context;
    private final File assetsDir;
    
    public AssetsManager(Context context) {
        this.context = context;
        this.assetsDir = new File(context.getFilesDir(), "assets");
        ensureAssetsDirExists();
    }
    
    private void ensureAssetsDirExists() {
        if (!assetsDir.exists()) {
            assetsDir.mkdirs();
        }
    }
    
    public void extractQEMU() throws IOException {
        File qemuBinary = new File(assetsDir, "qemu-system-arm");
        if (!qemuBinary.exists()) {
            Log.i(TAG, "Extracting QEMU binary...");
            copyAssetToStorage("qemu/qemu-system-arm", qemuBinary);
            // 设置可执行权限
            qemuBinary.setExecutable(true, false);
            Log.i(TAG, "QEMU binary extracted successfully");
        }
    }
    
    public void extractKernel() throws IOException {
        File kernelFile = new File(assetsDir, "kernel-qemu");
        if (!kernelFile.exists()) {
            Log.i(TAG, "Extracting kernel image...");
            copyAssetToStorage("kernel/kernel-qemu", kernelFile);
            Log.i(TAG, "Kernel image extracted successfully");
        }
    }
    
    public void extractSystemImage() throws IOException {
        File systemImage = new File(assetsDir, "system.img");
        if (!systemImage.exists()) {
            Log.i(TAG, "Extracting system image...");
            copyAssetToStorage("system/system.img", systemImage);
            Log.i(TAG, "System image extracted successfully");
        }
    }
    
    public void extractRootTools() throws IOException {
        // 提取su二进制文件
        File suBinary = new File(assetsDir, "su");
        if (!suBinary.exists()) {
            Log.i(TAG, "Extracting su binary...");
            copyAssetToStorage("root/su", suBinary);
            suBinary.setExecutable(true, false);
            Log.i(TAG, "su binary extracted successfully");
        }
        
        // 提取busybox
        File busybox = new File(assetsDir, "busybox");
        if (!busybox.exists()) {
            Log.i(TAG, "Extracting busybox...");
            copyAssetToStorage("root/busybox", busybox);
            busybox.setExecutable(true, false);
            Log.i(TAG, "busybox extracted successfully");
        }
    }
    
    public void extractAppStoreApps() throws IOException {
        // 提取应用商店的基础应用
        File appsDir = new File(assetsDir, "apps");
        if (!appsDir.exists()) {
            appsDir.mkdirs();
        }
        
        // 提取终端应用
        File terminalApk = new File(appsDir, "terminal.apk");
        if (!terminalApk.exists()) {
            Log.i(TAG, "Extracting terminal app...");
            copyAssetToStorage("apps/terminal.apk", terminalApk);
            Log.i(TAG, "Terminal app extracted successfully");
        }
        
        // 提取文件管理器
        File fileManagerApk = new File(appsDir, "filemanager.apk");
        if (!fileManagerApk.exists()) {
            Log.i(TAG, "Extracting file manager app...");
            copyAssetToStorage("apps/filemanager.apk", fileManagerApk);
            Log.i(TAG, "File manager app extracted successfully");
        }
        
        // 提取浏览器
        File browserApk = new File(appsDir, "browser.apk");
        if (!browserApk.exists()) {
            Log.i(TAG, "Extracting browser app...");
            copyAssetToStorage("apps/browser.apk", browserApk);
            Log.i(TAG, "Browser app extracted successfully");
        }
    }
    
    private void copyAssetToStorage(String assetPath, File destFile) throws IOException {
        try (InputStream in = context.getAssets().open(assetPath);
             OutputStream out = new FileOutputStream(destFile)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }
    
    public File getAssetsDir() {
        return assetsDir;
    }
    
    public File getQEMUBinary() {
        return new File(assetsDir, "qemu-system-arm");
    }
    
    public File getKernelFile() {
        return new File(assetsDir, "kernel-qemu");
    }
    
    public File getSystemImage() {
        return new File(assetsDir, "system.img");
    }
    
    public File getSuBinary() {
        return new File(assetsDir, "su");
    }
    
    public File getBusybox() {
        return new File(assetsDir, "busybox");
    }
    
    public File getAppsDir() {
        return new File(assetsDir, "apps");
    }
    
    public boolean areAssetsExtracted() {
        File qemuBinary = getQEMUBinary();
        File kernelFile = getKernelFile();
        File systemImage = getSystemImage();
        File suBinary = getSuBinary();
        File busybox = getBusybox();
        
        return qemuBinary.exists() && kernelFile.exists() && 
               systemImage.exists() && suBinary.exists() && busybox.exists();
    }
}