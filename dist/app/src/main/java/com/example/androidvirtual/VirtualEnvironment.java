package com.example.androidvirtual;

import android.content.Context;
import android.os.Environment;
import android.util.Log;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class VirtualEnvironment {

    private static final String TAG = "VirtualEnvironment";
    private final Context context;
    private final VirtualAndroidManager virtualAndroidManager;
    private final RootManager rootManager;
    private final AppStore appStore;
    private final SystemTools systemTools;
    private final NetworkManager networkManager;
    private final Map<String, Object> environmentState;
    private boolean isRunning = false;
    
    public VirtualEnvironment(Context context) {
        this.context = context;
        this.virtualAndroidManager = new VirtualAndroidManager(context);
        this.rootManager = new RootManager(context);
        this.appStore = new AppStore(context);
        this.systemTools = new SystemTools(context);
        this.networkManager = new NetworkManager(context);
        this.environmentState = new HashMap<>();
    }
    
    public void start() {
        if (isRunning) {
            Log.w(TAG, "Virtual environment is already running");
            return;
        }
        
        try {
            Log.i(TAG, "Starting virtual environment...");
            
            // 1. 初始化虚拟Android环境
            virtualAndroidManager.initialize();
            
            // 2. 设置root权限
            rootManager.setupRootEnvironment();
            
            // 3. 启动虚拟Android
            boolean success = virtualAndroidManager.start();
            
            if (success) {
                isRunning = true;
                environmentState.put("status", "running");
                environmentState.put("start_time", System.currentTimeMillis());
                environmentState.put("ip_address", networkManager.getIpAddress());
                environmentState.put("mac_address", networkManager.getMacAddress());
                
                Log.i(TAG, "Virtual environment started successfully");
            } else {
                Log.e(TAG, "Failed to start virtual environment");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error starting virtual environment", e);
        }
    }
    
    public void stop() {
        if (!isRunning) {
            Log.w(TAG, "Virtual environment is not running");
            return;
        }
        
        try {
            Log.i(TAG, "Stopping virtual environment...");
            
            // 1. 停止虚拟Android
            virtualAndroidManager.stop();
            
            // 2. 清理资源
            cleanupResources();
            
            isRunning = false;
            environmentState.put("status", "stopped");
            environmentState.put("stop_time", System.currentTimeMillis());
            
            Log.i(TAG, "Virtual environment stopped successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error stopping virtual environment", e);
        }
    }
    
    public void restart() {
        if (isRunning) {
            stop();
        }
        start();
    }
    
    public boolean isRunning() {
        return isRunning;
    }
    
    public Map<String, Object> getEnvironmentState() {
        // 更新当前状态
        environmentState.put("is_running", isRunning);
        environmentState.put("network_available", networkManager.isNetworkAvailable());
        environmentState.put("wifi_enabled", networkManager.isWifiEnabled());
        environmentState.put("ip_address", networkManager.getIpAddress());
        environmentState.put("mac_address", networkManager.getMacAddress());
        
        return new HashMap<>(environmentState);
    }
    
    public void installApp(String packageName) {
        if (!isRunning) {
            Log.w(TAG, "Cannot install app: virtual environment is not running");
            return;
        }
        
        try {
            AppStore.AppInfo appInfo = appStore.getAvailableApps().stream()
                .filter(app -> app.packageName.equals(packageName))
                .findFirst()
                .orElse(null);
            
            if (appInfo != null) {
                appStore.installApp(appInfo, new AppStore.InstallationCallback() {
                    @Override
                    public void onSuccess() {
                        Log.i(TAG, "App installed successfully: " + packageName);
                    }
                    
                    @Override
                    public void onFailure(String error) {
                        Log.e(TAG, "Failed to install app: " + packageName + ", error: " + error);
                    }
                });
            } else {
                Log.e(TAG, "App not found: " + packageName);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error installing app", e);
        }
    }
    
    public void uninstallApp(String packageName) {
        if (!isRunning) {
            Log.w(TAG, "Cannot uninstall app: virtual environment is not running");
            return;
        }
        
        try {
            AppStore.AppInfo appInfo = appStore.getAvailableApps().stream()
                .filter(app -> app.packageName.equals(packageName))
                .findFirst()
                .orElse(null);
            
            if (appInfo != null) {
                appStore.uninstallApp(appInfo);
                Log.i(TAG, "App uninstalled successfully: " + packageName);
            } else {
                Log.e(TAG, "App not found: " + packageName);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error uninstalling app", e);
        }
    }
    
    public void updateApp(String packageName) {
        if (!isRunning) {
            Log.w(TAG, "Cannot update app: virtual environment is not running");
            return;
        }
        
        try {
            AppStore.AppInfo appInfo = appStore.getAvailableApps().stream()
                .filter(app -> app.packageName.equals(packageName))
                .findFirst()
                .orElse(null);
            
            if (appInfo != null) {
                appStore.updateApp(appInfo);
                Log.i(TAG, "App updated successfully: " + packageName);
            } else {
                Log.e(TAG, "App not found: " + packageName);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error updating app", e);
        }
    }
    
    public void executeCommand(String command) {
        if (!isRunning) {
            Log.w(TAG, "Cannot execute command: virtual environment is not running");
            return;
        }
        
        try {
            // 在虚拟环境中执行命令
            ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", command);
            pb.directory(new File(virtualAndroidManager.getContainerPath()));
            
            Process process = pb.start();
            int exitCode = process.waitFor();
            
            Log.i(TAG, "Command executed: " + command + ", exit code: " + exitCode);
        } catch (Exception e) {
            Log.e(TAG, "Error executing command", e);
        }
    }
    
    public void mountStorage(String sourcePath, String targetPath) {
        if (!isRunning) {
            Log.w(TAG, "Cannot mount storage: virtual environment is not running");
            return;
        }
        
        try {
            // 挂载存储设备
            String mountCommand = "mount -o bind " + sourcePath + " " + targetPath;
            executeCommand(mountCommand);
            
            Log.i(TAG, "Storage mounted: " + sourcePath + " -> " + targetPath);
        } catch (Exception e) {
            Log.e(TAG, "Error mounting storage", e);
        }
    }
    
    public void umountStorage(String targetPath) {
        if (!isRunning) {
            Log.w(TAG, "Cannot unmount storage: virtual environment is not running");
            return;
        }
        
        try {
            // 卸载存储设备
            String umountCommand = "umount " + targetPath;
            executeCommand(umountCommand);
            
            Log.i(TAG, "Storage unmounted: " + targetPath);
        } catch (Exception e) {
            Log.e(TAG, "Error unmounting storage", e);
        }
    }
    
    public void backupEnvironment(String backupPath) {
        if (!isRunning) {
            Log.w(TAG, "Cannot backup environment: virtual environment is not running");
            return;
        }
        
        try {
            // 创建备份
            File backupDir = new File(backupPath);
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }
            
            // 备份容器目录
            String backupCommand = "tar -czf " + backupPath + "/virtual_env_backup.tar.gz " + 
                                  virtualAndroidManager.getContainerPath();
            executeCommand(backupCommand);
            
            Log.i(TAG, "Environment backed up to: " + backupPath);
        } catch (Exception e) {
            Log.e(TAG, "Error backing up environment", e);
        }
    }
    
    public void restoreEnvironment(String backupPath) {
        if (isRunning) {
            Log.w(TAG, "Cannot restore environment: virtual environment is running");
            return;
        }
        
        try {
            // 恢复备份
            String restoreCommand = "tar -xzf " + backupPath + "/virtual_env_backup.tar.gz -C " + 
                                  virtualAndroidManager.getContainerPath().replace("/android-container", "");
            executeCommand(restoreCommand);
            
            Log.i(TAG, "Environment restored from: " + backupPath);
        } catch (Exception e) {
            Log.e(TAG, "Error restoring environment", e);
        }
    }
    
    private void cleanupResources() {
        try {
            // 清理临时文件
            File tempDir = new File(context.getCacheDir(), "virtual_env");
            if (tempDir.exists()) {
                deleteDirectory(tempDir);
            }
            
            // 清理日志文件
            File logDir = new File(context.getFilesDir(), "logs");
            if (logDir.exists()) {
                deleteDirectory(logDir);
            }
            
            Log.i(TAG, "Resources cleaned up");
        } catch (Exception e) {
            Log.e(TAG, "Error cleaning up resources", e);
        }
    }
    
    private void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }
    
    public VirtualAndroidManager getVirtualAndroidManager() {
        return virtualAndroidManager;
    }
    
    public RootManager getRootManager() {
        return rootManager;
    }
    
    public AppStore getAppStore() {
        return appStore;
    }
    
    public SystemTools getSystemTools() {
        return systemTools;
    }
    
    public NetworkManager getNetworkManager() {
        return networkManager;
    }
}