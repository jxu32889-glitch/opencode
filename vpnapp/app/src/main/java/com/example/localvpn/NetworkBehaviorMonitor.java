package com.example.localvpn;

import android.content.Context;
import android.net.TrafficStats;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class NetworkBehaviorMonitor {
    private static final Map<String, AppTrafficStats> appStats = new HashMap<>();
    private static final Map<String, Long> lastConnectionTime = new HashMap<>();
    private static final AtomicInteger connectionCount = new AtomicInteger(0);
    private static volatile boolean isMonitoring = false;
    private static Handler handler = new Handler(Looper.getMainLooper());
    
    // 应用流量统计
    private static class AppTrafficStats {
        long totalBytes;
        long lastBytes;
        int connectionCount;
        long lastAlertTime;
        
        void addTraffic(long bytes) {
            this.lastBytes = bytes;
            this.totalBytes += bytes;
        }
        
        void addConnection() {
            this.connectionCount++;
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
        connectionCount.set(0);
        VpnLogger.log("停止网络行为监控");
    }
    
    // 记录应用连接
    public static synchronized void recordAppConnection(String packageName, String destIp, int destPort) {
        if (!isMonitoring || packageName == null) return;
        
        long now = System.currentTimeMillis();
        
        // 更新连接时间
        lastConnectionTime.put(packageName, now);
        
        // 更新连接计数
        int count = connectionCount.incrementAndGet();
        
        // 获取或创建应用统计
        AppTrafficStats stats = appStats.get(packageName);
        if (stats == null) {
            stats = new AppTrafficStats();
            appStats.put(packageName, stats);
        }
        stats.addConnection();
        
        // 检查异常行为
        checkAnomalousBehavior(packageName, destIp, destPort, count, now);
    }
    
    // 记录应用流量
    public static synchronized void recordAppTraffic(String packageName, long bytes) {
        if (!isMonitoring || packageName == null) return;
        
        AppTrafficStats stats = appStats.get(packageName);
        if (stats != null) {
            stats.addTraffic(bytes);
        }
    }
    
    // 分析异常行为
    private static synchronized void analyzeBehavior(Context context) {
        long now = System.currentTimeMillis();
        long fiveMinutesAgo = now - 5 * 60 * 1000;
        
        for (Map.Entry<String, AppTrafficStats> entry : appStats.entrySet()) {
            String packageName = entry.getKey();
            AppTrafficStats stats = entry.getValue();
            
            // 检查1：短时间大量连接
            if (stats.connectionCount > 50 && (now - stats.lastAlertTime) > 30000) {
                showAlert(context, packageName, 
                    "检测到应用在短时间内发起了大量连接（" + stats.connectionCount + "次），疑似扫描行为");
                stats.lastAlertTime = now;
            }
            
            // 检查2：大量数据传输
            if (stats.totalBytes > 10 * 1024 * 1024 && (now - stats.lastAlertTime) > 60000) { // 10MB
                showAlert(context, packageName,
                    "检测到应用大量传输数据（" + formatBytes(stats.totalBytes) + "），疑似数据外传");
                stats.lastAlertTime = now;
            }
        }
    }
    
    // 检查单个连接的异常
    private static synchronized void checkAnomalousBehavior(String packageName, String destIp, 
                                                          int destPort, int totalCount, long now) {
        
        // 检查陌生IP连接
        if (isSuspiciousIp(destIp)) {
            showAlert(packageName, 
                "连接到陌生外部IP: " + destIp + ":" + destPort);
        }
        
        // 检查高危端口
        if (isSuspiciousPort(destPort)) {
            showAlert(packageName,
                "访问高危端口: " + destPort);
        }
        
        // 检查连接频率
        Long lastTime = lastConnectionTime.get(packageName);
        if (lastTime != null && (now - lastTime) < 1000) { // 1秒内多次连接
            showAlert(packageName,
                "连接频率过高，疑似扫描行为");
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
    
    // 获取应用统计信息
    public static synchronized String getStatsReport() {
        StringBuilder report = new StringBuilder();
        report.append("=== 网络行为监控统计 ===\n");
        report.append("监控状态: ").append(isMonitoring ? "运行中" : "已停止").append("\n");
        report.append("监控应用数: ").append(appStats.size()).append("\n");
        
        for (Map.Entry<String, AppTrafficStats> entry : appStats.entrySet()) {
            String pkg = entry.getKey();
            AppTrafficStats stats = entry.getValue();
            report.append("\n").append(pkg).append(":\n");
            report.append("  连接次数: ").append(stats.connectionCount).append("\n");
            report.append("  传输数据: ").append(formatBytes(stats.totalBytes)).append("\n");
        }
        
        return report.toString();
    }
}