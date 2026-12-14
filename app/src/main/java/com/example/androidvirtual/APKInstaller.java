package com.example.androidvirtual;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class APKInstaller {

    private static final String TAG = "APKInstaller";
    private final Context context;
    private final ExecutorService executorService;
    private final File appsDir;
    
    public APKInstaller(Context context) {
        this.context = context;
        this.executorService = Executors.newFixedThreadPool(4);
        this.appsDir = new File(context.getExternalFilesDir("android-virtual"), "apps");
        
        if (!appsDir.exists()) {
            appsDir.mkdirs();
        }
    }
    
    public void installAPK(String apkPath, InstallationCallback callback) {
        executorService.execute(() -> {
            try {
                boolean success = installAPKInternal(apkPath);
                if (success) {
                    callback.onSuccess();
                } else {
                    callback.onFailure("Installation failed");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error installing APK", e);
                callback.onFailure(e.getMessage());
            }
        });
    }
    
    public void installAPKFromAssets(String assetPath, String appName, InstallationCallback callback) {
        executorService.execute(() -> {
            try {
                File apkFile = new File(appsDir, appName + ".apk");
                if (!apkFile.exists()) {
                    copyAssetToStorage(assetPath, apkFile);
                }
                
                boolean success = installAPKInternal(apkFile.getAbsolutePath());
                if (success) {
                    callback.onSuccess();
                } else {
                    callback.onFailure("Installation failed");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error installing APK from assets", e);
                callback.onFailure(e.getMessage());
            }
        });
    }
    
    private boolean installAPKInternal(String apkPath) {
        try {
            File apkFile = new File(apkPath);
            if (!apkFile.exists()) {
                Log.e(TAG, "APK file not found: " + apkPath);
                return false;
            }
            
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.fromFile(apkFile), "application/vnd.android.package-archive");
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            
            // 对于Android 7.0及以上版本，需要授予文件读取权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error installing APK", e);
            return false;
        }
    }
    
    public void uninstallAPK(String packageName, UninstallationCallback callback) {
        executorService.execute(() -> {
            try {
                Intent intent = new Intent(Intent.ACTION_DELETE);
                intent.setData(Uri.parse("package:" + packageName));
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                
                context.startActivity(intent);
                callback.onSuccess();
            } catch (Exception e) {
                Log.e(TAG, "Error uninstalling APK", e);
                callback.onFailure(e.getMessage());
            }
        });
    }
    
    public boolean isAppInstalled(String packageName) {
        try {
            PackageManager pm = context.getPackageManager();
            pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
    
    public void extractPreinstalledApps() {
        try {
            // 提取预装应用
            extractApp("terminal", "com.example.terminal");
            extractApp("filemanager", "com.example.filemanager");
            extractApp("browser", "com.example.browser");
        } catch (IOException e) {
            Log.e(TAG, "Error extracting preinstalled apps", e);
        }
    }
    
    private void extractApp(String appName, String packageName) throws IOException {
        File apkFile = new File(appsDir, appName + ".apk");
        if (!apkFile.exists()) {
            String assetPath = "apps/" + appName + ".apk";
            copyAssetToStorage(assetPath, apkFile);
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
    
    public interface InstallationCallback {
        void onSuccess();
        void onFailure(String error);
    }
    
    public interface UninstallationCallback {
        void onSuccess();
        void onFailure(String error);
    }
}