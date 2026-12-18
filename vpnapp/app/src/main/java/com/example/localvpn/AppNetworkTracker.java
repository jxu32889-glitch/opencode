package com.example.localvpn;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.TrafficStats;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import java.io.File;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class AppNetworkTracker {
    private static final ConcurrentHashMap<String, AppNetworkInfo> appNetworkInfo = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, String> uidToPackageMap = new ConcurrentHashMap<>();
    private static boolean isTracking = false;
    
    // 应用网络信息
    public static class AppNetworkInfo {
        String packageName;
        String appName;
        long uid;
        long lastPacketTime;
        int packetCount;
        long totalBytes;
        int connectionCount;
        
        public AppNetworkInfo(String packageName, String appName, long uid) {
            this.packageName = packageName;
            this.appName = appName;
            this.uid = uid;
            this.lastPacketTime = System.currentTimeMillis();
        }
        
        public void addPacket(int length) {
            this.packetCount++;
            this.totalBytes += length;
            this.lastPacketTime = System.currentTimeMillis();
        }
        
        public void addConnection() {
            this.connectionCount++;
        }
    }
    
    // 开始追踪
    public static synchronized void start(Context context) {
        if (isTracking) return;
        isTracking = true;
        
        // 初始化包名映射
        buildUidToPackageMap(context);
        
        VpnLogger.log("开始应用网络追踪");
    }
    
    // 停止追踪
    public static synchronized void stop() {
        isTracking = false;
        appNetworkInfo.clear();
        uidToPackageMap.clear();
        VpnLogger.log("停止应用网络追踪");
    }
    
    // 构建UID到包名的映射
    private static void buildUidToPackageMap(Context context) {
        PackageManager pm = context.getPackageManager();
        List<PackageInfo> packages = pm.getInstalledPackages(0);
        
        for (PackageInfo pkg : packages) {
            uidToPackageMap.put(pkg.applicationInfo.uid, pkg.packageName);
        }
    }
    
    // 根据UID获取应用信息
    public static AppNetworkInfo getAppNetworkInfo(int uid) {
        String packageName = uidToPackageMap.get(uid);
        if (packageName == null) {
            // 如果找不到映射，尝试通过反射或其他方式获取
            packageName = getPackageNameByUid(uid);
        }
        
        if (packageName != null) {
            return appNetworkInfo.computeIfAbsent(packageName, 
                pkg -> createAppNetworkInfo(pkg, uid));
        }
        
        return null;
    }
    
    // 创建应用网络信息
    private static AppNetworkInfo createAppNetworkInfo(String packageName, long uid) {
        Context context = VpnLogger.getContext();
        String appName = packageName;
        
        try {
            ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(packageName, 0);
            appName = String.valueOf(context.getPackageManager().getApplicationLabel(appInfo));
        } catch (PackageManager.NameNotFoundException e) {
            Log.e("AppNetworkTracker", "无法获取应用信息: " + packageName, e);
        }
        
        AppNetworkInfo info = new AppNetworkInfo(packageName, appName, uid);
        VpnLogger.log("开始追踪应用: " + appName + " (" + packageName + ")");
        return info;
    }
    
    // 根据UID获取包名（备用方法）
    private static String getPackageNameByUid(int uid) {
        // 这里可以使用更复杂的方法来获取UID对应的包名
        // 简化实现，返回null
        return null;
    }
    
    // 处理网络数据包
    public static synchronized void handlePacket(int uid, int protocol, 
                                               String sourceIp, int sourcePort,
                                               String destIp, int destPort, 
                                               int packetLength) {
        if (!isTracking) return;
        
        AppNetworkInfo info = getAppNetworkInfo(uid);
        if (info != null) {
            info.addPacket(packetLength);
            
            // 记录连接信息
            if (sourcePort > 0 || destPort > 0) {
                info.addConnection();
                NetworkBehaviorMonitor.recordAppConnection(info.packageName, destIp, destPort);
            }
            
            // 记录流量
            NetworkBehaviorMonitor.recordAppTraffic(info.packageName, packetLength);
        }
    }
    
    // 获取应用网络统计
    public static synchronized String getNetworkStats() {
        StringBuilder stats = new StringBuilder();
        stats.append("=== 应用网络统计 ===\n");
        stats.append("追踪状态: ").append(isTracking ? "运行中" : "已停止").append("\n");
        stats.append("追踪应用数: ").append(appNetworkInfo.size()).append("\n\n");
        
        for (AppNetworkInfo info : appNetworkInfo.values()) {
            stats.append(info.appName).append(" (").append(info.packageName).append("):\n");
            stats.append("  UID: ").append(info.uid).append("\n");
            stats.append("  数据包数: ").append(info.packetCount).append("\n");
            stats.append("  传输字节数: ").append(formatBytes(info.totalBytes)).append("\n");
            stats.append("  连接数: ").append(info.connectionCount).append("\n");
            stats.append("  最后活动: ").append(formatTime(System.currentTimeMillis() - info.lastPacketTime)).append("\n\n");
        }
        
        return stats.toString();
    }
    
    // 格式化字节数
    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }
    
    // 格式化时间
    private static String formatTime(long milliseconds) {
        if (milliseconds < 1000) return milliseconds + " ms";
        if (milliseconds < 60 * 1000) return String.format("%.1f s", milliseconds / 1000.0);
        if (milliseconds < 60 * 60 * 1000) return String.format("%.1f min", milliseconds / (60.0 * 1000));
        return String.format("%.1f h", milliseconds / (60.0 * 60 * 1000));
    }
    
    // 清除特定应用的统计
    public static synchronized void clearAppStats(String packageName) {
        AppNetworkInfo info = appNetworkInfo.remove(packageName);
        if (info != null) {
            VpnLogger.log("清除应用统计: " + info.appName);
        }
    }
    
    // 清除所有统计
    public static synchronized void clearAllStats() {
        int count = appNetworkInfo.size();
        appNetworkInfo.clear();
        VpnLogger.log("清除所有应用网络统计，共 " + count + " 个应用");
    }
}