package com.example.localvpn;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class NetworkBehaviorMonitor {
    private static final ConcurrentHashMap<String, AppBehaviorStats> appStats = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Long> lastConnectionTime = new ConcurrentHashMap<>();
    private static final AtomicInteger totalConnections = new AtomicInteger(0);
    private static final AtomicLong totalBytes = new AtomicLong(0);
    private static volatile boolean isMonitoring = false;
    private static Handler handler = new Handler(Looper.getMainLooper());
    
    // 应用行为统计
    private static class AppBehaviorStats {
        String packageName;
        String appName;
        long uid;
        long lastPacketTime;
        int packetCount;
        long totalBytes;
        int connectionCount;
        int suspiciousCount;
        long lastAlertTime;
        
        public AppBehaviorStats(String packageName, String appName, long uid) {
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
        
        public void addSuspiciousActivity() {
            this.suspiciousCount++;
        }
    }
    
    // 开始监控
    public static synchronized void start(Context context) {
        if (isMonitoring) return;
        isMonitoring = true;
        VpnLogger.log("开始网络行为监控");
        
        // 启动监控线程
        new Thread(() -> {
            while (isMonitoring) {
                try {
                    analyzeBehavior(context);
                    Thread.sleep(5000); // 每5秒分析一次
                } catch (InterruptedException e) {
                    break;
                }
            }
        }, "network-monitor").start();
    }
    
    // 停止监控
    public static synchronized void stop() {
        isMonitoring = false;
        appStats.clear();
        lastConnectionTime.clear();
        totalConnections.set(0);
        totalBytes.set(0);
        VpnLogger.log("停止网络行为监控");
    }
    
    // 记录应用连接
    public static synchronized void recordAppConnection(String packageName, String destIp, int destPort) {
        if (!isMonitoring || packageName == null) return;
        
        long now = System.currentTimeMillis();
        totalConnections.incrementAndGet();
        
        // 更新连接时间
        lastConnectionTime.put(packageName, now);
        
        // 获取或创建应用统计
        AppBehaviorStats stats = appStats.computeIfAbsent(packageName, 
            pkg -> createAppBehaviorStats(pkg));
        
        stats.addConnection();
        
        // 检查异常行为
        checkAnomalousBehavior(packageName, destIp, destPort, stats);
    }
    
    // 记录应用流量
    public static synchronized void recordAppTraffic(String packageName, int bytes) {
        if (!isMonitoring || packageName == null) return;
        
        totalBytes.addAndGet(bytes);
        
        AppBehaviorStats stats = appStats.get(packageName);
        if (stats != null) {
            stats.addPacket(bytes);
        }
    }
    
    // 创建应用行为统计
    private static AppBehaviorStats createAppBehaviorStats(String packageName) {
        Context context = VpnLogger.getContext();
        String appName = packageName;
        long uid = -1;
        
        try {
            // 获取应用UID
            android.content.pm.ApplicationInfo appInfo = context.getPackageManager()
                .getApplicationInfo(packageName, 0);
            appName = String.valueOf(context.getPackageManager().getApplicationLabel(appInfo));
            uid = appInfo.uid;
        } catch (Exception e) {
            Log.e("NetworkBehaviorMonitor", "无法获取应用信息: " + packageName, e);
        }
        
        AppBehaviorStats stats = new AppBehaviorStats(packageName, appName, uid);
        VpnLogger.log("开始监控应用行为: " + appName + " (" + packageName + ")");
        return stats;
    }
    
    // 分析异常行为
    private static synchronized void analyzeBehavior(Context context) {
        long now = System.currentTimeMillis();
        long oneMinuteAgo = now - 60 * 1000;
        
        for (Map.Entry<String, AppBehaviorStats> entry : appStats.entrySet()) {
            String packageName = entry.getKey();
            AppBehaviorStats stats = entry.getValue();
            
            // 检查1：短时间大量连接（1分钟内超过50次）
            if (stats.connectionCount > 50 && (now - stats.lastAlertTime) > 30000) {
                showAlert(context, packageName, 
                    "检测到应用在短时间内发起了大量连接（" + stats.connectionCount + "次），疑似扫描行为");
                stats.addSuspiciousActivity();
                stats.lastAlertTime = now;
            }
            
            // 检查2：大量数据传输（1分钟内超过1MB）
            if (stats.totalBytes > 1 * 1024 * 1024 && (now - stats.lastAlertTime) > 60000) {
                showAlert(context, packageName,
                    "检测到应用大量传输数据（" + formatBytes(stats.totalBytes) + "），疑似数据外传");
                stats.addSuspiciousActivity();
                stats.lastAlertTime = now;
            }
            
            // 检查3：持续高频连接
            if (stats.connectionCount > 100 && stats.suspiciousCount > 5) {
                showAlert(context, packageName,
                    "应用持续高频连接网络，建议重点关注");
                stats.lastAlertTime = now;
            }
        }
        
        // 输出总体统计
        if (totalConnections.get() > 0) {
            VpnLogger.log("网络监控统计: 总连接数=" + totalConnections.get() + 
                ", 总流量=" + formatBytes(totalBytes.get()) + 
                ", 监控应用数=" + appStats.size());
        }
    }
    
    // 检查单个连接的异常
    private static synchronized void checkAnomalousBehavior(String packageName, String destIp, 
                                                          int destPort, AppBehaviorStats stats) {
        
        // 检查陌生IP连接
        if (isSuspiciousIp(destIp)) {
            showAlert(packageName, 
                "连接到陌生外部IP: " + destIp + ":" + destPort);
            stats.addSuspiciousActivity();
        }
        
        // 检查高危端口
        if (isSuspiciousPort(destPort)) {
            showAlert(packageName,
                "访问高危端口: " + destPort);
            stats.addSuspiciousActivity();
        }
        
        // 检查连接频率
        Long lastTime = lastConnectionTime.get(packageName);
        if (lastTime != null && (System.currentTimeMillis() - lastTime) < 500) { // 500ms内多次连接
            showAlert(packageName,
                "连接频率过高，疑似扫描行为");
            stats.addSuspiciousActivity();
        }
    }
    
    // 显示警告
    private static void showAlert(Context context, String packageName, String message) {
        VpnLogger.log("⚠️ 网络风险警告 - " + packageName + ": " + message);
        
        // 在主线程显示Toast
        handler.post(() -> {
            String appName = getAppName(context, packageName);
            Toast.makeText(context, 
                "⚠️ " + appName + "\n" + message, 
                Toast.LENGTH_LONG).show();
        });
    }
    
    // 显示警告（无Context）
    private static void showAlert(String packageName, String message) {
        VpnLogger.log("⚠️ 网络风险警告 - " + packageName + ": " + message);
    }
    
    // 获取应用名称
    private static String getAppName(Context context, String packageName) {
        try {
            android.content.pm.ApplicationInfo info = context.getPackageManager()
                .getApplicationInfo(packageName, 0);
            return String.valueOf(context.getPackageManager().getApplicationLabel(info));
        } catch (Exception e) {
            return packageName;
        }
    }
    
    // 判断是否为可疑IP
    private static boolean isSuspiciousIp(String ip) {
        // 简化实现：检查是否为私有IP
        return !ip.startsWith("10.") && !ip.startsWith("192.168.") && 
               !ip.startsWith("172.") && !ip.equals("127.0.0.1");
    }
    
    // 判断是否为可疑端口
    private static boolean isSuspiciousPort(int port) {
        // 常见高危端口
        return port == 23 || port == 135 || port == 139 || port == 445 || 
               port == 1433 || port == 1521 || port == 3306 || port == 3389 ||
               port == 5432 || port == 6379 || port == 8080 || port == 8443;
    }
    
    // 格式化字节数
    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }
    
    // 获取监控统计报告
    public static synchronized String getStatsReport() {
        StringBuilder report = new StringBuilder();
        report.append("=== 网络行为监控统计 ===\n");
        report.append("监控状态: ").append(isMonitoring ? "运行中" : "已停止").append("\n");
        report.append("监控应用数: ").append(appStats.size()).append("\n");
        report.append("总连接数: ").append(totalConnections.get()).append("\n");
        report.append("总流量: ").append(formatBytes(totalBytes.get())).append("\n\n");
        
        for (AppBehaviorStats stats : appStats.values()) {
            report.append(stats.appName).append(" (").append(stats.packageName).append("):\n");
            report.append("  UID: ").append(stats.uid).append("\n");
            report.append("  连接次数: ").append(stats.connectionCount).append("\n");
            report.append("  传输数据: ").append(formatBytes(stats.totalBytes)).append("\n");
            report.append("  可疑行为: ").append(stats.suspiciousCount).append("\n");
            report.append("  最后活动: ").append(formatTime(System.currentTimeMillis() - stats.lastPacketTime)).append("\n\n");
        }
        
        return report.toString();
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
        AppBehaviorStats stats = appStats.remove(packageName);
        if (stats != null) {
            VpnLogger.log("清除应用统计: " + stats.appName);
        }
    }
    
    // 清除所有统计
    public static synchronized void clearAllStats() {
        int count = appStats.size();
        appStats.clear();
        lastConnectionTime.clear();
        totalConnections.set(0);
        totalBytes.set(0);
        VpnLogger.log("清除所有网络监控统计，共 " + count + " 个应用");
    }
}