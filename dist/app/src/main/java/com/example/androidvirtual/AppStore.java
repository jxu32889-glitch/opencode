package com.example.androidvirtual;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppStore {

    private static final String TAG = "AppStore";
    private final Context context;
    private final File downloadsDir;
    private final ExecutorService executorService;
    private final APKInstaller apkInstaller;
    private final List<AppInfo> installedApps = new ArrayList<>();
    private final List<AppInfo> availableApps = new ArrayList<>();

    public AppStore(Context context) {
        this.context = context;
        this.downloadsDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "android-virtual");
        this.executorService = Executors.newFixedThreadPool(4);
        this.apkInstaller = new APKInstaller(context);
        
        // 创建下载目录
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs();
        }
        
        // 初始化可用应用列表
        initializeAvailableApps();
        
        // 提取预装应用
        apkInstaller.extractPreinstalledApps();
    }

    private void initializeAvailableApps() {
        // 添加一些基础应用
        availableApps.add(new AppInfo("terminal", "Terminal", "com.example.terminal", "1.0", "A terminal emulator for Android Virtual Machine"));
        availableApps.add(new AppInfo("browser", "Web Browser", "com.example.browser", "1.0", "A web browser for Android Virtual Machine"));
        availableApps.add(new AppInfo("filemanager", "File Manager", "com.example.filemanager", "1.0", "A file manager for Android Virtual Machine"));
        availableApps.add(new AppInfo("settings", "Settings", "com.example.settings", "1.0", "System settings for Android Virtual Machine"));
        availableApps.add(new AppInfo("playstore", "Play Store", "com.example.playstore", "1.0", "Google Play Store for Android Virtual Machine"));
    }

    public List<AppInfo> getAvailableApps() {
        return new ArrayList<>(availableApps);
    }

    public List<AppInfo> getInstalledApps() {
        return new ArrayList<>(installedApps);
    }

    public void installApp(AppInfo appInfo) {
        executorService.execute(() -> {
            try {
                // 检查是否已安装
                if (isAppInstalled(appInfo.packageName)) {
                    runOnUiThread(() -> Toast.makeText(context, "App already installed", Toast.LENGTH_SHORT).show());
                    return;
                }

                // 下载APK
                File apkFile = downloadApk(appInfo);
                if (apkFile == null) {
                    runOnUiThread(() -> Toast.makeText(context, "Failed to download app", Toast.LENGTH_SHORT).show());
                    return;
                }

                // 安装APK
                boolean installed = installApk(apkFile, appInfo);
                if (installed) {
                    installedApps.add(appInfo);
                    runOnUiThread(() -> Toast.makeText(context, "App installed successfully", Toast.LENGTH_SHORT).show());
                } else {
                    runOnUiThread(() -> Toast.makeText(context, "Failed to install app", Toast.LENGTH_SHORT).show());
                }

                // 清理下载文件
                apkFile.delete();

            } catch (Exception e) {
                Log.e(TAG, "Error installing app", e);
                runOnUiThread(() -> Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    public void uninstallApp(AppInfo appInfo) {
        executorService.execute(() -> {
            try {
                // 检查是否已安装
                if (!isAppInstalled(appInfo.packageName)) {
                    runOnUiThread(() -> Toast.makeText(context, "App not installed", Toast.LENGTH_SHORT).show());
                    return;
                }

                // 卸载APK
                boolean uninstalled = uninstallApk(appInfo);
                if (uninstalled) {
                    installedApps.remove(appInfo);
                    runOnUiThread(() -> Toast.makeText(context, "App uninstalled successfully", Toast.LENGTH_SHORT).show());
                } else {
                    runOnUiThread(() -> Toast.makeText(context, "Failed to uninstall app", Toast.LENGTH_SHORT).show());
                }

            } catch (Exception e) {
                Log.e(TAG, "Error uninstalling app", e);
                runOnUiThread(() -> Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    public void updateApp(AppInfo appInfo) {
        executorService.execute(() -> {
            try {
                // 检查是否已安装
                if (!isAppInstalled(appInfo.packageName)) {
                    runOnUiThread(() -> Toast.makeText(context, "App not installed", Toast.LENGTH_SHORT).show());
                    return;
                }

                // 下载新版本APK
                File apkFile = downloadApk(appInfo);
                if (apkFile == null) {
                    runOnUiThread(() -> Toast.makeText(context, "Failed to download app", Toast.LENGTH_SHORT).show());
                    return;
                }

                // 卸载旧版本
                uninstallApk(appInfo);

                // 安装新版本
                boolean installed = installApk(apkFile, appInfo);
                if (installed) {
                    // 更新已安装应用列表
                    for (int i = 0; i < installedApps.size(); i++) {
                        if (installedApps.get(i).packageName.equals(appInfo.packageName)) {
                            installedApps.set(i, appInfo);
                            break;
                        }
                    }
                    runOnUiThread(() -> Toast.makeText(context, "App updated successfully", Toast.LENGTH_SHORT).show());
                } else {
                    runOnUiThread(() -> Toast.makeText(context, "Failed to update app", Toast.LENGTH_SHORT).show());
                }

                // 清理下载文件
                apkFile.delete();

            } catch (Exception e) {
                Log.e(TAG, "Error updating app", e);
                runOnUiThread(() -> Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private File downloadApk(AppInfo appInfo) throws IOException {
        // 创建下载文件
        File apkFile = new File(downloadsDir, appInfo.packageName + ".apk");
        
        // 这里应该从实际的应用商店下载APK
        // 为了演示，我们创建一个空的APK文件
        try (OutputStream out = new FileOutputStream(apkFile)) {
            // 写入一些模拟的APK数据
            String mockApkContent = "This is a mock APK file for " + appInfo.name;
            out.write(mockApkContent.getBytes());
        }
        
        return apkFile;
    }

    private boolean installApk(File apkFile, AppInfo appInfo) {
        try {
            // 使用Intent安装APK
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(FileProvider.getUriForFile(context, 
                context.getApplicationContext().getPackageName() + ".fileprovider", apkFile));
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error installing APK", e);
            return false;
        }
    }

    private boolean uninstallApk(AppInfo appInfo) {
        try {
            // 使用Intent卸载APK
            Intent intent = new Intent(Intent.ACTION_DELETE);
            intent.setData(Uri.parse("package:" + appInfo.packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error uninstalling APK", e);
            return false;
        }
    }

    private boolean isAppInstalled(String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void searchApps(String query) {
        executorService.execute(() -> {
            List<AppInfo> results = new ArrayList<>();
            
            for (AppInfo app : availableApps) {
                if (app.name.toLowerCase().contains(query.toLowerCase()) || 
                    app.packageName.toLowerCase().contains(query.toLowerCase()) ||
                    app.description.toLowerCase().contains(query.toLowerCase())) {
                    results.add(app);
                }
            }
            
            runOnUiThread(() -> {
                // 返回搜索结果
                // 这里可以通过回调接口返回结果
                Toast.makeText(context, "Found " + results.size() + " apps", Toast.LENGTH_SHORT).show();
            });
        });
    }

    public void refreshAppList() {
        executorService.execute(() -> {
            // 获取已安装应用列表
            List<AppInfo> currentInstalled = new ArrayList<>();
            for (AppInfo app : availableApps) {
                if (isAppInstalled(app.packageName)) {
                    currentInstalled.add(app);
                }
            }
            
            // 更新已安装应用列表
            installedApps.clear();
            installedApps.addAll(currentInstalled);
            
            runOnUiThread(() -> {
                // 通知UI更新
                Toast.makeText(context, "App list refreshed", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void runOnUiThread(Runnable runnable) {
        if (context instanceof android.app.Activity) {
            ((android.app.Activity) context).runOnUiThread(runnable);
        } else {
            runnable.run();
        }
    }

    public void shutdown() {
        executorService.shutdown();
    }

    // 应用信息类
    public static class AppInfo {
        public final String id;
        public final String name;
        public final String packageName;
        public final String version;
        public final String description;
        public final long size;
        public final String iconUrl;
        public final double rating;
        public final int downloads;

        public AppInfo(String id, String name, String packageName, String version, String description) {
            this.id = id;
            this.name = name;
            this.packageName = packageName;
            this.version = version;
            this.description = description;
            this.size = 0; // 实际应用中应该从服务器获取
            this.iconUrl = "";
            this.rating = 0.0;
            this.downloads = 0;
        }

        public AppInfo(String id, String name, String packageName, String version, String description, 
                      long size, String iconUrl, double rating, int downloads) {
            this.id = id;
            this.name = name;
            this.packageName = packageName;
            this.version = version;
            this.description = description;
            this.size = size;
            this.iconUrl = iconUrl;
            this.rating = rating;
            this.downloads = downloads;
        }
    }
}